---
title: 화면별 소스 경로 · 슬개 오디세이
date: 2026-11-30
createdAt: 2026-11-30T18:35:16+09:00
tags: 슬개 오디세이, 일정 플래너, 학습, 뽀모도로, 인증
summary: 사용자 화면이나 API의 담당 파일을 빠르게 찾을 때 필요한 소스 경로와 검증 기준을 확인한다.
category: seulgae-odyssey
---

[협업 문서 목차](/blog/seulgae-odyssey-01-overview) · [공통 구조](/blog/seulgae-odyssey-02-architecture) · [개발 환경과 PR](/blog/seulgae-odyssey-04-first-pr)

## 작업 시작점

- **적용 범위** · 사용자 화면이나 API의 담당 파일을 빠르게 찾을 때
- **먼저 열 파일** · `frontend/src/app/App.jsx`
- **변경 후 확인** · 수정 대상의 문서에서 화면 진입점, 서버 코드와 회귀 범위를 찾는다.

`frontend/src/app/App.jsx`에 등록된 사용자 화면과 화면 밖에서 쓰이는 인증·가져오기·푸시 API를 기준으로 정리했다. 표의 백엔드 경로는 `backend/src/main/java/com/seulgae/odyssey/` 아래를 가리킨다. 프런트 API 함수는 대부분 `frontend/src/api/odyssey.js`에 모여 있다. 기준은 `develop 5da00af095347b783c990707843bfa33315c0281`이다. [라우트와 브랜치 기준](https://github.com/seulgae/seulgae-odyssey/blob/5da00af095347b783c990707843bfa33315c0281/frontend/src/app/App.jsx)

## 홈, 일정과 보상

| 기능 | 프런트 진입점 | 백엔드와 첫 확인 지점 |
| --- | --- | --- |
| 홈 대시보드와 마감 달력 | `frontend/src/pages/DashboardPage.jsx`, `frontend/src/features/calendar/DeadlineCalendar.jsx` | `dashboard/controller/DashboardController.java`의 `/api/v1/dashboard`와 달력에 쓰이는 할 일·채용 공고 마감 조회. 월을 넘겨 일정과 공고가 함께 갱신되는지 본다. |
| 오늘 할 일·일정 플래너 | `frontend/src/pages/TodosPage.jsx`. `/today-todos`는 오늘과 내일이 마감인 할 일, `/todos`는 주간·월간 등 기간 조회에 쓰인다. | `todo/controller/TodoController.java`. 완료 상태를 바꾸는 `PATCH /{todoId}/completed`와 선택 항목을 지우는 `POST /bulk-delete`의 계약이 분리돼 있다. |
| 계획 달성 보상 | `TodosPage.jsx`의 `frontend/src/features/todo/FoodRewardCard.jsx`와 `/api/v1/rewards` | `reward/RewardController.java`. 달성 기준·적립액 설정, 식비 예산, 사용 금액 기록을 관리한다. |
| 개발 과제 | `frontend/src/features/todo/DevAssignmentDialog.jsx`, `frontend/src/pages/DevAssignmentsPage.jsx`, `DevAssignmentDetailPage.jsx` | `ingest/service/impl/ImportServiceImpl.java`가 개발 과제로 저장한 할 일을 목록과 상세에서 읽는다. 시작일과 마감일이 있는 과제는 달력에서도 확인한다. |

할 일 완료 요청은 대상의 회원 소유권을 확인한 뒤 완료 상태와 시각을 기록한다. 보상은 한국 시간 기준으로 선택한 월의 완료 시각을 집계하고 개발 과제는 제외한다. 완료를 취소하거나 이번 달 적립 조건을 수정하면 집계가 달라질 수 있다. 월 경계와 이전 달 조회, 사용액 차감은 `backend/src/test/java/com/seulgae/odyssey/RewardFlowDbTest.java`에서 확인한다. 목록을 변경하는 작업은 오늘 할 일, 플래너, 홈 달력과 보상 요약에 함께 영향을 주는지 확인한다. [완료 API](https://github.com/seulgae/seulgae-odyssey/blob/5da00af095347b783c990707843bfa33315c0281/backend/src/main/java/com/seulgae/odyssey/todo/controller/TodoController.java) · [보상 통합 테스트](https://github.com/seulgae/seulgae-odyssey/blob/5da00af095347b783c990707843bfa33315c0281/backend/src/test/java/com/seulgae/odyssey/RewardFlowDbTest.java)

## 학습, 도서, 채용과 AI 가져오기

| 기능 | 어디를 열고 어떤 동작을 확인할까 |
| --- | --- |
| 학습 진도 `/studies` | `frontend/src/pages/StudiesPage.jsx` → `study/controller/StudyController.java` → `study/repository/StudyRepository.java`. 회원별 생성 시각과 ID 오름차순으로 조회한 결과를 화면에서 9개씩 나눈다. 진도를 수정해도 생성 순서가 유지되는지 확인한다. |
| 학습 목록·리더 `/books`, `/books/:bookId` | `frontend/src/pages/BooksPage.jsx`와 `BookReaderPage.jsx` → `book/controller/BookController.java`. 도서 미리보기·등록, 장 읽기, 구독, 답안 저장과 채점 입력이 이 API에 있다. `BookFlowDbTest`·`BookSubscriptionDbTest`·`BookGradingDbTest`는 서로 다른 흐름을 다룬다. |
| 채용 공고·회사 지원 `/postings`, `/jobs` | `frontend/src/pages/JobPostingsPage.jsx`와 `JobsPage.jsx` → `posting/controller/JobPostingController.java` 및 `job/controller/JobApplicationController.java`. 공고 자체와 회원별 지원 기록은 수명 주기가 다르다. [지원 연결의 상세 흐름](/blog/seulgae-odyssey-02-architecture) |
| AI 결과를 붙여넣는 가져오기 | `frontend/src/features/import/ChatGptImportPanel.jsx`와 `DevAssignmentDialog.jsx` → `ingest/controller/ImportController.java`. 프롬프트를 복사하고 생성된 JSON을 미리 본 뒤 저장한다. 저장 트랜잭션에서도 결과를 검증한다. 도서와 채용 공고는 각 컨트롤러의 별도 가져오기 계약을 사용한다. |

개발 과제의 날짜·우선순위·정의서가 기대와 다르면 프롬프트, 가져오기 검증, 상세 페이지의 메모 해석을 차례로 본다. 가져오기 변경은 `ImportPayloadParserTest`와 `ImportFlowDbTest`에서 파싱 실패, 미리보기, 저장을 확인한다. [가져오기 서비스](https://github.com/seulgae/seulgae-odyssey/blob/5da00af095347b783c990707843bfa33315c0281/backend/src/main/java/com/seulgae/odyssey/ingest/service/impl/ImportServiceImpl.java) · [도서 API](https://github.com/seulgae/seulgae-odyssey/blob/5da00af095347b783c990707843bfa33315c0281/backend/src/main/java/com/seulgae/odyssey/book/controller/BookController.java)

## 타이머, 로그인과 알림

- **뽀모도로**는 `frontend/src/pages/PomodoroPage.jsx`에서 집중·휴식·반복을 관리한다. 현재 시각과 마감 시각의 차이로 남은 시간을 계산하며 화면 깨우기 잠금은 브라우저 지원과 화면 가시성에 따라 달라진다. 알림 권한과 진동도 플랫폼에 의존한다. 이 타이머에는 별도 서버 API 경로가 없고, 새로고침하면 컴포넌트 상태가 사라진다. [타이머 구현](https://github.com/seulgae/seulgae-odyssey/blob/5da00af095347b783c990707843bfa33315c0281/frontend/src/pages/PomodoroPage.jsx)
- **계정과 로그인**은 `frontend/src/auth/AuthProvider.jsx`와 `frontend/src/features/auth/AuthDialog.jsx`에서 시작한다. `member/controller/AuthController.java`가 회원가입, 아이디 로그인, 현재 사용자 조회와 카카오 콜백을 처리한다. 상태 변경 요청은 공통 HTTP 계층의 CSRF 처리까지 함께 본다. 카카오 증상은 `KakaoAuthControllerTest`의 계약부터 확인한다. [인증 컨트롤러](https://github.com/seulgae/seulgae-odyssey/blob/5da00af095347b783c990707843bfa33315c0281/backend/src/main/java/com/seulgae/odyssey/member/controller/AuthController.java)
- **정기 요약과 앱 내 알림**은 `notification/`과 `push/`에 있다. 브라우저 타이머의 알림과 별도로 서버 Outbox와 Kafka를 추적한다. [Kafka 알림 구현](/blog/seulgae-odyssey-03-notification-flow)

화면과 API 범위는 소스에서 확인했다. 표의 테스트 이름은 회귀 확인을 시작할 위치다. 운영 계정의 보상·도서 데이터, OAuth 로그인과 실제 휴대폰의 진동은 이번 기능 지도에서 검증하지 않았다.

알림 변경은 서버의 `NotificationDbTest.java`와 `PushKafkaFlowTest.java`, 계획 달성 보상은 `RewardFlowDbTest.java`에서 해당 동작의 단언을 찾는다. 테스트 파일은 `backend/src/test/java/com/seulgae/odyssey/`에 있다.

## 관련 기능 문서

- [대시보드·할 일·개발 과제와 보상](/blog/seulgae-odyssey-07-planner-and-rewards)
- [학습 진도·문제집·답안과 채점](/blog/seulgae-odyssey-08-study-and-books)
- [로그인·세션과 ChatGPT 가져오기](/blog/seulgae-odyssey-09-auth-and-import)
- [뽀모도로 타이머와 완료 알림](/blog/seulgae-odyssey-10-pomodoro)

- [채용 공고 가져오기와 마감 달력](/blog/seulgae-odyssey-11-job-postings)
