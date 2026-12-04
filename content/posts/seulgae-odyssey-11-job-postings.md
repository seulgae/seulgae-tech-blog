---
title: 채용 공고 검색·가져오기·마감 달력 · 슬개 오디세이
date: 2026-11-30
createdAt: 2026-11-30T18:35:16+09:00
tags: 슬개 오디세이, 채용 공고, 검색, 페이지네이션, PostgreSQL
summary: 공고 검색 조건, 가져오기, 페이지네이션 또는 달력 마감을 바꿀 때 필요한 소스 경로와 검증 기준을 확인한다.
category: seulgae-odyssey
---

[협업 문서 목차](/blog/seulgae-odyssey-01-overview) · [회원의 지원 기록과 공고 연결](/blog/seulgae-odyssey-02-architecture) · [일반 데이터 가져오기](/blog/seulgae-odyssey-09-auth-and-import)

## 작업 시작점

- **적용 범위** · 공고 검색 조건, 가져오기, 페이지네이션 또는 달력 마감을 바꿀 때
- **먼저 열 파일** · `frontend/src/pages/JobPostingsPage.jsx`
- **변경 후 확인** · JobPostingFlowDbTest에서 중복 URL, 오류 행, 페이지 이동과 월 경계를 확인한다.

## 공고를 찾는 조건과 저장하는 조건

`frontend/src/pages/JobPostingsPage.jsx`의 검색창, 마감 포함 여부와 정렬은 URL의 쿼리 파라미터로 관리한다. 값을 바꾸면 페이지를 처음으로 돌려 보내고, 화면의 페이지 번호를 서버의 0부터 시작하는 번호로 변환한다. 서버는 `/api/v1/job-postings`에서 검색어와 조건을 `posting/repository/JobPostingSpecs.java`로 넘긴다. `JobPostingServiceImpl.list`는 조회 페이지의 공고 ID로 현재 회원의 연결된 지원 기록을 한 번에 읽어 카드 응답에 붙인다. 결과가 줄어서 요청한 페이지가 범위를 벗어나면 마지막 페이지를 다시 조회한다.

공고 찾기 팝업인 `frontend/src/features/posting/FindPostingsDialog.jsx`는 검색 조건으로 프롬프트를 만든다. `POST /api/v1/job-postings/prompt`는 정규화된 조건을 회원별로 저장하고 이미 등록된 최근 URL을 프롬프트의 제외 목록에 넣는다. 사용자가 결과를 붙여넣으면 `POST /preview`에서 표시할 행·오류·중복을 계산하고, 최종 `POST /api/v1/job-postings`에서 계획을 다시 계산한 뒤 신규 공고만 기록한다. 동일 URL로 판단하는 기준은 `UrlKey.java`에서 확인한다.

가져오기 정책은 [일반 할 일 가져오기](/blog/seulgae-odyssey-09-auth-and-import)와 다르다. 공고의 유효한 신규 행은 일부 입력 행이 잘못돼도 저장할 수 있다. 등록할 신규 행이 없고 파싱 오류가 남아 있으면 요청이 실패한다. 미리보기 숫자와 저장 응답의 등록·중복·오류 건수를 각각 표시해야 사용자에게 실제 반영 결과를 알려줄 수 있다.

## 달력 조회와 공고 삭제

홈 달력은 `GET /api/v1/job-postings/deadlines?monthStart=2026-11-01`로 마감 요약을 가져온다. 서비스는 기준일을 해당 월 첫날로 바꾸고 다음 달 첫날을 상한으로 사용한다. 월간 달력 조회와 채용 공고의 페이지 목록은 요청이 분리된다. 목록의 필터나 페이지 번호가 달력 표시를 제한한다고 가정하면 마감 계산을 다른 곳에서 고치게 된다.

공고 삭제는 등록자가 요청할 수 있다. `JobPostingServiceImpl.delete`는 공고와 지원 기록의 연결을 끊고 공고를 삭제한다. 기존 회원 지원 기록은 남는다. 개별 사용자가 공고 카드에서 지원 연결을 해제하는 동작은 [지원 기록 연결 흐름](/blog/seulgae-odyssey-02-architecture)에서 별도로 다룬다.

## 변경 후 회귀 확인

| 변경 | 넣어 볼 데이터 | 기대 결과와 확인할 테스트 |
| --- | --- | --- |
| 입력 미리보기나 결과 안내 | 같은 URL 두 줄, 유효한 신규 행과 오류 행이 섞인 텍스트 | 중복을 한 번만 처리한다. 유효한 신규 행과 실패 행의 수를 구분한다. `JobPostingFlowDbTest.sameUrlTwiceInOnePasteCreatesOne`과 `importSkipsErrorRows`가 현재 계약을 보여 준다. |
| 정렬, 마감 필터, 페이지 이동 | 열린 공고와 지난 공고가 섞인 여러 페이지 | 기본 목록은 마감 지난 공고를 제외한다. 필터 변경과 페이지 이동이 기대하는 서버 페이지를 요청한다. `closedHiddenByDefault`와 `sortAndPaging`를 확인한다. |
| 달력에서 공고 선택 | 월 마지막 날 마감과 다음 달 첫날 마감 | 조회 대상 월에 속한 공고만 응답에 포함된다. `calendarDeadlinesOnlyIncludeRequestedMonth`가 날짜 경계를 검사한다. |

기준은 `develop 5da00af095347b783c990707843bfa33315c0281`이다. 위 항목은 소스와 DB 테스트의 확인 범위다. 실제 채용 사이트 데이터의 정확성이나 외부 사이트 제출은 확인 범위에 포함하지 않았다. [공고 화면](https://github.com/seulgae/seulgae-odyssey/blob/5da00af095347b783c990707843bfa33315c0281/frontend/src/pages/JobPostingsPage.jsx) · [공고 서비스](https://github.com/seulgae/seulgae-odyssey/blob/5da00af095347b783c990707843bfa33315c0281/backend/src/main/java/com/seulgae/odyssey/posting/service/impl/JobPostingServiceImpl.java) · [공고 DB 테스트](https://github.com/seulgae/seulgae-odyssey/blob/5da00af095347b783c990707843bfa33315c0281/backend/src/test/java/com/seulgae/odyssey/JobPostingFlowDbTest.java)
