---
title: 인프라 재구축 4 — CI 산출물에서 두 앱의 최초 운영 배포까지
date: 2026-12-02
createdAt: 2026-12-02T11:19:38+09:00
tags: GitHub Actions, GHCR, Docker Compose, Flyway
summary: 두 프로젝트의 CI 릴리스 식별자와 최초 스키마 등록 조건을 대조하고 각각의 수동 배포 순서를 따라간다.
category: home-server
---

[공용 PostgreSQL](/blog/side-project-infra-02-postgresql-dev)과 `lab-infra`가 준비되면 첫 운영 릴리스를 고른다. 각 저장소의 `.github/workflows/ci.yml`을 확인해 성공한 `main` 푸시 실행과 전체 SHA를 짝짓는다. 자동 배포는 `DEPLOY_ENABLED=false`에서 시작한다.

| 항목 | 오디세이 | 슬개 기술 연구소 |
| --- | --- | --- |
| 릴리스 식별 | `odyssey-<SHA>`, `images.json`과 기준 스키마 | `deploy-run-<run ID>`, 이미지 digest와 스키마 호환 범위 |
| 초기 스키마 등록 | V8 기준 스키마 대조 후 baseline | V25 DDL·권한·초기 데이터 검증 후 Flyway 이력 등록 |
| 호스트 진입점 | `deploy/prd/bootstrap-prod-host.sh` | `deploy/bootstrap-prod-host.sh` |
| 기본 프런트 주소 | `127.0.0.1:18084` | `127.0.0.1:18082` |

## 1. 운영 호스트 준비

검토한 릴리스 소스에서 각 bootstrap 스크립트를 읽고, 전용 배포 공개키와 예시 환경 파일을 준비한다. 제어 파일과 실행 경로는 root 소유로 둔다. DB 앱 자격, 마이그레이션 자격, 로그인 시크릿은 서버의 비밀 파일로 마련한다. GHCR 패키지가 비공개라면 운영 호스트에 패키지 읽기 권한을 준비한다. 구성 파일을 직접 수정할 때도 상위 디렉터리와 백엔드 컨테이너의 파일 읽기 권한을 함께 확인한다.

## 2. 기존 DB 복원과 빈 DB 준비

| 시작 상태 | 진행 조건 |
| --- | --- |
| 기존 운영 DB를 옮긴 경우 | 격리 DB에 먼저 복원해 스키마 소유권, 앱 권한, Flyway 이력과 대표 데이터를 확인한다. 관리 이력이 있는 DB는 해당 릴리스의 후속 배포 조건을 대조한다. |
| 빈 PostgreSQL에서 시작하는 경우 | 프로젝트별 DB와 역할을 만든 다음, 최초 등록에서 비교할 기준 스키마와 필수 초기 데이터를 준비한다. 아래 baseline 명령은 준비된 DB 구조를 검사하고 Flyway 이력을 등록한다. |

오디세이 CI 릴리스의 `odyssey-reference-schema.sql`은 해당 SHA에서 만든 **구조 비교용** 파일이다. 연구소의 `baseline-v25.sql`도 DDL 비교용이다. 두 파일에는 운영 데이터와 권한이 포함되지 않는다. 연구소는 초기 데이터도 `deploy/baseline-seeds.sql`의 조건으로 확인한다. 새 DB는 격리 환경에서 기준 버전의 마이그레이션과 초기 데이터를 준비하고, 백업·복원 뒤 역할과 권한을 대조한 다음 등록 단계로 간다. [오디세이 CI](https://github.com/seulgae/seulgae-odyssey/blob/4d38bc2156890397455b62e94365f4b2afb4e84c/.github/workflows/ci.yml) · [연구소 CI](https://github.com/seulgae/seulgae-tech-lab/blob/6c14e2649d3389b40df0263ad8f07450d232745c/.github/workflows/ci.yml)

## 3. 오디세이

운영 호스트에서 `deploy/prd/audit-db.sh`로 기존 오디세이 DB와 역할, Flyway 이력을 점검한다. 처음 배포할 호스트에서만 V8용 CI 실행과 기준 스키마가 맞는지 확인하고 bootstrap으로 설치한 진입점을 사용한다. 아래 명령의 `RUN_ID`와 `SHA`는 동일한 CI 실행을 가리켜야 한다. 현재 스크립트는 `main` HEAD와 요청 SHA가 일치하는지도 검사한다. `main`이 V8 이후로 진행했다면 과거 V8 실행을 지정해도 이 검사를 통과하지 못한다. 그 경우 현재 릴리스에 맞는 초기 등록 절차를 마련해 격리 환경에서 검증한 뒤 진행한다.

~~~bash
sudo /usr/local/sbin/odyssey-apply-release "$RUN_ID" "$SHA" baseline
sudo /usr/local/sbin/odyssey-apply-release "$RUN_ID" "$SHA"
curl -fsS http://127.0.0.1:18084/api/v1/health
~~~

배포 스크립트는 앱 교체 전에 마이그레이션을 실행한다. 교체 뒤에는 백엔드 Actuator, 프런트를 경유한 API, SPA 경로를 확인한다. [오디세이 운영 런북](https://github.com/seulgae/seulgae-odyssey/blob/4d38bc2156890397455b62e94365f4b2afb4e84c/docs/production-rebuild.md) · [릴리스 적용 스크립트](https://github.com/seulgae/seulgae-odyssey/blob/4d38bc2156890397455b62e94365f4b2afb4e84c/deploy/prd/apply-release.sh)

## 4. 슬개 기술 연구소

V25 최초 등록을 위한 CI 실행을 선택한다. 운영 디렉터리의 검토된 `control/`에서 DB 준비와 앱 배포를 진행한다.

~~~bash
sudo python3 deploy/migrate-prod.py "$RUN_ID" "$SHA"
sudo ./deploy.sh "$RUN_ID" "$SHA"
sudo ./status.sh
curl -fsS http://127.0.0.1:18082/api/health
curl -fsS http://127.0.0.1:18082/api/lab/build
~~~

확인한 빌드 SHA를 CI와 대조하고, 프런트 HTML과 비회원 화면을 확인한다. 위 V8·V25 단계는 런북에 적힌 최초 등록 경로다. 이미 운영 이력이 있는 DB는 현행 버전과 호환 범위를 확인하고 후속 배포 경로를 사용한다. [연구소 운영 런북](https://github.com/seulgae/seulgae-tech-lab/blob/6c14e2649d3389b40df0263ad8f07450d232745c/docs/production-rebuild.md) · [연구소 스키마 호환 범위](https://github.com/seulgae/seulgae-tech-lab/blob/6c14e2649d3389b40df0263ad8f07450d232745c/deploy/schema-compatibility.json)

두 앱의 내부 헬스와 빌드 식별자가 확인되면 [5편](/blog/side-project-infra-05-operations)에서 공개 프록시와 자동 배포를 연결한다.

[인프라 재구축 전체 순서](/blog/side-project-infra-01-overview)
