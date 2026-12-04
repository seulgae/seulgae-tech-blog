---
title: 공간·패널별 소스 경로 · 슬개 기술 연구소
date: 2026-11-30
createdAt: 2026-11-30T18:35:16+09:00
tags: 슬개 기술 연구소, Phaser, 미니게임, 인벤토리, 기술 블로그
summary: 게임 안의 공간이나 버튼에서 해당 React 패널과 API를 찾을 때 필요한 소스 경로와 검증 기준을 확인한다.
category: seulgae-tech-lab
---

[협업 문서 목차](/blog/seulgae-tech-lab-01-overview) · [화면과 API 연결](/blog/seulgae-tech-lab-02-architecture) · [개발 환경과 PR](/blog/seulgae-tech-lab-04-first-pr)

## 작업 시작점

- **적용 범위** · 게임 안의 공간이나 버튼에서 해당 React 패널과 API를 찾을 때
- **먼저 열 파일** · `shared/lobby-world.json`, `frontend/src/components/GameCanvas.tsx`
- **변경 후 확인** · 공간에서 패널을 찾고 관련 도메인 문서에서 API, 데이터와 테스트를 확인한다.

연구소의 기능은 브라우저 주소보다 로비 안의 문, 오브젝트와 메뉴를 통해 드러난다. `shared/lobby-world.json`과 `frontend/src/game/maps/rooms.ts`에서 공간을 찾고, `frontend/src/components/GameCanvas.tsx`에서 게임 이벤트가 어떤 React 패널을 여는지 본다. 아래 경로는 `develop 9328d6442ca412f5cd5b390d32569e27bc985fef` 기준이다. [패널 연결 지점](https://github.com/seulgae/seulgae-tech-lab/blob/9328d6442ca412f5cd5b390d32569e27bc985fef/frontend/src/components/GameCanvas.tsx)

## 공간에서 기능까지 찾아가기

표의 UI 경로는 `frontend/src/features/` 아래, 서버 패키지는 `backend/src/main/java/kr/seulgae/techlab/` 아래에 있다.

| 공간·기능 | 화면 진입점 | API와 서버 담당 |
| --- | --- | --- |
| 로비 방명록과 입장 연출 | `guestbook/GuestbookPanel.tsx`, `intro/IntroPanel.tsx` | 방명록 `/api/guestbook`, `lobby/guestbook/`. 로비 최초 진입 연출의 패널 연결은 `GameCanvas.tsx`에서 본다. |
| 회의실 | `boards/AgendaPanel.tsx`, `multiplayer/components/ChatPanel.tsx` | 회의 안건 `/api/meeting-agendas`와 `meeting/agendas/`. 플레이어 이동·채팅은 `/ws/lobby`와 `multiplayer/lobby/`. [안건 API](/blog/seulgae-tech-lab-02-architecture) · [회의실 실시간 연결](/blog/seulgae-tech-lab-03-multiplayer) |
| 업무 공간 | `office/MyDeskPanel.tsx`, `office/officeApi.ts` | 내 자리 `/api/desk`, 의견 게시판 `/api/ideas`, QA `/api/qa`. 구현은 `office/desk/`, `office/idea/`, `office/qa/`. |
| 서가·숙소 | `books/BookPanel.tsx`, `books/techBooks.ts`, `dorm/dormApi.ts` | 서가는 프런트 자료 정의부터, 숙소의 가구·상태 변경은 `/api/dorm`과 `dorm/`부터 확인한다. |
| 기술 자료와 서버 화면 | `lab/components/ServerRackPanel.tsx`, `ServerBlogPanel.tsx`, `LabInfoPanel.tsx`, `pulls/PullsPanel.tsx` | `/api/lab` 하위 상태·빌드·PR·용량 관련 API. `lab/status/`, `lab/pulls/`, `lab/capacity/`에서 데이터 출처와 실패 응답을 확인한다. |

방명록을 예로 들면 `GuestbookPanel`의 조회·작성은 `guestbookApi.ts`에서 `/api/guestbook`을 호출한다. `GuestbookController`와 `GuestbookServiceImpl`이 입력 규칙을 적용하고 `JdbcGuestbookRepository`가 DB를 읽고 쓴다. 회의 안건과 업무 게시판의 동작을 바꿀 때도 화면, API, 업무별 서비스 순으로 따라간다. 등록 실패나 빈 목록은 `GuestbookServiceTest`, 안건과 게시판의 규칙은 `BoardServicesTest`와 `OfficeBoardsTest`부터 확인한다. [방명록 패키지](https://github.com/seulgae/seulgae-tech-lab/tree/9328d6442ca412f5cd5b390d32569e27bc985fef/backend/src/main/java/kr/seulgae/techlab/lobby/guestbook)

## 게임, 소지품과 경제

| 기능 | UI와 서버의 경계 |
| --- | --- |
| 오락실과 게임기 | `arcade/ArcadePanel.tsx` 및 `arcade/arcadeGames.ts`에서 벽돌 부수기, 블록 쌓기, 지렁이 사과 먹기, 하늘 순찰대의 실행 화면을 찾는다. 게임기 경제 흐름은 `arcade/GamblePanel.tsx` → `gambleApi.ts` → `/api/gamble`과 `gamble/`에 별도로 있다. |
| 소지품·자판기·포장마차·교환 | `inventory/VendingPanel.tsx`, `FoodCartPanel.tsx`, `TradeOfferPanel.tsx`. 서버 상태는 `inventory/`, `rule/`과 연결되고, 실시간 교환은 회의실 연결의 메시지 처리도 살핀다. |
| 스마트폰 | `phone/PhonePanel.tsx`와 `phone/apps/`가 앱을 묶는다. 화면 목록은 `phone/phoneApps.ts`의 물고기 보관함, 은행, 캘린더, 브라우저, 슬개그램, 가구점, 지도, 증권, 사원증이다. 캘린더의 할 일과 슬개그램은 `/api/todos`·`/api/sns`, 은행·주식·적금은 `/api/bank`·`/api/stocks`·`/api/savings`를 확인한다. |
| 협동 유즈맵 | `usemap/UseMapPanel.tsx` → `usemap/usemapClient.ts` → `/ws/usemap` → `usemap/websocket/UseMapSocketHandler.java`. 회의실 WebSocket과 경로와 메시지 계약이 다르다. |
| 배지·엔딩 | `badge/badgeApi.ts`와 `ending/EndingPanel.tsx`. 서버는 `/api/badge`·`/api/ending`과 두 기능 패키지에서 상태를 관리한다. |

게임 화면의 입력이나 애니메이션을 수정할 때는 프런트 게임 모듈과 서버 상태 호출을 함께 확인한다. 예를 들어 자판기의 구매 처리와 소지품 갱신은 `inventory/service/impl/InventoryServiceImpl.java`의 트랜잭션과 연결된다. 게임 규칙까지 바뀌면 `VitalsGateTest`·`GameRulesTest`, 구매와 교환은 `VendingDatabaseTest`·`TradeDeskTest`, 유즈맵은 `UseMapLobbyTest`가 확인 출발점이다. [인벤토리 서비스](https://github.com/seulgae/seulgae-tech-lab/blob/9328d6442ca412f5cd5b390d32569e27bc985fef/backend/src/main/java/kr/seulgae/techlab/inventory/service/impl/InventoryServiceImpl.java) · [유즈맵 클라이언트](https://github.com/seulgae/seulgae-tech-lab/blob/9328d6442ca412f5cd5b390d32569e27bc985fef/frontend/src/features/usemap/usemapClient.ts)

## 인증, 운영 패널과 검증 범위

상단 로그인은 `auth/AuthBar.tsx`와 `auth/authStore.ts`를 따라가면 `/api/auth`에 닿는다. 권한 신청 화면과 관리 작업은 `admin/AdminApplyPanel.tsx`, `admin/SqlConsolePanel.tsx`에서 시작하며 서버의 `auth/controller/LevelController.java`와 `admin/controller/AdminController.java`를 각각 확인한다. 로그인과 권한 전환의 회귀 확인은 `AuthTest`와 `LevelServiceTest`부터 시작한다. 공개 상태 화면과 인증이 필요한 화면은 정상 계정·비회원 동작을 각각 확인한다. [인증과 권한 코드](https://github.com/seulgae/seulgae-tech-lab/tree/9328d6442ca412f5cd5b390d32569e27bc985fef/backend/src/main/java/kr/seulgae/techlab/auth)

이 글은 게임 안에서 어느 패널과 코드로 들어가는지 기준 커밋에서 확인한 지도다. 운영 계정의 소지품, 관리자 기능, 외부 연동 응답과 실시간 경기는 직접 실행해 검증하지 않았다. 로컬 실행과 CI 확인 방법은 [개발 환경과 PR](/blog/seulgae-tech-lab-04-first-pr)에 정리했다.

방명록은 `GuestbookPanel.tsx`에서 `guestbookApi.ts`로 이어진다. 프런트 검증은 `frontend/tests/guestbook.test.mjs`, 서버 서비스 검증은 `GuestbookServiceTest.java`, HTTP 계약은 `backend/tests/research-api.mjs`에서 확인한다.

## 관련 기능 문서

- [방명록·업무 공간·사원증](/blog/seulgae-tech-lab-06-community-and-office)
- [인벤토리와 실시간 거래](/blog/seulgae-tech-lab-07-inventory-and-trade)
- [스마트폰 앱과 금융](/blog/seulgae-tech-lab-08-phone-and-finance)
- [기숙사·기력·엔딩](/blog/seulgae-tech-lab-09-dorm-vitals-and-ending)
- [오락실·유즈맵](/blog/seulgae-tech-lab-10-arcade-and-usemaps)
- [인증·관리자·서버 정보](/blog/seulgae-tech-lab-11-auth-admin-and-observability)
