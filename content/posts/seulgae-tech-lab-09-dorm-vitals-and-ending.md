---
title: 기숙사·가구 배치·기력·환생 · 슬개 기술 연구소
date: 2026-11-30
createdAt: 2026-11-30T18:35:16+09:00
tags: Dorm, Furniture, Vitals, Rebirth
summary: 구매·배치·휴식 가능 조건과 환생을 변경할 때 필요한 소스 경로와 검증 기준을 확인한다.
category: seulgae-tech-lab
---

[협업 문서 목차](/blog/seulgae-tech-lab-01-overview) · [아이템과 소비](/blog/seulgae-tech-lab-07-inventory-and-trade) · [스마트폰 가구점과 동전](/blog/seulgae-tech-lab-08-phone-and-finance)

## 작업 시작점

- **적용 범위** · 구매·배치·휴식 가능 조건과 환생을 변경할 때
- **먼저 열 파일** · `frontend/src/features/dorm/dormApi.ts`
- **변경 후 확인** · DormServiceTest, VitalsGateTest, EndingDatabaseTest에서 배치·행동·환생 조건을 나눠 확인한다.

## 가구는 배치가 끝나기 전에도 소유 데이터다

폰의 가구점에서 dormApi로 `/api/dorm`을 호출한다. DormServiceImpl은 구매, 놓기, 보관을 분리한다. 배치에서는 바닥 범위, 출입구, 다른 가구와의 겹침을 확인한다. 침대 휴식은 배치된 침대 여부를 확인하므로 구매 직후와 배치 이후의 UI 상태를 구분한다. 서버가 거부한 좌표는 화면의 임시 상태로만 남겨야 한다.

## 활동 비용과 재시작 경계

`/api/rules`와 GameRules는 행동 비용과 회복 규칙의 조회 출발점이다. VitalsGate를 쓰는 기능은 활동 전에 조건을 검사한다. 화면의 HP·기력 막대는 인벤토리 상태에서 다시 읽고, 행동 가능 여부는 서버 응답을 따른다. V23·V24는 규칙 테이블과 활동·휴식의 이력을 보여 준다.

EndingPanel의 별도 `/api/ending` 흐름은 현재 스탯 조정이나 가구 배치와 달리 환생 조건과 저장 상태 전환을 다룬다. 변경할 때는 엔딩 버튼의 표시 조건과 EndingService의 처리 조건, V25 환생 기록을 따로 확인한다. 반복 요청과 보유 상태를 한 트랜잭션에서 어떻게 처리하는지는 EndingDatabaseTest가 출발점이다.

개발 확인은 기존 가구 보유자, 출입구를 가리는 배치, 침대 미배치와 배치 후 휴식, 행동 불가 스탯, 환생 전후 재조회 순으로 한다.

## 변경 후 회귀 확인

배치 미리보기를 바꾸는 첫 PR은 정상 배치, 출입구를 가리는 배치, 다른 가구와 겹치는 배치를 한 가구로 비교한다. `DormServiceTest.placeRespectsWallsDoorAndOtherFurniture`가 이 경계의 출발점이다. 다른 회원의 가구 조작은 `storeReturnsFurnitureAndOthersCannotTouchIt`에서 확인한다. 환생 화면은 일반 배치 검증과 분리해 `EndingDatabaseTest.requiresDirectorAndThresholdWithoutSpendingCoins`의 자격·기준·동전 계약을 먼저 살핀다.

## 코드와 검증 근거

코드 기준은 `develop 9328d64`다. 아래 링크에서 구현과 자동 테스트의 검사 범위를 확인할 수 있다. 운영 동작은 배포 환경에서 별도로 확인한다.

- [기숙사 API 모듈](https://github.com/seulgae/seulgae-tech-lab/blob/9328d6442ca412f5cd5b390d32569e27bc985fef/frontend/src/features/dorm/dormApi.ts)
- [배치 서비스](https://github.com/seulgae/seulgae-tech-lab/blob/9328d6442ca412f5cd5b390d32569e27bc985fef/backend/src/main/java/kr/seulgae/techlab/dorm/service/impl/DormServiceImpl.java)
- [행동 제약](https://github.com/seulgae/seulgae-tech-lab/blob/9328d6442ca412f5cd5b390d32569e27bc985fef/backend/src/main/java/kr/seulgae/techlab/rule/service/VitalsGate.java)
- [기력 규칙 마이그레이션](https://github.com/seulgae/seulgae-tech-lab/blob/9328d6442ca412f5cd5b390d32569e27bc985fef/backend/src/main/resources/db/migration/V24__vitals_actions_and_rest.sql)
- [엔딩 화면](https://github.com/seulgae/seulgae-tech-lab/blob/9328d6442ca412f5cd5b390d32569e27bc985fef/frontend/src/features/ending/EndingPanel.tsx)
- [엔딩 서비스](https://github.com/seulgae/seulgae-tech-lab/blob/9328d6442ca412f5cd5b390d32569e27bc985fef/backend/src/main/java/kr/seulgae/techlab/ending/service/EndingService.java)
- [환생 DB 테스트](https://github.com/seulgae/seulgae-tech-lab/blob/9328d6442ca412f5cd5b390d32569e27bc985fef/backend/src/test/java/kr/seulgae/techlab/ending/service/EndingDatabaseTest.java)
