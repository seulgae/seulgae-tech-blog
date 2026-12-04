---
title: 개발 환경 설정과 첫 PR · 슬개 기술 연구소
date: 2026-11-30
createdAt: 2026-11-30T18:35:16+09:00
tags: 슬개 기술 연구소, 개발 환경, Git, Pull Request
summary: 로컬 로비를 열고 첫 변경을 리뷰에 올릴 때 필요한 소스 경로와 검증 기준을 확인한다.
category: seulgae-tech-lab
---

[협업 문서 목차](/blog/seulgae-tech-lab-01-overview) · [Phaser와 API 구조](/blog/seulgae-tech-lab-02-architecture) · [운영 릴리스](/blog/seulgae-odyssey-05-shared-deployment)

## 작업 시작점

- **적용 범위** · 로컬 로비를 열고 첫 변경을 리뷰에 올릴 때
- **먼저 열 파일** · `README.md`, `backend/src/test/java/kr/seulgae/techlab/multiplayer/lobby/LocalLobbyTestApplication.java`
- **변경 후 확인** · 프런트 test·lint·build와 Maven verify를 실행하고 PR의 통합 브랜치를 확인한다.

## DB 없이 방명록 화면 열기

`README.md`의 테스트용 로비는 `backend/src/test/java/kr/seulgae/techlab/multiplayer/lobby/LocalLobbyTestApplication.java`로 실행한다. 메모리 저장소를 사용하므로 로그인과 PostgreSQL이 필요한 검증은 운영과 분리된 개발 DB 및 CI에서 따로 확인한다. Node.js 24, JDK 17, Maven 3.8 이상을 준비한다. 버전과 명령의 근거는 `.github/workflows/ci.yml`과 `backend/pom.xml`을 따라 맞춘다.

```powershell
# 저장소 루트에서 첫 번째 창
Set-Location backend
mvn -q test-compile dependency:build-classpath -Dmdep.includeScope=test -Dmdep.outputFile=target/test-classpath.txt
java -cp ("target\test-classes;target\classes;" + (Get-Content target\test-classpath.txt -Raw).Trim()) kr.seulgae.techlab.multiplayer.lobby.LocalLobbyTestApplication --server.port=8091

# 저장소 루트에서 두 번째 창
Set-Location frontend
npm ci
$env:LAB_DEV_BACKEND_URL = 'http://127.0.0.1:8091'
npm run dev
```

로비의 방명록을 열어 `frontend/src/features/guestbook/GuestbookPanel.tsx`에서 처음 표시되는 상태를 본다. 첫 변경의 예시는 글이 한 건도 없을 때 보여 주는 안내를 개선하는 것이다. 로딩, 오류, 글이 생긴 뒤의 목록은 각각 따로 확인한다. HTTP 계약을 바꿨다면 `guestbookApi.ts`와 `backend/tests/research-api.mjs`의 호출도 살핀다.

방명록 조회가 성공하고 항목이 0개이면 “아직 인사가 없어요. 첫 인사를 남겨 주세요.”가 뜬다. 예를 들어 이를 “아직 방명록이 비어 있어요. 첫 인사를 남겨 주세요.”로 바꿨다면, 글을 등록한 뒤 목록에서 새 글이 보이고 안내 문구가 사라지는 것까지 확인한다. [기준 커밋의 화면 코드](https://github.com/seulgae/seulgae-tech-lab/blob/9328d6442ca412f5cd5b390d32569e27bc985fef/frontend/src/features/guestbook/GuestbookPanel.tsx)

## PR 대상을 정하고 변경을 검증하기

`README.md`는 기능 브랜치에서 `main`을 대상으로 PR을 열고 직접 커밋을 피하도록 명시한다. 최근 이력에는 기능·운영 변경을 `develop`에 병합한 PR과 `develop → main` 릴리스 PR도 있다. 예를 들어 #134는 `develop`, #136은 `main` 대상이었다. 브랜치 정책이 문서와 실제 작업에서 다르므로 작업 전에 담당자가 지정한 통합 브랜치를 확인한다. 아래는 README에 적힌 `main` 대상 예시다. `develop` 통합이 합의됐다면 시작 브랜치와 `--base`를 함께 바꾼다. [PR #134](https://github.com/seulgae/seulgae-tech-lab/pull/134) · [릴리스 PR #136](https://github.com/seulgae/seulgae-tech-lab/pull/136)

```powershell
git switch main
git pull --ff-only
git switch -c fix/guestbook-empty-state
npm --prefix frontend ci
npm --prefix frontend test
npm --prefix frontend run lint
npm --prefix frontend run build
mvn -f backend/pom.xml verify
python -m unittest discover -s deploy -p 'test_*.py'

git diff --check
git add -- frontend/src/features/guestbook/GuestbookPanel.tsx
git commit -m "fix: 방명록 빈 화면 안내 개선"
git push -u origin fix/guestbook-empty-state
gh pr create --base main --head fix/guestbook-empty-state --title "fix: 방명록 빈 화면 안내 개선"
```

`docs/dev-log/README.md`의 안내대로 작업 로그도 작성하고 해당 파일을 함께 스테이징한다. PR에는 들어가는 방법, 빈 목록과 오류 화면의 차이, 모바일 캡처, 실행한 검사와 영향 범위를 적는다. 리뷰와 CI 통과를 확인한 뒤 병합한다. 운영 설정에 따라 `main` 병합이 이미지 게시와 배포로 이어지므로 운영 대상 PR은 해당 릴리스와 헬스, 공개 빌드 정보를 확인한다.

## 폴더, 주석, DB 변경

- `docs/backend-structure.md`는 기능 단위로 컨트롤러와 서비스·저장소 인터페이스, JDBC 구현을 배치한다. 기능 이름과 계층 역할에 맞춰 이름을 붙이고 테스트도 같은 기능 주변에 둔다. `GuestbookController`, `GuestbookService`, `JdbcGuestbookRepository`에서 현재 형태를 볼 수 있다.
- `README.md`는 영어 커밋 타입과 한국어 변경 내용을 예시로 들고, 기능 PR마다 개발 로그를 남기도록 한다. 기준 커밋의 추적 파일에서 별도 `AGENTS.md`나 저장소 전체에 적용하는 Javadoc 태그 규칙은 확인되지 않았다. 코드에 보이는 주석 스타일과 적용 중인 작업 지시를 확인한다.
- 새 DB 변경은 `backend/src/main/resources/db/migration/`에 다음 버전 SQL을 추가하고, `deploy/schema-compatibility.json`에서 검증한 범위를 선언한다. 운영 기준선은 V25다. 문서의 Expand → Migrate → Use는 스키마 확장 릴리스, 배포 중 마이그레이션, 신규 스키마를 사용하는 앱 릴리스의 순서다. 기존 버전 파일과 운영 호환 범위는 리뷰 지점이다.

`develop 9328d64`의 문서와 워크플로를 기준으로 정리했다. 격리 PostgreSQL API 검증과 마이그레이션 검증을 포함한 전체 검사 범위는 CI에서 확인한다. [README](https://github.com/seulgae/seulgae-tech-lab/blob/9328d6442ca412f5cd5b390d32569e27bc985fef/README.md) · [백엔드 규칙](https://github.com/seulgae/seulgae-tech-lab/blob/9328d6442ca412f5cd5b390d32569e27bc985fef/docs/backend-structure.md) · [CI 설정](https://github.com/seulgae/seulgae-tech-lab/blob/9328d6442ca412f5cd5b390d32569e27bc985fef/.github/workflows/ci.yml)



## PR 본문 양식

- 변경 이유와 재현 경로
- 주요 변경과 영향 범위
- 실행한 명령과 결과, 필요한 경우 화면 캡처
- 데이터 마이그레이션이나 운영 설정 변경 여부
