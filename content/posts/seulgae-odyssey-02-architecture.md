---
title: 화면·API 구조와 지원 기록 연결 · 슬개 오디세이
date: 2026-11-30
createdAt: 2026-11-30T18:35:16+09:00
category: seulgae-odyssey
tags: React Router, Material UI, Spring Boot, JPA, PostgreSQL
summary: 새 화면, 라우트, API를 추가하거나 공고와 회원별 지원 기록을 연결할 때 필요한 소스 경로와 검증 기준을 확인한다.
---

[협업 문서 목차](/blog/seulgae-odyssey-01-overview) · [공고 검색과 등록](/blog/seulgae-odyssey-11-job-postings) · [로그인과 세션](/blog/seulgae-odyssey-09-auth-and-import)

## 작업 시작점

- **적용 범위** · 새 화면, 라우트, API를 추가하거나 공고와 회원별 지원 기록을 연결할 때
- **먼저 열 파일** · `frontend/src/app/App.jsx`
- **변경 후 확인** · JobPostingApplyDbTest.java에서 연결과 해제를 확인한 뒤 로그인 상태별 라우트와 API를 확인한다.

## 화면이 시작되는 곳

`frontend/src/main.jsx`가 React를 마운트한다. `frontend/src/app/App.jsx`는 BrowserRouter와 AuthProvider를 묶고 경로를 AppLayout 아래 등록한다. 메뉴와 공통 골격은 `frontend/src/components/layout/AppLayout.jsx`, 경로별 조합은 `frontend/src/pages/`, 기능 단위 카드나 대화상자는 `frontend/src/features/`에 있다. `/today-todos`와 `/todos`는 같은 TodosPage를 쓰되 전자는 `upcomingOnly`를 전달한다. 화면을 추가할 때 진입점, 메뉴 노출, 로그인 상태의 세 가지를 함께 확인한다. [App.jsx](https://github.com/seulgae/seulgae-odyssey/blob/5da00af095347b783c990707843bfa33315c0281/frontend/src/app/App.jsx) · [AppLayout.jsx](https://github.com/seulgae/seulgae-odyssey/blob/5da00af095347b783c990707843bfa33315c0281/frontend/src/components/layout/AppLayout.jsx)

백엔드는 `OdysseyApplication.java`에서 시작한다. `global/config/SecurityConfig.java`에서 인증 정책을 확인하고, `posting`·`job`·`todo`처럼 업무별 패키지 안에서 controller, service, repository, dto, entity를 찾는다. Vite 개발 프록시와 운영 Nginx 모두 `/api`를 백엔드로 전달한다. SPA 주소를 직접 열 때는 운영 Nginx의 HTML fallback이 React Router의 진입을 돕는다. [OdysseyApplication.java](https://github.com/seulgae/seulgae-odyssey/blob/5da00af095347b783c990707843bfa33315c0281/backend/src/main/java/com/seulgae/odyssey/OdysseyApplication.java) · [SecurityConfig.java](https://github.com/seulgae/seulgae-odyssey/blob/5da00af095347b783c990707843bfa33315c0281/backend/src/main/java/com/seulgae/odyssey/global/config/SecurityConfig.java) · [nginx.conf](https://github.com/seulgae/seulgae-odyssey/blob/5da00af095347b783c990707843bfa33315c0281/frontend/nginx.conf)

## 공고를 내 지원 현황에 담기

```text
/postings → JobPostingsPage → JobPostingCard
  → applyJobPosting → POST /api/v1/job-postings/{id}/application
  → JobPostingController → JobPostingServiceImpl.apply
  → JobPostingRepository + JobApplicationRepository → PostgreSQL
  → 카드 갱신, /jobs에서는 회원 자신의 지원 기록 조회
```

- 공고 페이지는 검색 결과를 카드로 그리며 변경 시 다시 읽는다. API 함수는 `api/odyssey.js`에 있고, 공통 요청 처리는 `api/client.js`에서 읽는다. [JobPostingsPage.jsx](https://github.com/seulgae/seulgae-odyssey/blob/5da00af095347b783c990707843bfa33315c0281/frontend/src/pages/JobPostingsPage.jsx) · [odyssey.js](https://github.com/seulgae/seulgae-odyssey/blob/5da00af095347b783c990707843bfa33315c0281/frontend/src/api/odyssey.js)
- 컨트롤러는 요청 DTO의 초기 상태와 인증 Principal을 서비스에 넘긴다. 서비스는 초기 상태를 `INTERESTED` 또는 `APPLIED`로 제한한다. 이미 연결된 공고는 충돌로 처리한다. [JobPostingController.java](https://github.com/seulgae/seulgae-odyssey/blob/5da00af095347b783c990707843bfa33315c0281/backend/src/main/java/com/seulgae/odyssey/posting/controller/JobPostingController.java) · [JobPostingServiceImpl.java](https://github.com/seulgae/seulgae-odyssey/blob/5da00af095347b783c990707843bfa33315c0281/backend/src/main/java/com/seulgae/odyssey/posting/service/impl/JobPostingServiceImpl.java)
- 서비스는 같은 회원의 수동 기록에 URL 정규화 키가 맞으면 기존 기록을 연결한다. 이미 진행된 단계는 유지하고 관심에서 지원 완료로 올리는 경우만 반영한다. 새로 만든 기록에는 공고 출처를 표시하므로 연결 해제 시 수동 기록과 자동 생성 기록을 다르게 처리할 수 있다. 여러 저장소 변경은 `apply`의 트랜잭션 안에서 일어난다. [UrlKey.java](https://github.com/seulgae/seulgae-odyssey/blob/5da00af095347b783c990707843bfa33315c0281/backend/src/main/java/com/seulgae/odyssey/posting/service/impl/UrlKey.java) · [지원 연결 마이그레이션 V8](https://github.com/seulgae/seulgae-odyssey/blob/5da00af095347b783c990707843bfa33315c0281/backend/src/main/resources/db/migration/V8__add_job_application_from_posting.sql)
- `/jobs`는 별도 `JobApplicationController`를 통해 로그인 회원의 목록·상태 변경을 처리한다. 공고 쪽 연결 정책을 변경할 때는 지원 목록이 기존 진행 단계와 출처를 어떻게 소비하는지도 본다. [JobApplicationController.java](https://github.com/seulgae/seulgae-odyssey/blob/5da00af095347b783c990707843bfa33315c0281/backend/src/main/java/com/seulgae/odyssey/job/controller/JobApplicationController.java) · [JobApplicationRepository.java](https://github.com/seulgae/seulgae-odyssey/blob/5da00af095347b783c990707843bfa33315c0281/backend/src/main/java/com/seulgae/odyssey/job/repository/JobApplicationRepository.java)

## 변경을 어디에 둘까

새 화면은 기존 페이지와 라우트에서 시작해 재사용할 UI를 해당 기능 폴더에서 찾는다. 새 API는 핸들러만 추가하기 전에 응답 DTO와 회원 소유권 검사, 저장소의 쿼리 범위를 정한다. 공고 검색·등록 변화와 지원 전환은 `docs/superpowers/specs/2026-11-27-job-posting-design.md`를 읽되, 실제 동작은 위 서비스와 DB 테스트를 기준으로 확인한다. `JobPostingApplyDbTest`는 DB에서 공고를 지원 기록에 연결하는 계약을 읽을 출발점이다. 외부 구직 사이트에 실제로 지원서를 제출하는 동작은 이 흐름에서 확인되지 않는다. [공고 설계](https://github.com/seulgae/seulgae-odyssey/blob/5da00af095347b783c990707843bfa33315c0281/docs/superpowers/specs/2026-11-27-job-posting-design.md) · [JobPostingApplyDbTest.java](https://github.com/seulgae/seulgae-odyssey/blob/5da00af095347b783c990707843bfa33315c0281/backend/src/test/java/com/seulgae/odyssey/JobPostingApplyDbTest.java)

기준은 목차의 `develop 5da00af`다. 알림을 바꿀 때는 [서버 알림 구현](/blog/seulgae-odyssey-03-notification-flow)의 별도 트랜잭션 경계를 본다.
