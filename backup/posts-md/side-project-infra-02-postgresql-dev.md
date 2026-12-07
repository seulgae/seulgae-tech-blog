---
title: 인프라 재구축 2 — PostgreSQL 역할을 나누고 Windows에서 두 앱 실행하기
date: 2026-12-02
createdAt: 2026-12-02T11:19:38+09:00
tags: PostgreSQL, Flyway, Docker, PowerShell
summary: 공용 PostgreSQL에 프로젝트별 데이터베이스와 실행·마이그레이션 역할을 구성하고 Windows에서 백엔드와 프런트를 실행한다.
category: home-server
---

[1편의 Docker 네트워크](/blog/side-project-infra-01-overview)를 기준으로 환경별 PostgreSQL 18.7을 준비한다. 한 환경 안에서 PostgreSQL 컨테이너를 공유하더라도 앱마다 DB와 스키마, 로그인 역할을 나눈다.

## 1. 데이터와 역할 준비

| 프로젝트 | DB | 앱 스키마 | 개발 도구 |
| --- | --- | --- | --- |
| 오디세이 | `odyssey` | `odyssey` | Java 17, Gradle Wrapper |
| 슬개 기술 연구소 | `stlab` | `lab` | Java 17, Maven |

1. [PostgreSQL 컨테이너와 역할 구성](/blog/home-server-postgresql-compose-volumes-roles)을 따라 영속 볼륨을 준비하고, 컨테이너가 `lab-infra`에서 `postgresql`로 해석되는지 확인한다. DEV의 PC 접속은 개발망에서만 허용한다. PRD 앱은 Docker 내부 주소로 접속한다.
2. 각 DB에 앱 실행 역할과 Flyway 역할을 나눠 둔다. 앱 역할에는 서비스에 필요한 스키마 접근과 데이터 작업 권한을 준다. 연구소 Flyway는 `stlab_migrator`로 로그인한 뒤 `SET ROLE stlab_owner`를 적용한다.
3. 재구축할 데이터가 있다면 별도 검증 DB에 먼저 복원하고, 스키마·대표 행·Flyway 이력을 확인한다. 빈 PRD에서 시작해도 두 프로젝트의 최초 배포 스크립트에는 기존 스키마를 검증하는 baseline 경로가 있다. 먼저 [4편](/blog/side-project-infra-04-first-release)의 릴리스별 선행 조건을 읽고 지원되는 초기 스키마를 준비한다.

오디세이 역할의 실제 이름과 권한은 CI의 DB 생성 SQL에서 확인한다. 연구소의 V25 등록에는 DDL뿐 아니라 초기 데이터 검증도 있으므로, 복원본을 고를 때 해당 검증 쿼리까지 실행해 본다. CI의 테스트 비밀번호와 운영 자격은 환경별로 발급한다. [오디세이 CI DB 생성 SQL](https://github.com/seulgae/seulgae-odyssey/blob/4d38bc2156890397455b62e94365f4b2afb4e84c/deploy/ci/create-test-db.sql) · [연구소 초기 데이터 검증 SQL](https://github.com/seulgae/seulgae-tech-lab/blob/6c14e2649d3389b40df0263ad8f07450d232745c/deploy/baseline-seeds.sql)

## 2. Windows에서 오디세이 실행

저장소가 지정한 개발 비밀번호 파일은 사용자 홈의 `.config/seulgae-odyssey`에 준비한다. 저장소 루트에서 백엔드를 기동한다.

~~~powershell
. .\deploy\dev-env.ps1
Set-Location backend
.\gradlew.bat bootRun
~~~

별도 터미널에서 저장소 루트로 이동한 뒤 `npm ci --prefix frontend`, `npm run dev --prefix frontend`를 실행한다. 브라우저에서 Vite가 출력한 주소를 열고 같은 주소의 `/api/v1/health`를 확인한다. [오디세이 개발 README](https://github.com/seulgae/seulgae-odyssey/blob/4d38bc2156890397455b62e94365f4b2afb4e84c/README.md)

## 3. Windows에서 연구소 실행

연구소 개발 비밀번호 파일은 사용자 홈의 `.config/seulgae-tech-lab`에 준비한다. 개발 DB 갱신이 필요한 경우 저장소 루트에서 `deploy/migrate-dev.ps1`의 `info`, `migrate`, `validate`를 차례로 사용한다.

~~~powershell
. .\deploy\dev-env.ps1
mvn.cmd -f backend/pom.xml spring-boot:run
~~~

다른 터미널에서 `frontend`로 이동해 `npm.cmd ci`, `npm.cmd run dev`를 실행한다. Vite에서 `/api`와 `/ws` 프록시를 확인한다. 두 백엔드의 기본 포트가 `8080`이므로 기본 설정 그대로 재현할 때는 프로젝트를 하나씩 기동한다. [연구소 개발 환경 런북](https://github.com/seulgae/seulgae-tech-lab/blob/6c14e2649d3389b40df0263ad8f07450d232745c/docs/infrastructure.md)

## 4. 완료 기준

앱 역할로 대표 화면의 조회를 확인하고, Flyway 이력과 현재 스키마가 맞는지 확인한다. DB 접속이 실패하면 호스트 연결, DB명, 스키마, 역할 순으로 점검한다. Redis는 11월 29일 구축 보고서에 기존 실행 컨테이너로 기록돼 있다. 이 연재에서 확인한 두 앱의 기본 실행 및 릴리스 런북은 PostgreSQL을 필수 기반으로 삼는다.

[인프라 재구축 전체 순서](/blog/side-project-infra-01-overview)
