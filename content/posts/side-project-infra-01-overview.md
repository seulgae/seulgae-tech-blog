---
title: 인프라 재구축 1 — DEV와 PRD를 나누고 공용 Docker 기반 준비하기
date: 2026-12-02
createdAt: 2026-12-02T11:19:38+09:00
tags: Ubuntu, Hyper-V, Docker, Tailscale
summary: 개발 VM과 물리 운영 서버를 구분하고 PostgreSQL, Kafka, 두 앱이 연결될 공용 네트워크를 준비한다.
category: home-server
---

2026년 12월 2일 기준으로 슬개 오디세이와 슬개 기술 연구소를 다시 설치할 때 필요한 순서를 정리했다. 애플리케이션 구성은 오디세이 `4d38bc2`, 연구소 `6c14e26`의 저장소를 기준으로 읽었다. 공용 Kafka의 초기 설치와 검증은 11월 29일 구축 보고서를 근거로 삼았다.

## 1. 실행 위치부터 결정하기

| 영역 | DEV | PRD |
| --- | --- | --- |
| 실행 위치 | Windows 개발 PC와 Hyper-V Ubuntu | 물리 Ubuntu 서버 |
| 애플리케이션 | PC에서 백엔드와 Vite 실행 | 앱별 Docker Compose |
| 공용 인프라 | DEV PostgreSQL, DEV Kafka | PRD PostgreSQL, PRD Kafka |
| 서비스 접근 | 개발 네트워크 | 호스트 루프백에서 프런트 제공, 필요 시 Funnel로 HTTPS 공개 |

서버를 새로 준비한다면 [Hyper-V Ubuntu 설치](/blog/home-server-hyper-v-ubuntu-install), [개발망 NAT](/blog/home-server-hyper-v-nat-static-ip), [Docker Engine과 Compose](/blog/home-server-docker-engine-compose-install) 순으로 따라간다. 물리 서버의 경우 [Ubuntu 이전 기록](/blog/home-server-vm-to-physical-ubuntu-migration)에서 디스크·네트워크 전제를 확인한다.

## 2. 공용 네트워크 확인

각 Docker 호스트에서 독립적으로 확인한다. 이미 공용 네트워크가 있다면 연결된 컨테이너부터 확인하고, 없는 새 호스트에서만 만든다.

~~~bash
docker version
docker compose version
docker network ls
docker network create lab-infra   # lab-infra가 없는 새 호스트에서만
docker network inspect lab-infra
~~~

공용 PostgreSQL과 Kafka는 앱의 갱신 주기와 별도로 관리한다. 각 앱은 자체 Compose 네트워크에서 프런트와 백엔드를 연결하고, 공용 서비스에 접근하는 컨테이너를 외부 네트워크 `lab-infra`에 붙인다. PRD에서는 프런트의 루프백 포트 두 개가 비어 있는지 설치 전에 확인한다. 연구소는 `18082`, 오디세이는 `18084`를 기준으로 한다.

기존 호스트를 재구축한다면 현재 볼륨·컨테이너·호스트 바인딩·프록시 라우팅을 먼저 기록한다. 기존 데이터를 이어받는 경로와 새 데이터로 시작하는 경로는 2편에서 결정한다.

## 3. 재구축 순서

1. 이 글에서 DEV와 PRD 호스트 및 공용 Docker 네트워크를 준비한다.
2. [PostgreSQL과 로컬 실행](/blog/side-project-infra-02-postgresql-dev)에서 프로젝트별 DB와 역할을 준비하고 개발 PC에서 실행한다.
3. [Kafka 구축과 푸시 연결](/blog/side-project-infra-03-kafka)에서 환경별 브로커와 접속 범위를 시험한다. 푸시를 끈 기본 앱 배포는 이 단계와 독립적으로 진행할 수 있다.
4. [CI 산출물과 최초 운영 배포](/blog/side-project-infra-04-first-release)에서 스키마를 확인한 뒤 두 앱을 수동으로 기동한다.
5. [HTTPS·자동 배포·복구](/blog/side-project-infra-05-operations)에서 외부 접근과 자동화를 검증한다.

[오디세이 운영 Compose](https://github.com/seulgae/seulgae-odyssey/blob/4d38bc2156890397455b62e94365f4b2afb4e84c/deploy/prd/compose.yaml) · [연구소 운영 Compose](https://github.com/seulgae/seulgae-tech-lab/blob/6c14e2649d3389b40df0263ad8f07450d232745c/deploy/compose.release.yml)
