---
title: 뽀모도로 타이머·휴식·완료 알림 · 슬개 오디세이
date: 2026-11-30
createdAt: 2026-11-30T18:35:16+09:00
tags: React, Timer, PWA, Notifications
summary: 타이머, 집중 화면, 화면 잠금 또는 완료 알림을 바꿀 때 필요한 소스 경로와 검증 기준을 확인한다.
category: seulgae-odyssey
---

[협업 문서 목차](/blog/seulgae-odyssey-01-overview) · [서버 푸시](/blog/seulgae-odyssey-03-notification-flow)

## 작업 시작점

- **적용 범위** · 타이머, 집중 화면, 화면 잠금 또는 완료 알림을 바꿀 때
- **먼저 열 파일** · `frontend/src/pages/PomodoroPage.jsx`
- **변경 후 확인** · 집중·휴식·일시정지와 권한 거부를 데스크톱과 모바일에서 수동 확인한다.

## 타이머의 시간 기준

`/pomodoro`는 PomodoroPage에서 집중·휴식·반복 회차를 관리한다. 시작과 재개에서 현재 시각을 기준으로 계산하므로 렌더링 또는 타이머 콜백이 늦어졌을 때 화면의 남은 초만 줄여 가는 방식과 동작이 다르다. 상태 변경을 수정할 때는 일시정지했다가 재개하는 경우, 집중 끝에서 휴식으로 넘어가는 경우, 마지막 회차 종료를 따로 확인한다. 가로 집중 화면과 일반 화면의 버튼도 같은 타이머 상태를 사용한다.

## 완료 알림이 표시되는 조건

시작 동작에서 브라우저 권한을 요청할 수 있고, 완료 알림은 권한이 허용된 환경에서 표시한다. 코드에는 Service Worker 활성화를 기다렸다가 `showNotification`을 호출하고 브라우저 Notification 경로를 사용하는 흐름이 있다. 타이머 완료는 페이지가 계산하며 현재 타이머는 Kafka 이벤트나 서버 DB 저장을 호출하지 않는다. [서버 푸시 구현](/blog/seulgae-odyssey-03-notification-flow)은 앱 내 알림과 FCM을 처리하는 별도 흐름이다.

권한 거부, 백그라운드 탭, 휴대폰 화면 잠금 또는 페이지 종료에서 동일한 동작을 가정하지 않는다. 첫 변경의 수동 검증은 데스크톱과 모바일에서 집중 종료·휴식 종료·권한 거부를 확인하고, 페이지가 중단된 경우도 따로 기록한다. 무음과 알림 지연 수정은 운영 반영 PR #31에서 확인할 수 있다. [PR #31](https://github.com/seulgae/seulgae-odyssey/pull/31)

## 변경 후 회귀 확인

짧은 집중 시간과 휴식 없음으로 반복을 먼저 확인한다. 이어 휴식을 켜고 현재 코드의 `deadline = now + (focusDuration + restDuration) * rounds`를 기준으로 마지막 회차의 휴식까지 포함되는지 본다. 집중과 휴식 각각에서 멈췄다가 다시 시작하면 재개 순간을 기준으로 보존된 시간이 적용돼야 한다. 같은 완료 화면에서 알림이 중복되는지, 전체화면이나 회전을 거부한 브라우저에서 집중 레이아웃을 계속 쓸 수 있는지도 수동 확인에 넣는다. 이 경로에는 단말별 알림과 진동을 검증한 자동 테스트 결괏값을 제시하지 않는다.

## 코드와 검증 근거

코드 기준은 `develop 5da00af`다. 아래 링크에서 구현과 자동 테스트의 검사 범위를 확인할 수 있다. 운영 동작은 배포 환경에서 별도로 확인한다.

- [타이머 진입점](https://github.com/seulgae/seulgae-odyssey/blob/5da00af095347b783c990707843bfa33315c0281/frontend/src/app/App.jsx)
- [타이머 페이지](https://github.com/seulgae/seulgae-odyssey/blob/5da00af095347b783c990707843bfa33315c0281/frontend/src/pages/PomodoroPage.jsx)
- [타이머 스타일](https://github.com/seulgae/seulgae-odyssey/blob/5da00af095347b783c990707843bfa33315c0281/frontend/src/pages/pomodoro.css)
- [서비스 워커](https://github.com/seulgae/seulgae-odyssey/blob/5da00af095347b783c990707843bfa33315c0281/frontend/public/sw.js)
