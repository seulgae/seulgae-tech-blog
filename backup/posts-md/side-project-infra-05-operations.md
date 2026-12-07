---
title: 인프라 재구축 5 — HTTPS 공개, 자동 배포, 실패 복구 검증하기
date: 2026-12-02
createdAt: 2026-12-02T11:19:38+09:00
tags: Tailscale, GitHub Actions, OIDC, Compose, Backup
summary: Tailscale 공개 HTTPS와 배포용 SSH를 연결하고, 배포 실패와 DB 복원에 필요한 확인 순서를 정리한다.
category: home-server
---

[4편의 수동 배포](/blog/side-project-infra-04-first-release)를 끝냈다면 외부 요청 경로와 자동 배포 경로를 순서대로 확인한다.

## 1. 공개 HTTPS와 배포 연결

1. `tailscale funnel status`로 기존 라우팅을 확인한다. 운영 런북에서 연구소 HTTPS 443은 루프백 `18082`, 오디세이 HTTPS 8443은 루프백 `18084`로 이어진다. 새 도메인이나 포트를 쓰는 경우 앱의 실제 공개 Origin과 카카오 callback도 같은 주소로 맞춘다.
2. 두 공개 주소에서 프런트와 API 응답을 확인한다. 연구소는 로비 WebSocket, 오디세이는 로그인과 JDBC 세션을 확인한다. 외부 접속이 성공해도 앱의 푸시 수신 시험은 [Kafka 편](/blog/side-project-infra-03-kafka)의 절차로 따로 진행한다.
3. GitHub `production` 환경과 Tailscale OIDC 신뢰 조건을 실제 배포 workflow에 맞춘다. 배포 러너의 태그에서 운영기의 SSH 포트만 접근하도록 설정하고, 호스트 공개키를 별도 신뢰 경로에서 확인한다.
4. 두 프로젝트의 배포 계정은 각자의 forced command와 제한된 sudo 진입점을 사용한다. 최초 내부 검증 이후 프로젝트별로 `DEPLOY_ENABLED`를 활성화하고 첫 실행의 Run ID·SHA·digest·헬스를 확인한다.

[오디세이 배포 워크플로](https://github.com/seulgae/seulgae-odyssey/blob/4d38bc2156890397455b62e94365f4b2afb4e84c/.github/workflows/deploy.yml) · [연구소 배포 워크플로](https://github.com/seulgae/seulgae-tech-lab/blob/6c14e2649d3389b40df0263ad8f07450d232745c/.github/workflows/deploy.yml) · [Funnel 구성 배경](/blog/home-server-tailscale-funnel-access)

## 2. 실패한 위치를 먼저 찾기

| 실패 위치 | 확인할 것 |
| --- | --- |
| OIDC 또는 SSH | 워크플로의 대상, 신뢰 조건, tailnet 접근 정책, 호스트 키 |
| 릴리스 검증 | 성공한 같은 저장소의 main CI인지, Run ID와 SHA가 일치하는지, 이미지 digest와 스키마 조건 |
| Flyway | 현재 이력과 마이그레이션 로그. 두 프로젝트 모두 이 단계 실패 시 기존 앱 교체를 중단한다. |
| 앱 교체 뒤 헬스 | 현재 실행 digest, DB 스키마, 프런트 경유 API, 직전 앱의 스키마 호환 여부 |

오디세이는 현재 SQL 디렉터리와 스키마 버전이 맞는 직전 릴리스로만 자동 복구를 시도한다. 복구 조건이 맞지 않거나 실패하면 `state/recovery-required`를 바탕으로 운영자가 상태를 대조한다. 연구소는 `status.sh`의 transaction을 먼저 보고, 호환되는 이전 릴리스가 있을 때 `rollback.sh`를 검토한다. 중단된 같은 릴리스를 재개하는 경우에는 문서에 지정된 `--resume` 경로를 사용한다. [오디세이 복구 스크립트](https://github.com/seulgae/seulgae-odyssey/blob/4d38bc2156890397455b62e94365f4b2afb4e84c/deploy/prd/apply-release.sh) · [연구소 운영 런북](https://github.com/seulgae/seulgae-tech-lab/blob/6c14e2649d3389b40df0263ad8f07450d232745c/docs/production-rebuild.md)

## 3. 복구까지 검증하기

배포 직후에는 앱별 CI 실행 ID, SHA, 이미지 digest, Flyway 버전, 외부 헬스 결과를 한 줄씩 남긴다. 백업은 격리 DB에 복원한 뒤 역할과 스키마, 대표 업무 조회 결과를 확인하고 소요 시간을 기록한다. 앱 이미지 교체와 DB 복원은 각각의 결과를 기록해야 어느 시점으로 돌아왔는지 알 수 있다. [Compose 운영·백업·롤백](/blog/home-server-compose-operations-backup-rollback) · [기존 두 서비스 배포 검증 기록](/blog/seulgae-odyssey-05-shared-deployment)

[인프라 재구축 전체 순서](/blog/side-project-infra-01-overview)
