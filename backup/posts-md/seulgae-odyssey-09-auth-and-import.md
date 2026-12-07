---
title: 로그인·세션·AI 데이터 가져오기 · 슬개 오디세이
date: 2026-11-30
createdAt: 2026-11-30T18:35:16+09:00
tags: Spring Security, Kakao, JDBC Session, Import
summary: 아이디·카카오 로그인, 요청 권한, 할 일·학습·지원 JSON 가져오기를 변경할 때 필요한 소스 경로와 검증 기준을 확인한다.
category: seulgae-odyssey
---

[협업 문서 목차](/blog/seulgae-odyssey-01-overview) · [공고 전용 가져오기](/blog/seulgae-odyssey-11-job-postings) · [개발 과제와 일정](/blog/seulgae-odyssey-07-planner-and-rewards)

## 작업 시작점

- **적용 범위** · 아이디·카카오 로그인, 요청 권한, 할 일·학습·지원 JSON 가져오기를 변경할 때
- **먼저 열 파일** · `frontend/src/auth/AuthProvider.jsx`, `frontend/src/features/import/ChatGptImportPanel.jsx`
- **변경 후 확인** · KakaoAuthControllerTest와 ImportFlowDbTest로 세션, 미리보기, 저장 경계를 확인한다.

## 브라우저와 백엔드가 회원을 기억하는 법

AuthProvider는 현재 회원 상태를 읽어 화면에 전달한다. 공통 API 클라이언트는 동일 출처 쿠키와 쓰기에 필요한 CSRF 값을 사용하며, 요청 옵션에 따라 401을 화면에 전달한다. 백엔드는 아이디 로그인과 카카오 콜백을 같은 SecurityContext 저장 경로로 보낸다. 카카오 콜백은 요청을 시작할 때 저장한 state와 돌아온 값을 대조한다. 세션은 JDBC에 저장하므로 애플리케이션 프로세스 생명주기와 분리된다. 로그인 실패를 확인할 때는 브라우저의 요청 경로, 콜백 설정, 세션 저장과 이후 `/me` 응답을 순서대로 본다.

## 가져오기는 미리보기와 저장을 분리한다

ChatGptImportPanel은 프롬프트를 제공하고 사용자가 붙여 넣은 텍스트를 미리본다. `/api/v1/imports`의 ImportServiceImpl은 대상별로 회원의 현재 할 일·학습·지원 기록을 읽고 생성·수정·변경 없음과 오류를 판별한다. 저장 요청에서는 계획을 다시 만들며, 입력에 오류가 있거나 저장할 변경이 없으면 반영하지 않는다. 반영한 요청은 이력에 남긴다. 채용 공고와 문제집 가져오기는 각 도메인 컨트롤러의 미리보기·등록 계약을 따르므로 공통 가져오기와 함께 바꿀 때 경로를 확인한다.

다른 회원의 동일한 제목, 미리보기 뒤 데이터 변경, 세션 만료, 파싱 오류가 섞인 입력을 첫 회귀 검사로 삼는다. 예시나 스크린샷에는 실제 지원 기록을 넣지 않는다.

## 변경 후 회귀 확인

로그인과 가져오기를 한 화면에서 바꾸면 실패 지점이 헷갈리기 쉽다. 로그인하지 않은 상태에서 해당 화면을 연 뒤 정상 로그인으로 미리보기를 다시 요청하고, 응답과 입력창 상태를 분리해서 확인한다. `KakaoAuthControllerTest.callbackWithWrongOrMissingStateFails`는 콜백 state 오류를 다룬다. `ImportFlowDbTest.previewSavesNothingAndApplyWritesTargetTableWithHistory`와 `anyInvalidItemBlocksTheWholeImport`는 미리보기 무변경과 전체 거절을 각각 검증한다. 개발 과제 입력에 같은 제목의 일반 할 일이 있을 때 기존 항목이 덮어써지지 않는 검사도 있다.

## 코드와 검증 근거

코드 기준은 `develop 5da00af`다. 아래 링크에서 구현과 자동 테스트의 검사 범위를 확인할 수 있다. 운영 동작은 배포 환경에서 별도로 확인한다.

- [인증 상태](https://github.com/seulgae/seulgae-odyssey/blob/5da00af095347b783c990707843bfa33315c0281/frontend/src/auth/AuthProvider.jsx)
- [공통 API](https://github.com/seulgae/seulgae-odyssey/blob/5da00af095347b783c990707843bfa33315c0281/frontend/src/api/client.js)
- [인증 컨트롤러](https://github.com/seulgae/seulgae-odyssey/blob/5da00af095347b783c990707843bfa33315c0281/backend/src/main/java/com/seulgae/odyssey/member/controller/AuthController.java)
- [가져오기 패널](https://github.com/seulgae/seulgae-odyssey/blob/5da00af095347b783c990707843bfa33315c0281/frontend/src/features/import/ChatGptImportPanel.jsx)
- [가져오기 서비스](https://github.com/seulgae/seulgae-odyssey/blob/5da00af095347b783c990707843bfa33315c0281/backend/src/main/java/com/seulgae/odyssey/ingest/service/impl/ImportServiceImpl.java)
- [세션 통합 테스트](https://github.com/seulgae/seulgae-odyssey/blob/5da00af095347b783c990707843bfa33315c0281/backend/src/test/java/com/seulgae/odyssey/KakaoSessionDbTest.java)
- [가져오기 통합 테스트](https://github.com/seulgae/seulgae-odyssey/blob/5da00af095347b783c990707843bfa33315c0281/backend/src/test/java/com/seulgae/odyssey/ImportFlowDbTest.java)
