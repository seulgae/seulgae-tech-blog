---
title: 대시보드·일정·개발 과제·보상 · 슬개 오디세이
date: 2026-11-30
createdAt: 2026-11-30T18:35:16+09:00
tags: Dashboard, Todo, Rewards, PostgreSQL
summary: 오늘 할 일, 달력, 완료·선택 삭제 또는 월별 보상을 바꿀 때 필요한 소스 경로와 검증 기준을 확인한다.
category: seulgae-odyssey
---

[협업 문서 목차](/blog/seulgae-odyssey-01-overview) · [AI 결과로 개발 과제 등록](/blog/seulgae-odyssey-09-auth-and-import) · [달력의 공고 마감](/blog/seulgae-odyssey-11-job-postings)

## 작업 시작점

- **적용 범위** · 오늘 할 일, 달력, 완료·선택 삭제 또는 월별 보상을 바꿀 때
- **먼저 열 파일** · `frontend/src/pages/TodosPage.jsx`, `frontend/src/pages/DashboardPage.jsx`
- **변경 후 확인** · ApiFlowDbTest와 RewardFlowDbTest에서 완료와 월 경계를 확인하고 대시보드 집계를 비교한다.

## 일정 한 건이 보이는 화면

홈의 DashboardPage는 요약과 마감 달력을 조합한다. `/api/v1/dashboard`의 DashboardServiceImpl은 회원 ID로 할 일·학습 집계 및 지원 상태별 수를 읽고, 일부 개별 항목을 함께 반환한다. 상태가 하나도 없는 경우도 기본 집계에 포함해 화면이 안정된 형태를 받는다. 달력이나 목록 수가 어긋나면 대시보드 집계 조건과 컴포넌트의 날짜 필터를 각각 확인한다.

`/today-todos`와 `/todos`는 TodosPage를 공유한다. 오늘 보기는 가까운 마감 목록을 보여 주고 일정 플래너는 주·월간 보기와 선택 삭제를 제공한다. `DevAssignmentsPage`와 `DevAssignmentDetailPage`도 별도 라우트에서 할 일 레코드의 개발 과제 정보를 편집한다. 목록과 상세에서 같은 항목을 바꿀 수 있어 공통 API의 날짜·완료 상태 해석이 중요하다.

## 완료와 보상은 어디서 결정하나

완료 체크는 `PATCH /api/v1/todos/{todoId}/completed`를 통해 TodoController → TodoServiceImpl → 회원 범위 저장소로 간다. 선택 삭제에는 전용 API가 있다. 보상 카드는 `/api/v1/rewards`에서 완료 기록에 따른 월별 요약을 읽으며, 설정·식비 예산·지출 기록은 RewardController가 각각 처리한다. 지출 가능액과 월 한도는 서버에서 다시 계산한다. 카드에 표시된 값이 오래된 경우 서버가 변경을 거절할 수 있으므로 최신 요약을 다시 읽어야 한다.

첫 변경에서 완료·미완료, 다른 회원의 항목, 월 경계, 한도를 넘는 지출을 함께 확인한다. `ApiFlowDbTest`와 `RewardFlowDbTest`가 API 및 보상 DB 흐름을 확인할 출발점이다.

## 변경 후 회귀 확인

`RewardFlowDbTest.earnsOnThreeCompletionsAndKeepsPreviousMonthSeparate`는 일반 할 일을 API로 만들어 완료한 뒤 지난달 말의 완료 기록을 따로 넣는다. 현재 월의 지출이 가용액을 넘는 경우 `409`인지, 기준을 수정해도 이전 달 설정이 남는지를 함께 검사한다. 보상 UI만 고치는 첫 PR이라면 완료 2건에서 3건으로 넘어가는 순간, 완료를 되돌리는 순간, 지난달 조회를 차례로 확인한다. 선택 삭제 UI를 바꾼 경우에는 체크한 항목만 지워지고 남은 목록과 보상 카드가 각각 다시 계산되는지 확인한다.

## 코드와 검증 근거

코드 기준은 `develop 5da00af`다. 아래 링크에서 구현과 자동 테스트의 검사 범위를 확인할 수 있다. 운영 동작은 배포 환경에서 별도로 확인한다.

- [Todo 화면](https://github.com/seulgae/seulgae-odyssey/blob/5da00af095347b783c990707843bfa33315c0281/frontend/src/pages/TodosPage.jsx)
- [개발 과제 상세](https://github.com/seulgae/seulgae-odyssey/blob/5da00af095347b783c990707843bfa33315c0281/frontend/src/pages/DevAssignmentDetailPage.jsx)
- [집계 서비스](https://github.com/seulgae/seulgae-odyssey/blob/5da00af095347b783c990707843bfa33315c0281/backend/src/main/java/com/seulgae/odyssey/dashboard/service/impl/DashboardServiceImpl.java)
- [할 일 서비스](https://github.com/seulgae/seulgae-odyssey/blob/5da00af095347b783c990707843bfa33315c0281/backend/src/main/java/com/seulgae/odyssey/todo/service/impl/TodoServiceImpl.java)
- [보상 컨트롤러](https://github.com/seulgae/seulgae-odyssey/blob/5da00af095347b783c990707843bfa33315c0281/backend/src/main/java/com/seulgae/odyssey/reward/RewardController.java)
- [보상 DB 테스트](https://github.com/seulgae/seulgae-odyssey/blob/5da00af095347b783c990707843bfa33315c0281/backend/src/test/java/com/seulgae/odyssey/RewardFlowDbTest.java)
