---
title: 회의실 WebSocket·공유 맵·이동 보정 · 슬개 기술 연구소
date: 2026-11-30
createdAt: 2026-11-30T18:35:16+09:00
category: seulgae-tech-lab
tags: Phaser, WebSocket, Client Prediction, Reconciliation, Interpolation
summary: 맵 충돌, WebSocket, 사용자 이동·보간을 수정할 때 필요한 소스 경로와 검증 기준을 확인한다.
---

[협업 문서 목차](/blog/seulgae-tech-lab-01-overview) · [유즈맵 WebSocket](/blog/seulgae-tech-lab-10-arcade-and-usemaps) · [운영 HTTPS와 WebSocket 확인](/blog/side-project-infra-05-operations)

## 작업 시작점

- **적용 범위** · 맵 충돌, WebSocket, 사용자 이동·보간을 수정할 때
- **먼저 열 파일** · `frontend/src/game/multiplayer/LobbyMultiplayer.ts`
- **변경 후 확인** · LobbySocketTest와 acknowledged-movement.test.mjs로 검증하고 브라우저 두 개로 입장·이동·퇴장을 확인한다.

## 같은 방을 두 런타임에서 맞추기

`shared/lobby-world.json`에는 방의 배치, 문과 상호작용 위치 등 클라이언트와 서버가 공유하는 데이터가 있다. 프런트의 `rooms.ts`와 `lobbyLayout.ts`는 이를 읽어 Phaser 씬에서 쓰고, Maven은 같은 파일을 백엔드 리소스 `/shared/lobby-world.json`으로 넣는다. 서버의 `LobbyWorld`는 충돌, 이동과 상호작용 위치를 계산한다. 가구나 문을 바꿀 때는 양쪽이 같은 맵을 읽는지와 각 런타임의 충돌 결과를 함께 확인한다. [공유 맵](https://github.com/seulgae/seulgae-tech-lab/blob/9328d6442ca412f5cd5b390d32569e27bc985fef/shared/lobby-world.json) · [pom.xml](https://github.com/seulgae/seulgae-tech-lab/blob/9328d6442ca412f5cd5b390d32569e27bc985fef/backend/pom.xml) · [LobbyWorld.java](https://github.com/seulgae/seulgae-tech-lab/blob/9328d6442ca412f5cd5b390d32569e27bc985fef/backend/src/main/java/kr/seulgae/techlab/multiplayer/lobby/domain/LobbyWorld.java)

## 회의실에 들어갈 때만 연결하기

`MultiplayerClient.changeRoom`은 문과 목적지를 확인하고 입력을 정지한다. 회의실에 들어갈 때 `/ws/lobby`에 접속해 서버 입장을 기다린다. 입장이 지연되면 타이머가 실패를 표시하고, 회의실을 나가면 연결을 끝내며 다른 방은 로컬 전환한다. 회의실 채팅은 `GameCanvas`에서 그 연결의 상태를 사용한다. 서버의 `LobbyWebSocketConfig`가 Origin을 제한하고 `LobbySocketHandler`가 welcome, 입력과 snapshot을 처리한다. 배포에서 HTTPS는 WSS와 Nginx Upgrade 전달이 맞아야 한다. [MultiplayerClient.ts](https://github.com/seulgae/seulgae-tech-lab/blob/9328d6442ca412f5cd5b390d32569e27bc985fef/frontend/src/features/multiplayer/MultiplayerClient.ts) · [LobbyWebSocketConfig.java](https://github.com/seulgae/seulgae-tech-lab/blob/9328d6442ca412f5cd5b390d32569e27bc985fef/backend/src/main/java/kr/seulgae/techlab/multiplayer/lobby/config/LobbyWebSocketConfig.java) · [LobbySocketHandler.java](https://github.com/seulgae/seulgae-tech-lab/blob/9328d6442ca412f5cd5b390d32569e27bc985fef/backend/src/main/java/kr/seulgae/techlab/multiplayer/lobby/websocket/LobbySocketHandler.java)

## 내 캐릭터와 다른 캐릭터를 다르게 그리는 이유

```text
입력 → Phaser에서 즉시 예측 → 순번이 붙은 이동 명령 전송
    → 서버가 방향·순번·시간 예산·충돌 검증
    → snapshot(서버 위치, 처리 완료 ack, 서버 시간)
       ├ 내 캐릭터 · ack 이후 미확인 입력으로 재생하고 보정
       └ 상대 캐릭터 · 서버 시간 표본 사이를 보간
```

v4에서 이동 명령은 좌표 대신 입력 방향, 스텝 순번과 시간을 전달한다. 서버 `LobbyRoom`은 수신과 실제 처리 완료를 구별한다. 이동 시간 예산과 제한된 대기열을 사용해 전송 지연으로 모인 입력을 처리하며, 충돌은 서버 맵으로 계산한다. 따라서 ack는 서버가 도착을 확인한 번호가 아니라 실제 이동 계산을 끝낸 번호다. 잘못된 입력, 오래된 방 상태나 순번을 다루는 경계는 handler와 room 양쪽에서 확인한다. [LobbyRoom.java](https://github.com/seulgae/seulgae-tech-lab/blob/9328d6442ca412f5cd5b390d32569e27bc985fef/backend/src/main/java/kr/seulgae/techlab/multiplayer/lobby/domain/LobbyRoom.java) · [프로토콜 모델](https://github.com/seulgae/seulgae-tech-lab/blob/9328d6442ca412f5cd5b390d32569e27bc985fef/frontend/src/features/multiplayer/model/protocol.ts)

클라이언트의 `AcknowledgedMovement`는 서버 위치에서 ack 이후 입력만 재생한다. `LobbyMultiplayer`는 네트워크 수신 중 Phaser Body를 직접 바꾸는 대신 업데이트 과정에서 보정한다. 원격 플레이어는 `RemoteInterpolation`에서 이전 표본과 다음 표본 사이를 재생해 지터를 흡수한다. 버퍼 비용만큼 원격 표시가 늦어지고, 새 표본이 없으면 무한히 앞을 예측하지 않는다. 큐 한계나 역압에 걸리면 연결을 다시 만들어 밀린 입력을 끊는다. [AcknowledgedMovement.ts](https://github.com/seulgae/seulgae-tech-lab/blob/9328d6442ca412f5cd5b390d32569e27bc985fef/frontend/src/game/multiplayer/AcknowledgedMovement.ts) · [LobbyMultiplayer.ts](https://github.com/seulgae/seulgae-tech-lab/blob/9328d6442ca412f5cd5b390d32569e27bc985fef/frontend/src/game/multiplayer/LobbyMultiplayer.ts) · [RemoteInterpolation.ts](https://github.com/seulgae/seulgae-tech-lab/blob/9328d6442ca412f5cd5b390d32569e27bc985fef/frontend/src/game/multiplayer/RemoteInterpolation.ts)

## 검증과 한계

`LobbySocketTest`는 서버의 실제 WebSocket 핸들러를 띄워 입장, Origin, 채팅과 입력 계약을 검증한다. `LobbyRoomTest`는 서버 도메인 동작을, 프런트의 `acknowledged-movement.test.mjs`·`latency-tolerance.test.mjs`·`remote-interpolation.test.mjs`는 입력 재생과 지연 시나리오를 검사한다. 시뮬레이션 결과는 모든 실제 단말·경로의 지연이나 프레임 품질을 보장하지 않는다. 운영 확인에는 두 브라우저의 입장·이동·퇴장·재접속과 모바일 입력을 포함한다. 기준은 `develop 9328d64`이며 이번 글에서 운영 WebSocket 왕복을 직접 재현하지 않았다. [서버 테스트](https://github.com/seulgae/seulgae-tech-lab/blob/9328d6442ca412f5cd5b390d32569e27bc985fef/backend/src/test/java/kr/seulgae/techlab/multiplayer/lobby) · [프런트 테스트](https://github.com/seulgae/seulgae-tech-lab/blob/9328d6442ca412f5cd5b390d32569e27bc985fef/frontend/tests) · [멀티플레이 문서](https://github.com/seulgae/seulgae-tech-lab/blob/9328d6442ca412f5cd5b390d32569e27bc985fef/docs/multiplayer.md)
