---
title: 카카오 로그인·등급·관리·서버 지표 · 슬개 기술 연구소
date: 2026-11-30
createdAt: 2026-11-30T18:35:16+09:00
tags: Kakao, Authorization, Administration, Observability
summary: 카카오 로그인, 역할 승인, PR 목록 또는 서버 랙 지표를 수정할 때 필요한 소스 경로와 검증 기준을 확인한다.
category: seulgae-tech-lab
---

[협업 문서 목차](/blog/seulgae-tech-lab-01-overview) · [로컬 인증 환경과 PR](/blog/seulgae-tech-lab-04-first-pr) · [운영 헬스와 장애 대응](/blog/side-project-infra-05-operations)

## 작업 시작점

- **적용 범위** · 카카오 로그인, 역할 승인, PR 목록 또는 서버 랙 지표를 수정할 때
- **먼저 열 파일** · `frontend/src/features/auth/authStore.ts`, `frontend/src/features/lab/components/ServerRackPanel.tsx`
- **변경 후 확인** · LevelServiceTest, GithubPullsServiceTest, ServerCapacityTest를 변경 범위에 맞춰 확인한다.

## 회원이 되는 경로와 관리자 권한

`authStore.ts`와 `/api/auth`는 카카오 로그인 상태와 회원 정보를 연결한다. AuthServiceImpl은 세션 쿠키를 통해 회원을 해석한다. 등급 신청과 승인은 LevelController·LevelServiceImpl의 별도 흐름이다. 화면에서 관리자실 입구를 표시하는 판단과 서버가 관리자 전용 요청을 허용하는 판단을 각각 확인한다.

SQL 콘솔은 `/api/admin` 아래에 있으며 서버 접근 제어와 DB 권한이 함께 적용된다. 실행 제약과 결과 표시를 변경할 때는 SqlConsoleServiceImpl과 테스트를 사용한다. 비회원·일반 회원·관리자에 대한 UI와 API 응답을 함께 확인하고, 운영 데이터를 수정 대상으로 사용하지 않는다.

## 개발실 PR 목록과 서버 랙

개발실 PR 목록은 PullsPanel과 GithubPullsServiceImpl을 통해 읽는다. GitHub 호출 실패는 화면의 읽기 실패로 다룰 수 있도록 캐시 동작과 응답을 살핀다. 서버 랙은 `/api/lab/capacity`에서 JVM과 선택적인 호스트 수집 정보를 받는다. SSH 수집이 구성되지 않았을 때도 화면은 제한된 정보를 표시할 수 있다. 공개 화면의 수치로 서버 비밀 설정을 추론하거나 글에 옮기지 않는다.

운영 인수 시 로그인 콜백과 등급 변경 후 재조회, GitHub 응답 실패 시 목록 동작, 용량 수집 활성화 여부를 따로 확인한다. 자동 검사 범위와 실제 운영 권한은 구분한다.

## 변경 후 회귀 확인

등급 UI를 바꾼다면 일반 회원의 신청, 승인 뒤 새로 조회한 권한, 반려 뒤 기존 권한을 각각 확인한다. `LevelServiceTest`의 승인·반려 검사는 버튼 표시와 서버 권한의 기준을 읽는 출발점이다. PR 목록의 실패 안내를 바꿀 때는 `GithubPullsServiceTest.keepsTheLastListWhenGithubFails`에서 성공했던 목록을 유지하는 경우를 확인한다. 서버 랙은 `ServerCapacityTest.reportsWarningsHistoryAndMissingSshConfiguration`의 제한된 수집 응답을 참고해 정보 누락과 화면 오류를 구분한다.

## 코드와 검증 근거

코드 기준은 `develop 9328d64`다. 아래 링크에서 구현과 자동 테스트의 검사 범위를 확인할 수 있다. 운영 동작은 배포 환경에서 별도로 확인한다.

- [인증 상태](https://github.com/seulgae/seulgae-tech-lab/blob/9328d6442ca412f5cd5b390d32569e27bc985fef/frontend/src/features/auth/authStore.ts)
- [인증 서비스](https://github.com/seulgae/seulgae-tech-lab/blob/9328d6442ca412f5cd5b390d32569e27bc985fef/backend/src/main/java/kr/seulgae/techlab/auth/service/impl/AuthServiceImpl.java)
- [등급 서비스](https://github.com/seulgae/seulgae-tech-lab/blob/9328d6442ca412f5cd5b390d32569e27bc985fef/backend/src/main/java/kr/seulgae/techlab/auth/service/impl/LevelServiceImpl.java)
- [관리자 콘솔](https://github.com/seulgae/seulgae-tech-lab/blob/9328d6442ca412f5cd5b390d32569e27bc985fef/backend/src/main/java/kr/seulgae/techlab/admin/service/impl/SqlConsoleServiceImpl.java)
- [PR 조회 서비스](https://github.com/seulgae/seulgae-tech-lab/blob/9328d6442ca412f5cd5b390d32569e27bc985fef/backend/src/main/java/kr/seulgae/techlab/lab/pulls/service/impl/GithubPullsServiceImpl.java)
- [서버 랙 수집](https://github.com/seulgae/seulgae-tech-lab/blob/9328d6442ca412f5cd5b390d32569e27bc985fef/backend/src/main/java/kr/seulgae/techlab/lab/capacity/service/impl/ServerCapacityServiceImpl.java)
- [관리자 테스트](https://github.com/seulgae/seulgae-tech-lab/blob/9328d6442ca412f5cd5b390d32569e27bc985fef/frontend/tests/admin.test.mjs)
- [서버 랙 운영 문서](https://github.com/seulgae/seulgae-tech-lab/blob/9328d6442ca412f5cd5b390d32569e27bc985fef/docs/server-capacity.md)
