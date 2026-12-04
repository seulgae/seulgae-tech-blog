---
title: 방명록·업무 게시판·내 자리·사원증 · 슬개 기술 연구소
date: 2026-11-30
createdAt: 2026-11-30T18:35:16+09:00
tags: Guestbook, Office, QA, Badge, PostgreSQL
summary: 게시판 입력, QA 상태, 미션 완료나 배지를 변경할 때 필요한 소스 경로와 검증 기준을 확인한다.
category: seulgae-tech-lab
---

[협업 문서 목차](/blog/seulgae-tech-lab-01-overview) · [회의 안건 API](/blog/seulgae-tech-lab-02-architecture) · [회원 등급과 권한](/blog/seulgae-tech-lab-11-auth-admin-and-observability)

## 작업 시작점

- **적용 범위** · 게시판 입력, QA 상태, 미션 완료나 배지를 변경할 때
- **먼저 열 파일** · `frontend/src/features/guestbook/GuestbookPanel.tsx`, `frontend/src/features/office/officeApi.ts`
- **변경 후 확인** · GuestbookServiceTest와 OfficeBoardsTest로 입력, QA 상태 전이, 일일 보상 중복을 확인한다.

## 글을 남기는 화면과 권한

로비의 GuestbookPanel은 guestbookApi로 `/api/guestbook`을 호출한다. 서버의 GuestbookController와 서비스·JDBC 저장소가 목록과 작성 요청을 처리한다. 회의 안건은 `/api/meeting-agendas`를 사용하며 상세 흐름은 [회의 안건 API 흐름](/blog/seulgae-tech-lab-02-architecture)에 있다. 두 게시판의 입력 제약과 권한을 하나로 가정하면 신규 UI가 잘못된 실패 메시지를 표시할 수 있다.

사내 아이디어와 QA는 officeApi에서 `/api/ideas`와 `/api/qa`로 나뉜다. 각 컨트롤러의 작성·변경 조건을 먼저 읽고, 각 도메인의 서비스와 저장소가 어떤 업무 기록을 남기는지 확인한다. V21은 두 도메인의 마이그레이션 근거다. 옛 연구 일지나 채용 테이블 이름은 현재 기능의 저장 위치로 사용하지 않는다.

## 업무 기록을 보상으로 바꿀 때

MyDeskPanel은 `/api/desk`의 과제 상태를 보여 준다. DeskServiceImpl은 일일 작업 완료 조건을 검사하고 이미 보상을 받은 경우 다시 받기를 거부한다. Java 연습 제출과 일일 보상 청구는 각각의 경로다. 사원증 화면과 `/api/badge`를 바꿀 때는 BadgeServiceImpl이 계산하는 역할·활동 기록·보상 조건을 확인한다. 새 미션을 추가할 때는 완료 조건, 보상 시점, 하루 경계와 반복 요청을 함께 검증한다.

방명록과 사내 UX의 프런트 테스트, 백엔드 JDBC를 사용하는 CI API 계약을 함께 읽는다. 운영 데이터로 중복 보상을 시험할 필요는 없다.

## 변경 후 회귀 확인

`OfficeBoardsTest.qaTicketsOnlyMoveForward`는 QA 상태 전환의 방향을, `dailyTasksAreCheckedFromRecordsAndRewardOnce`는 업무 기록에서 달성을 판단하고 보상을 한 번만 받는 경계를 확인한다. 안내 문구를 바꾸는 PR이라면 먼저 빈 상태와 저장 실패를 재현하고, 상태 전환을 바꾸는 PR에서는 한 건을 진행 방향으로 옮긴 뒤 역방향 요청을 별도로 확인한다. `GuestbookServiceTest.writesTrimmedEntriesNewestFirst`를 참고해 공백 처리와 등록 후 목록 순서도 함께 본다.

## 코드와 검증 근거

코드 기준은 `develop 9328d64`다. 아래 링크에서 구현과 자동 테스트의 검사 범위를 확인할 수 있다. 운영 동작은 배포 환경에서 별도로 확인한다.

- [방명록 UI](https://github.com/seulgae/seulgae-tech-lab/blob/9328d6442ca412f5cd5b390d32569e27bc985fef/frontend/src/features/guestbook/GuestbookPanel.tsx)
- [방명록 저장소](https://github.com/seulgae/seulgae-tech-lab/blob/9328d6442ca412f5cd5b390d32569e27bc985fef/backend/src/main/java/kr/seulgae/techlab/lobby/guestbook/repository/impl/JdbcGuestbookRepository.java)
- [사내 API](https://github.com/seulgae/seulgae-tech-lab/blob/9328d6442ca412f5cd5b390d32569e27bc985fef/frontend/src/features/office/officeApi.ts)
- [내 자리 서비스](https://github.com/seulgae/seulgae-tech-lab/blob/9328d6442ca412f5cd5b390d32569e27bc985fef/backend/src/main/java/kr/seulgae/techlab/office/desk/service/impl/DeskServiceImpl.java)
- [사원증 서비스](https://github.com/seulgae/seulgae-tech-lab/blob/9328d6442ca412f5cd5b390d32569e27bc985fef/backend/src/main/java/kr/seulgae/techlab/badge/service/impl/BadgeServiceImpl.java)
- [아이디어·QA 스키마](https://github.com/seulgae/seulgae-tech-lab/blob/9328d6442ca412f5cd5b390d32569e27bc985fef/backend/src/main/resources/db/migration/V21__idea_and_qa_boards.sql)
- [업무 UI 테스트](https://github.com/seulgae/seulgae-tech-lab/blob/9328d6442ca412f5cd5b390d32569e27bc985fef/frontend/tests/office-life.test.mjs)
