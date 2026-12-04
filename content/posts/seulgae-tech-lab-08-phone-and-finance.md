---
title: 스마트폰·SNS·송금·적금·주식 · 슬개 기술 연구소
date: 2026-11-30
createdAt: 2026-11-30T18:35:16+09:00
tags: Phone, SNS, Banking, Savings, Stock
summary: 스마트폰 앱이나 게임 내 동전 거래를 수정할 때 필요한 소스 경로와 검증 기준을 확인한다.
category: seulgae-tech-lab
---

[협업 문서 목차](/blog/seulgae-tech-lab-01-overview) · [소지품과 거래](/blog/seulgae-tech-lab-07-inventory-and-trade) · [가구와 휴식](/blog/seulgae-tech-lab-09-dorm-vitals-and-ending)

## 작업 시작점

- **적용 범위** · 스마트폰 앱이나 게임 내 동전 거래를 수정할 때
- **먼저 열 파일** · `frontend/src/features/phone/PhonePanel.tsx`
- **변경 후 확인** · BankServiceTest와 StockServiceTest로 성공과 잔액이 유지되는 거절 조건을 확인한다.

## 한 화면에서 여러 데이터 소유자를 만나기

PhonePanel과 phoneApps는 앱 목록과 화면 전환을 맡는다. 달력·할 일과 SNS는 phoneApi 및 백엔드 `phone` 패키지에서 확인한다. 할 일은 회원별 경로를 읽고 SNS는 목록 가시성과 작성자 소유권을 함께 확인한다. 앱 아이콘이나 위치 안내처럼 화면 내부에 있는 상태와 서버 저장 항목을 구분하면, 탭을 닫았을 때 복원할 데이터가 명확해진다.

## 동전 이동은 서버가 확정한다

은행 화면의 송금은 `/api/bank`의 BankServiceImpl에서 처리되고, 적금과 주식은 `/api/savings`와 `/api/stocks`로 각각 분리돼 있다. 송금·예치·거래 화면의 예상값을 실제 반영 결과로 사용하지 않는다. 읽기 API와 거래 API를 나누고, 서버 응답을 기준으로 인벤토리 잔액과 보유 상태를 다시 읽는다. 잔액을 소비하는 기능이 동시에 실행될 수 있으므로 저장소의 조건부 변경과 트랜잭션 경계를 읽는 것이 UI 검증만큼 중요하다.

첫 변경은 동일 사용자 송금, 잔액 부족, 상품의 반복 처리, 잘못된 수량과 소유하지 않은 대상에 대한 요청을 포함해 검증한다. V11은 폰 기능, V20은 적금·주식·아케이드 내기 구조의 근거다. 이들은 게임 내부 동전과 기록을 사용하는 기능이다.

## 변경 후 회귀 확인

송금 UI를 바꾼다면 정상 송금과 거절 조건을 별도 시나리오로 시험한다. `BankServiceTest.transferMovesCoinsAndBothSidesSeeIt`는 송신·수신 양쪽을, `transferRulesChangeNothingWhenRejected`는 실패 뒤 잔액이 유지되는지를 검사한다. 주식 화면의 평균 단가를 바꾸는 경우에는 `StockServiceTest.buyAndSellKeepAverageCost`를 먼저 읽고 매수 후 일부 매도를 재현한다. 잔액 표시만 바뀌는 작업이라도 서버 응답 이후 다시 조회한 값이 화면과 일치하는지 본다.

## 코드와 검증 근거

코드 기준은 `develop 9328d64`다. 아래 링크에서 구현과 자동 테스트의 검사 범위를 확인할 수 있다. 운영 동작은 배포 환경에서 별도로 확인한다.

- [폰 패널](https://github.com/seulgae/seulgae-tech-lab/blob/9328d6442ca412f5cd5b390d32569e27bc985fef/frontend/src/features/phone/PhonePanel.tsx)
- [폰 API](https://github.com/seulgae/seulgae-tech-lab/blob/9328d6442ca412f5cd5b390d32569e27bc985fef/frontend/src/features/phone/phoneApi.ts)
- [은행 서비스](https://github.com/seulgae/seulgae-tech-lab/blob/9328d6442ca412f5cd5b390d32569e27bc985fef/backend/src/main/java/kr/seulgae/techlab/inventory/service/impl/BankServiceImpl.java)
- [적금 서비스](https://github.com/seulgae/seulgae-tech-lab/blob/9328d6442ca412f5cd5b390d32569e27bc985fef/backend/src/main/java/kr/seulgae/techlab/savings/service/impl/SavingsServiceImpl.java)
- [주식 서비스](https://github.com/seulgae/seulgae-tech-lab/blob/9328d6442ca412f5cd5b390d32569e27bc985fef/backend/src/main/java/kr/seulgae/techlab/stock/service/impl/StockServiceImpl.java)
- [폰 스키마](https://github.com/seulgae/seulgae-tech-lab/blob/9328d6442ca412f5cd5b390d32569e27bc985fef/backend/src/main/resources/db/migration/V11__phone_apps.sql)
- [경제 스키마](https://github.com/seulgae/seulgae-tech-lab/blob/9328d6442ca412f5cd5b390d32569e27bc985fef/backend/src/main/resources/db/migration/V20__savings_stocks_gamble.sql)
- [폰 테스트](https://github.com/seulgae/seulgae-tech-lab/blob/9328d6442ca412f5cd5b390d32569e27bc985fef/frontend/tests/phone.test.mjs)
