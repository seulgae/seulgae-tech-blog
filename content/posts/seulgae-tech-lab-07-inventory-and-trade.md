---
title: 인벤토리·낚시·자판기·실시간 교환 · 슬개 기술 연구소
date: 2026-11-30
createdAt: 2026-11-30T18:35:16+09:00
tags: Inventory, Fishing, Transactions, WebSocket
summary: 아이템 생성, 구매, 바닥 줍기와 회원 간 교환을 바꿀 때 필요한 소스 경로와 검증 기준을 확인한다.
category: seulgae-tech-lab
---

[협업 문서 목차](/blog/seulgae-tech-lab-01-overview) · [동전과 송금](/blog/seulgae-tech-lab-08-phone-and-finance) · [회의실 WebSocket](/blog/seulgae-tech-lab-03-multiplayer)

## 작업 시작점

- **적용 범위** · 아이템 생성, 구매, 바닥 줍기와 회원 간 교환을 바꿀 때
- **먼저 열 파일** · `frontend/src/features/inventory/inventoryStore.ts`
- **변경 후 확인** · VendingDatabaseTest와 TradeDeskTest를 읽고 두 회원의 구매·교환 이후 소유권을 확인한다.

## 아이템과 상태 변화의 책임

낚시 입력과 연출은 Phaser의 fishingLogic을 먼저 본다. 물고기 저장은 `/api/inventory`에서 서버가 어종과 길이 및 가방 용량을 확인한 뒤 처리한다. 생선 판매는 포장마차 운영 시간과 소유·가격 검증을 거치고, 삭제에 실패하면 동전을 지급하지 않는다. 자판기 구매는 서비스가 회복 필요성과 동전·스탯 처리를 맡는다. 프런트에 보이는 가격·스탯 표시를 바꿔도 권한과 소비 조건은 서버 기준으로 유지한다.

## 바닥에 놓인 아이템과 두 회원의 거래

인벤토리의 drop/pick은 방 ID와 아이템 소유권을 저장소에 반영한다. 주울 때는 위치가 포함된 흐름에서 거리도 검증한다. 회의실 거래는 TradeOfferPanel과 실시간 메시지에서 시작하고 서버 TradeDesk가 제안 상태를 관리한다. 실제 아이템 교환은 InventoryServiceImpl의 트랜잭션에서 저장소 교환 결과가 두 건인지 확인한다. 상대가 이미 다른 요청에서 아이템을 옮겼다면 교환 조건을 다시 평가해야 한다.

소유자가 다른 물고기, 잔액 부족, 두 탭의 동시 획득과 거래 중 아이템 이동을 회귀 시나리오로 삼는다. 낚시의 클라이언트 연출이 정상이라고 해서 모든 서버 입력이 검증된 것은 아니다. 자판기 DB·TradeDesk 테스트에서 어떤 경계가 실제로 검사되는지 확인한다.

## 변경 후 회귀 확인

구매 버튼을 바꾼다면 `VendingDatabaseTest.recordsDrinkNamesAndSerializesConcurrentPurchases`가 검증하는 구매 이름 기록과 동시 처리 계약을 먼저 읽는다. 거래 화면에서는 회원 두 명으로 제안과 응답을 확인하고, 동일 응답을 다시 보낸 경우 상태가 되돌아가지 않는지 확인한다. `TradeDeskTest.onlyTheReceiverCanAnswerOnce`와 `offersExpireAfterSixtySeconds`는 응답 주체와 만료를 구분한다. UI가 성공을 표시한 뒤에는 두 회원의 가방을 다시 읽어 실제 소유권이 바뀌었는지 확인한다.

## 코드와 검증 근거

코드 기준은 `develop 9328d64`다. 아래 링크에서 구현과 자동 테스트의 검사 범위를 확인할 수 있다. 운영 동작은 배포 환경에서 별도로 확인한다.

- [낚시 로직](https://github.com/seulgae/seulgae-tech-lab/blob/9328d6442ca412f5cd5b390d32569e27bc985fef/frontend/src/game/rooms/fishingLogic.ts)
- [인벤토리 스토어](https://github.com/seulgae/seulgae-tech-lab/blob/9328d6442ca412f5cd5b390d32569e27bc985fef/frontend/src/features/inventory/inventoryStore.ts)
- [거래 UI](https://github.com/seulgae/seulgae-tech-lab/blob/9328d6442ca412f5cd5b390d32569e27bc985fef/frontend/src/features/inventory/TradeOfferPanel.tsx)
- [인벤토리 서비스](https://github.com/seulgae/seulgae-tech-lab/blob/9328d6442ca412f5cd5b390d32569e27bc985fef/backend/src/main/java/kr/seulgae/techlab/inventory/service/impl/InventoryServiceImpl.java)
- [거래 도메인](https://github.com/seulgae/seulgae-tech-lab/blob/9328d6442ca412f5cd5b390d32569e27bc985fef/backend/src/main/java/kr/seulgae/techlab/multiplayer/lobby/domain/TradeDesk.java)
- [자판기 DB 테스트](https://github.com/seulgae/seulgae-tech-lab/blob/9328d6442ca412f5cd5b390d32569e27bc985fef/backend/src/test/java/kr/seulgae/techlab/inventory/repository/impl/VendingDatabaseTest.java)
- [거래 테스트](https://github.com/seulgae/seulgae-tech-lab/blob/9328d6442ca412f5cd5b390d32569e27bc985fef/frontend/tests/trade.test.mjs)
