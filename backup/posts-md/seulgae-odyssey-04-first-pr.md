---
title: 개발 환경 설정과 첫 PR · 슬개 오디세이
date: 2026-11-30
createdAt: 2026-11-30T18:35:16+09:00
tags: 슬개 오디세이, 개발 환경, Git, Pull Request
summary: 처음 저장소를 실행하고 변경을 develop에 올릴 때 필요한 소스 경로와 검증 기준을 확인한다.
category: seulgae-odyssey
---

[협업 문서 목차](/blog/seulgae-odyssey-01-overview) · [화면과 API 구조](/blog/seulgae-odyssey-02-architecture) · [운영 릴리스](/blog/seulgae-odyssey-05-shared-deployment)

## 작업 시작점

- **적용 범위** · 처음 저장소를 실행하고 변경을 develop에 올릴 때
- **먼저 열 파일** · `README.md`
- **변경 후 확인** · 프런트 lint·build, 백엔드 test를 실행하고 DB 변경은 격리된 DB에서 dbTest까지 실행한다.

## 첫 실행에서 확인할 것

[인프라 재구축 2편의 오디세이 실행 절차](/blog/side-project-infra-02-postgresql-dev)를 따라 개발 DB와 앱을 기동한다. 브라우저에서 프런트를 경유해 API 헬스를 확인한 뒤 로그인하고 일정 화면을 연다. 연구소와 동시에 실행할 때는 프런트·백엔드 포트와 Vite 프록시의 대상, 인증 허용 출처를 함께 맞춘다.

## 첫 변경은 목록의 빈 상태 문구로 시작하기

`frontend/src/pages/TodosPage.jsx`에서 전체 일정과 기간 필터의 빈 화면 문구를 살핀다. 예를 들어 기간 필터에 결과가 없을 때 다음 행동을 알 수 있게 한 줄을 바꾼다. 진행 중·완료·전체 탭에서 항목이 없을 때, 조회가 실패했을 때, 모바일에서 문구가 줄바꿈될 때를 각각 본다. API를 건드리는 변경이라면 `frontend/src/api/odyssey.js`의 호출부터 `backend/src/main/java/com/seulgae/odyssey/todo/`까지 함께 살핀다.

로그인한 회원의 기간 필터에 해당하는 일정이 없으면 기준 커밋의 화면에는 “이 기간에 해당하는 할 일이 없어요”가 뜬다. 예시 변경 문구는 “이 기간에 해당하는 할 일이 없어요. 다른 기간을 선택해 보세요.”다. 오늘 할 일 화면에서 오늘·내일 마감 일정이 없을 때는 기존 문구 “오늘과 내일 마감인 할 일이 없어요”가 그대로 보여야 한다. [기준 커밋의 화면 코드](https://github.com/seulgae/seulgae-odyssey/blob/5da00af095347b783c990707843bfa33315c0281/frontend/src/pages/TodosPage.jsx)

```powershell
git switch develop
git pull --ff-only
git switch -c fix/todo-empty-state
npm --prefix frontend ci
npm --prefix frontend run lint
npm --prefix frontend run build

Push-Location backend
.\gradlew.bat test
# 팀의 격리 테스트 DB 설정을 적용한 후 DB 검증
.\gradlew.bat dbTest
Pop-Location

git diff --check
git add -- frontend/src/pages/TodosPage.jsx
git commit -m "fix(frontend): 기간별 할 일 빈 화면 안내 개선"
git push -u origin fix/todo-empty-state
gh pr create --base develop --head fix/todo-empty-state --title "fix(frontend): 기간별 할 일 빈 화면 안내 개선"
```

위 명령은 예시다. PR 본문에는 문제 재현 경로, 바뀐 문구와 적용 화면, 실제 실행한 검사, 화면 캡처, DB 영향 여부를 적는다. 리뷰에서는 인증 전후의 화면, 오류와 빈 상태가 섞이지 않는지, 모바일 동작을 확인한다. 승인과 CI 확인 뒤 `develop`에 병합하고, 릴리스 때 `develop → main` PR에서 포함된 변경과 배포 영향을 검토한다. 운영 확인에는 릴리스 SHA와 배포 작업 결과, 공개 화면과 헬스 응답을 연결한다. [오늘 할 일 PR #31](https://github.com/seulgae/seulgae-odyssey/pull/31) · [정리 PR #32](https://github.com/seulgae/seulgae-odyssey/pull/32)

## 문서에 적힌 규칙과 코드에서 반복되는 형태

| 출처 | 적용할 때 확인할 것 |
| --- | --- |
| `README.md`와 워크플로 | 개발은 `develop`, 릴리스는 `main`이다. CI가 검사하는 브랜치와 운영 배포 조건은 각각 `.github/workflows/ci.yml`과 `.github/workflows/deploy.yml`에 있다. 위의 기능 브랜치 이름은 협업용 예시이며 최근 커밋의 `fix(frontend)` 접두사는 관찰된 형식이다. |
| `docs/worklog/2026-11-27-03-java-comment-standard.md` | Java 클래스와 주요 공개 동작의 설명을 한국어 Javadoc으로 남긴다. 작성자와 버전, 관련 참조를 기록하고 필요한 곳에 인자·반환·예외의 의미를 설명한다. README의 Java·JSX 한국어 Javadoc·JSDoc 지침도 확인한다. Javadoc의 @param 뒤에는 인자 이름을 쓰고, JSX의 반환 설명에는 @returns를 쓴다. 기준 커밋의 추적 파일에서 별도 `AGENTS.md`는 확인되지 않았다. |
| 기능 코드와 마이그레이션 | 프런트는 `pages/`와 `features/`, 백엔드는 기능 패키지 아래 `controller/`, `service/`, `repository/`를 사용한다. DB 변경은 `backend/src/main/resources/db/migration/`에서 다음 버전 SQL을 추가한다. 이미 적용된 파일을 고치면 Flyway 검증과 배포 마이그레이션 식별에 영향을 준다. 참고 사례는 V16의 정리 마이그레이션이다. |

명령은 `develop 5da00af`의 README와 CI에 맞췄다. 실행 가능한 검증 근거는 CI 기록과 DB 테스트 코드이며, 작업자가 돌린 명령과 결과를 각 PR에 기록한다. [README](https://github.com/seulgae/seulgae-odyssey/blob/5da00af095347b783c990707843bfa33315c0281/README.md) · [CI 설정](https://github.com/seulgae/seulgae-odyssey/blob/5da00af095347b783c990707843bfa33315c0281/.github/workflows/ci.yml) · [Java 주석 작업 기록](https://github.com/seulgae/seulgae-odyssey/blob/5da00af095347b783c990707843bfa33315c0281/docs/worklog/2026-11-27-03-java-comment-standard.md)

## PR 본문 양식

- 변경 이유와 재현 경로
- 주요 변경과 영향 범위
- 실행한 명령과 결과, 필요한 경우 화면 캡처
- 데이터 마이그레이션이나 운영 설정 변경 여부
