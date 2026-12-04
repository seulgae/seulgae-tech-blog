---
title: 학습 진도·문제집·답안·채점 · 슬개 오디세이
date: 2026-11-30
createdAt: 2026-11-30T18:35:16+09:00
tags: Study, Books, JPA, Validation
summary: 학습 카드와 정렬, 문제집 구독, 답안 저장이나 채점을 변경할 때 필요한 소스 경로와 검증 기준을 확인한다.
category: seulgae-odyssey
---

[협업 문서 목차](/blog/seulgae-odyssey-01-overview) · [로그인과 가져오기](/blog/seulgae-odyssey-09-auth-and-import) · [대시보드 학습 요약](/blog/seulgae-odyssey-07-planner-and-rewards)

## 작업 시작점

- **적용 범위** · 학습 카드와 정렬, 문제집 구독, 답안 저장이나 채점을 변경할 때
- **먼저 열 파일** · `frontend/src/pages/StudiesPage.jsx`, `frontend/src/pages/BookReaderPage.jsx`
- **변경 후 확인** · BookFlowDbTest, BookSubscriptionDbTest, BookGradingDbTest를 변경 범위에 맞춰 확인한다.

## 책을 등록하고 풀기

BooksPage에서 문제집을 둘러보고 등록·구독한다. BookReaderPage는 선택한 문제집과 장을 열고 답안을 저장한다. API는 `/api/v1/books` 아래에 문제집 미리보기와 등록, 장 읽기, 구독·해지, 문항 답안을 따로 둔다. BookServiceImpl은 문제집 구조를, BookSubscriptionServiceImpl은 회원별 연결을 담당한다. 공유 문제 내용과 회원의 답안을 같은 생명주기로 다루면 다른 구독자의 기록을 건드릴 수 있다.

채점은 서비스가 만드는 프롬프트와 사용자가 붙여 넣은 결과를 연결한다. BookGradingServiceImpl은 문제집 구독을 확인하고 제출 내용을 저장된 문항과 답안에 대조한다. 형식 오류나 대상 불일치는 입력 오류로 반환한다. 실제 정답 판단에 외부 도구를 썼더라도 서버의 책임은 등록된 대상에 맞는 결과만 반영하는 것이다.

## 진도와 문제집 연결

StudiesPage에서 학습 항목과 진도를 관리한다. `/api/v1/studies`의 StudyServiceImpl과 저장소를 거쳐 회원별 학습 레코드를 처리하며, 구독 문제집 연결과 문제집 자체의 편집은 서로 다른 동작이다. 학습 진도 UI를 바꾼다면 일반 학습 항목과 구독 문제집을 연결한 항목을 각각 열고, 구독하지 않은 문제집의 채점 요청이 거부되는지도 확인한다. BookFlowDbTest, BookSubscriptionDbTest, BookGradingDbTest를 읽으면 어떤 데이터 상태를 준비해야 하는지 알 수 있다.

## 변경 후 회귀 확인

`BookFlowDbTest.onlyOwnerCanEditOrDelete`와 `hiddenBookInvisibleToOthers`의 사용자 구성을 먼저 읽으면 목록 권한을 바꾸는 PR에서 필요한 두 계정을 준비할 수 있다. 채점 UI를 바꿀 때는 미채점 서술형이 프롬프트에 들어가는지 확인하고, 다른 문제집 문항 ID 또는 범위를 벗어난 점수를 붙여넣는다. `BookGradingDbTest.promptContainsOnlyPendingEssays`, `gradesRejectForeignQuestion`, `gradesRejectOutOfRange`가 현재 경계를 보여 준다. 진도 수정 후 구독 목록의 정렬과 페이지도 함께 확인한다.

## 코드와 검증 근거

코드 기준은 `develop 5da00af`다. 아래 링크에서 구현과 자동 테스트의 검사 범위를 확인할 수 있다. 운영 동작은 배포 환경에서 별도로 확인한다.

- [문제집 화면](https://github.com/seulgae/seulgae-odyssey/blob/5da00af095347b783c990707843bfa33315c0281/frontend/src/pages/BooksPage.jsx)
- [문제집 읽기](https://github.com/seulgae/seulgae-odyssey/blob/5da00af095347b783c990707843bfa33315c0281/frontend/src/pages/BookReaderPage.jsx)
- [진도 화면](https://github.com/seulgae/seulgae-odyssey/blob/5da00af095347b783c990707843bfa33315c0281/frontend/src/pages/StudiesPage.jsx)
- [문제집 API](https://github.com/seulgae/seulgae-odyssey/blob/5da00af095347b783c990707843bfa33315c0281/backend/src/main/java/com/seulgae/odyssey/book/controller/BookController.java)
- [채점 서비스](https://github.com/seulgae/seulgae-odyssey/blob/5da00af095347b783c990707843bfa33315c0281/backend/src/main/java/com/seulgae/odyssey/book/service/impl/BookGradingServiceImpl.java)
- [진도 서비스](https://github.com/seulgae/seulgae-odyssey/blob/5da00af095347b783c990707843bfa33315c0281/backend/src/main/java/com/seulgae/odyssey/study/service/impl/StudyServiceImpl.java)
- [채점 DB 테스트](https://github.com/seulgae/seulgae-odyssey/blob/5da00af095347b783c990707843bfa33315c0281/backend/src/test/java/com/seulgae/odyssey/BookGradingDbTest.java)
