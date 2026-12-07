---
title: 오락실·미니게임·유즈맵 · 슬개 기술 연구소
date: 2026-11-30
createdAt: 2026-11-30T18:35:16+09:00
tags: Arcade, Phaser, iframe, WebSocket
summary: 게임 입력, 정산, 유즈맵 준비와 실행 또는 로비 연출을 바꿀 때 필요한 소스 경로와 검증 기준을 확인한다.
category: seulgae-tech-lab
---

[협업 문서 목차](/blog/seulgae-tech-lab-01-overview) · [회의실 연결과 이동](/blog/seulgae-tech-lab-03-multiplayer) · [게임 행동과 기력](/blog/seulgae-tech-lab-09-dorm-vitals-and-ending)

## 작업 시작점

- **적용 범위** · 게임 입력, 정산, 유즈맵 준비와 실행 또는 로비 연출을 바꿀 때
- **먼저 열 파일** · `frontend/src/features/arcade/ArcadePanel.tsx`, `frontend/src/features/usemap/UseMapPanel.tsx`
- **변경 후 확인** · UseMapLobbyTest로 준비와 중계를 확인하고 두 브라우저의 입장과 퇴장을 검증한다.

## 오락실은 조작과 이용 기록을 나눈다

ArcadePanel과 `arcadeGames.ts`는 게임을 선택하고 화면에 연결한다. 플레이 이용 제한과 기력 소모는 InventoryServiceImpl 경로에서, 게임 내 동전을 건 내기와 정산은 `/api/gamble`의 GambleServiceImpl에서 읽는다. 조작과 점수 표시만 바꿔도 닫기·재진입 상태를 확인하고, 동전을 건 거래를 바꾸면 반복 요청과 잔액 부족까지 검사한다.

## 유즈맵은 별도 방과 샌드박스에서 동작한다

등록 목록은 `shared/usemaps.json`이다. UseMapPanel과 서버 UseMapLobby는 준비·시작·참가 상태를 다루며, `/ws/usemap`은 회의실 이동 연결과 분리돼 있다. 게임은 sandbox iframe에서 실행하고 SDK의 postMessage를 사용한다. 방장 브라우저가 게임 판정을 맡는 설계이므로 회의실의 서버 권위 이동과 같은 보장을 기대할 수 없다. 신규 맵을 붙일 때 카탈로그·실행 파일, 방장 종료, 잘못된 메시지와 참여 상태를 확인한다.

NPC 대화, 펫과 방의 연출은 씬과 `game/npc`·`game/pet`에서 읽는다. 이 표시 상태를 보상 데이터나 운영 서버 상태로 해석하지 않는다. 게임 종류·화면 제어와 유즈맵 방 전환은 서로 다른 테스트를 본다.

## 변경 후 회귀 확인

유즈맵의 준비 표시를 수정한다면 두 브라우저로 방을 만들고 둘 중 한 명만 준비된 상태와 모두 준비한 상태를 나눠 확인한다. `UseMapLobbyTest.startNeedsEveryoneReadyAndRelaysOnlyWhilePlaying`는 모든 참가자가 준비해야 시작하고 실제 플레이 중에만 게임 메시지를 중계하는 계약을 검사한다. 경기 중 퇴장한 뒤 다시 참여할 때는 이전 게임 화면과 방 목록이 섞이지 않는지 확인한다. 오락실 UI만 바꿨다면 게임 재진입과 입력 포커스 회귀를 먼저 확인한다.

## 코드와 검증 근거

코드 기준은 `develop 9328d64`다. 아래 링크에서 구현과 자동 테스트의 검사 범위를 확인할 수 있다. 운영 동작은 배포 환경에서 별도로 확인한다.

- [오락실 UI](https://github.com/seulgae/seulgae-tech-lab/blob/9328d6442ca412f5cd5b390d32569e27bc985fef/frontend/src/features/arcade/ArcadePanel.tsx)
- [내기 서비스](https://github.com/seulgae/seulgae-tech-lab/blob/9328d6442ca412f5cd5b390d32569e27bc985fef/backend/src/main/java/kr/seulgae/techlab/gamble/service/impl/GambleServiceImpl.java)
- [유즈맵 목록](https://github.com/seulgae/seulgae-tech-lab/blob/9328d6442ca412f5cd5b390d32569e27bc985fef/shared/usemaps.json)
- [iframe 및 메시지](https://github.com/seulgae/seulgae-tech-lab/blob/9328d6442ca412f5cd5b390d32569e27bc985fef/frontend/src/features/usemap/UseMapPanel.tsx)
- [유즈맵 서버](https://github.com/seulgae/seulgae-tech-lab/blob/9328d6442ca412f5cd5b390d32569e27bc985fef/backend/src/main/java/kr/seulgae/techlab/usemap/domain/UseMapLobby.java)
- [NPC 코드](https://github.com/seulgae/seulgae-tech-lab/blob/9328d6442ca412f5cd5b390d32569e27bc985fef/frontend/src/game/npc)
- [펫 코드](https://github.com/seulgae/seulgae-tech-lab/blob/9328d6442ca412f5cd5b390d32569e27bc985fef/frontend/src/game/pet)
- [오락실 테스트](https://github.com/seulgae/seulgae-tech-lab/blob/9328d6442ca412f5cd5b390d32569e27bc985fef/frontend/tests/work-and-arcade.test.mjs)
