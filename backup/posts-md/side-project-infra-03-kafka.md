---
title: 인프라 재구축 3 — Kafka를 DEV·PRD에 설치하고 푸시 연결 범위 확인하기
date: 2026-12-02
createdAt: 2026-12-02T11:19:38+09:00
tags: Kafka, KRaft, Docker, TLS, FCM
summary: 환경별 단일 노드 Kafka 구성과 검증 순서를 정리하고 앱별 토픽·계정과 FCM 검증으로 이어간다.
category: home-server
---

11월 29일 구축 보고서에서 DEV와 PRD는 `apache/kafka:4.4.0`을 사용한 독립 클러스터였다. 아래 순서는 그 보고서의 설치 설정과 12월 2일 기준 두 앱의 연동 파일을 바탕으로 한다. [Apache Kafka 공식 이미지 정보](https://kafka.apache.org/community/downloads/)

## 1. 브로커 설정과 저장소

| 항목 | 설치 기준 |
| --- | --- |
| 역할 | 단일 노드 KRaft, 브로커와 컨트롤러 통합 |
| 스토리지 | Kafka 로그 디렉터리를 영속 Docker 볼륨에 연결 |
| 내부 연결 | `lab-infra`의 `kafka:29092`, SASL_SSL과 SCRAM-SHA-512 |
| 외부 연결 | DEV에서만 개발망 주소로 호스트 포트 게시, PRD는 매핑 없음 |
| 컨트롤러 | 루프백 리스너, 환경별 CA를 사용한 mTLS |
| 권한 | `StandardAuthorizer`, ACL 기본 거부, 토픽 자동 생성 비활성화 |

1. 환경별 CA와 인증서를 준비한다. 인증서 SAN은 실제 advertised 리스너 주소와 맞춘다.
2. 브로커 설정에서 `process.roles=broker,controller`, `node.id=1`, `controller.listener.names`, `inter.broker.listener.name`을 서로 맞춘다. 리스너마다 사용할 인증 프로토콜을 지정한다.
3. 새 데이터 볼륨에서만 `kafka-storage.sh format --standalone`으로 초기화한다. 클러스터 ID와 초기 SCRAM 자격은 환경별로 준비한다. 기존 볼륨 복구에서는 기존 메타데이터와 인증 파일을 먼저 대조한다.
4. Compose에 이미지, 설정·인증서 읽기 전용 마운트, 데이터 볼륨, 외부 네트워크를 지정한 뒤 기동한다. DEV에서만 리스너를 개발망에 게시한다. 단일 노드의 복제 계수는 1이며, 노드 장애 시 이어받을 복제본은 없다.

CLI는 해당 환경의 CA와 관리자 클라이언트 설정을 사용한다. 컨트롤러 리더 조회 → 임시 토픽 생성 → 테스트 메시지 발행·수신 → 같은 볼륨을 사용해 재시작 후 재수신 순으로 확인한다. 권한 검증에는 앱과 같은 범위의 별도 일반 계정을 쓴다.

보고서의 Compose는 JVM 힙 512MiB, 컨테이너 메모리 한도 1GiB, CPU 한도 1코어로 설정했다. 삭제 정책의 보관 기준은 7일과 파티션당 1GiB였다. 컨테이너를 준비할 때 이 기준을 적용한 뒤 호스트 디스크에 여유가 있는지 확인한다. 저장소의 앱 Compose에는 브로커 설치용 원본 Compose가 포함돼 있지 않아, 브로커 자체의 경로와 설정은 구축 보고서에서 재구성했다. [Kafka 4.4 토픽 설정](https://kafka.apache.org/44/configuration/topic-configs/)

브로커 Compose를 재구성할 때는 우선 DEV에서 리스너, CA 신뢰, SCRAM 관리자 인증, 쓰기·읽기, 볼륨 재사용을 순서대로 확인한다. PRD에서는 같은 이미지의 digest를 대조하고 PRD 인증 파일로 같은 검사를 반복한다. 이 글은 구축 보고서의 설정을 정리한 것으로, 두 앱 저장소에서 추적하는 Compose는 애플리케이션 연동에 사용한다. [오디세이 운영 Compose](https://github.com/seulgae/seulgae-odyssey/blob/4d38bc2156890397455b62e94365f4b2afb4e84c/deploy/prd/compose.yaml) · [연구소 푸시 Compose](https://github.com/seulgae/seulgae-tech-lab/blob/6c14e2649d3389b40df0263ad8f07450d232745c/deploy/compose.push.yml)

## 2. 구축 보고서의 검증 범위

| 항목 | DEV | PRD |
| --- | --- | --- |
| KRaft, 관리자 TLS·SCRAM, 메시지 발행·수신 | 확인 | 확인 |
| 재시작 | 메시지 재수신 및 컨테이너 재생성 후 KRaft 상태 확인 | KRaft 정상 동작 확인, 메시지 재수신 결과는 확인 필요 |
| 추가 확인 | Windows는 TCP 연결까지 확인. 일반 사용자 토픽 상세 조회 권한 확인 | 호스트 포트 미게시 확인. 일반 사용자 ACL 및 테스트 토픽 삭제는 추가 확인 |

TCP health check는 연결을 열어 보는 검사다. 실제 메시지 흐름은 브로커 인증과 토픽 읽기·쓰기까지 시험해야 확인할 수 있다.

## 3. 애플리케이션을 연결할 때

두 앱의 운영 예시 파일에서 Kafka 푸시는 기본값이 꺼져 있다. 앱별 요청·DLT 토픽, 소비자 그룹, SCRAM 계정과 최소 ACL을 준비하고, 백엔드에 해당 환경의 CA와 인증 파일을 전달한다. 연구소와 오디세이의 토픽·권한·Firebase 설정은 각 런북을 따른다. 먼저 앱 내부 알림을 확인한 뒤 실제 앱 계정으로 브로커 연결을 확인하고, 마지막으로 HTTPS 브라우저에서 알림 권한과 FCM 수신을 확인한다.

12월 2일 연구소 개발 로그에는 푸시 구현과 테스트 기록이 있으며 공용 Kafka SASL_SSL 접속과 실제 HTTPS 단말 수신은 추가 확인으로 남아 있다. 브로커 설치 보고서의 CLI 성공과 앱의 단말 수신은 각자의 실측 결과를 남긴다. [연구소 푸시 설치 문서](https://github.com/seulgae/seulgae-tech-lab/blob/6c14e2649d3389b40df0263ad8f07450d232745c/docs/push-notifications.md) · [연구소 12월 2일 개발 로그](https://github.com/seulgae/seulgae-tech-lab/blob/6c14e2649d3389b40df0263ad8f07450d232745c/docs/dev-log/2026-12-02.md) · [오디세이 모바일 푸시 가이드](https://github.com/seulgae/seulgae-odyssey/blob/4d38bc2156890397455b62e94365f4b2afb4e84c/docs/guides/mobile-push-setup.md)

[인프라 재구축 전체 순서](/blog/side-project-infra-01-overview)
