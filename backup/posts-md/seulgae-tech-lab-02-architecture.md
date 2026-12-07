---
title: Phaser·React·API 구조와 회의 안건 · 슬개 기술 연구소
date: 2026-11-30
createdAt: 2026-11-30T18:35:16+09:00
category: seulgae-tech-lab
tags: React, TypeScript, Phaser, Spring Boot, JdbcClient
summary: 새 오브젝트, 패널, REST API를 추가하거나 회의 안건을 바꿀 때 필요한 소스 경로와 검증 기준을 확인한다.
---

[협업 문서 목차](/blog/seulgae-tech-lab-01-overview) · [회의실 이동과 채팅](/blog/seulgae-tech-lab-03-multiplayer) · [방명록과 사내 게시판](/blog/seulgae-tech-lab-06-community-and-office)

## 작업 시작점

- **적용 범위** · 새 오브젝트, 패널, REST API를 추가하거나 회의 안건을 바꿀 때
- **먼저 열 파일** · `frontend/src/components/GameCanvas.tsx`
- **변경 후 확인** · 패널 열기·닫기와 포커스 복귀를 확인하고 안건 API 변경은 BoardServicesTest와 CI 계약을 본다.

## React 골격과 Phaser 화면

`frontend/src/main.tsx`는 React를 시작한다. `App.tsx`는 방 이름과 테마, 설명 영역, 게임 영역을 감싸는 공통 골격이다. 방을 문으로 이동하면 방 상태가 바뀌고 화면과 안내가 바뀐다. 사용자 경험의 중심은 방 상태와 오브젝트 이벤트다. URL 라우트 목록 대신 `game/maps/rooms.ts`, `shared/lobby-world.json`, `GameCanvas.tsx`를 읽으면 화면을 추가할 위치를 찾을 수 있다. [main.tsx](https://github.com/seulgae/seulgae-tech-lab/blob/9328d6442ca412f5cd5b390d32569e27bc985fef/frontend/src/main.tsx) · [App.tsx](https://github.com/seulgae/seulgae-tech-lab/blob/9328d6442ca412f5cd5b390d32569e27bc985fef/frontend/src/App.tsx) · [rooms.ts](https://github.com/seulgae/seulgae-tech-lab/blob/9328d6442ca412f5cd5b390d32569e27bc985fef/frontend/src/game/maps/rooms.ts)

`GameCanvas.tsx`는 Phaser Game, 입력, 이벤트와 네트워크 클라이언트를 조립하고, 컴포넌트를 내려갈 때 연결·리스너·게임을 정리한다. `LabLobbyScene.ts`는 월드, 캐릭터와 상호작용을 관리한다. 양식, 대화 상자, 목록은 `frontend/src/features/`의 React 컴포넌트로 구성한다. 방 배치와 그리기, 데이터 목록이 서로 다른 이유로 바뀌므로 소유 위치를 먼저 확인한다. [GameCanvas.tsx](https://github.com/seulgae/seulgae-tech-lab/blob/9328d6442ca412f5cd5b390d32569e27bc985fef/frontend/src/components/GameCanvas.tsx) · [LabLobbyScene.ts](https://github.com/seulgae/seulgae-tech-lab/blob/9328d6442ca412f5cd5b390d32569e27bc985fef/frontend/src/game/scenes/LabLobbyScene.ts)

## 회의 안건 목록 따라가기

```text
회의실의 안건 상호작용 → 씬의 UI 이벤트
  → GameCanvas → AgendaPanel → boardsApi.fetchAgendas
  → GET /api/meeting-agendas?limit=20&offset=0
  → MeetingAgendaController → MeetingAgendaServiceImpl
  → JdbcMeetingAgendaRepository → lab.tb_lab_meeting_agenda
```

- `AgendaPanel.tsx`가 목록과 다음 페이지 상태를 렌더링한다. `boardsApi.ts`는 읽기·작성·수정·삭제의 HTTP 계약과 수정 키 전달을 관리한다. [AgendaPanel.tsx](https://github.com/seulgae/seulgae-tech-lab/blob/9328d6442ca412f5cd5b390d32569e27bc985fef/frontend/src/features/boards/AgendaPanel.tsx) · [boardsApi.ts](https://github.com/seulgae/seulgae-tech-lab/blob/9328d6442ca412f5cd5b390d32569e27bc985fef/frontend/src/features/boards/boardsApi.ts)
- 컨트롤러는 limit·offset 경계를 검증하고 쓰기에 인증과 요청 빈도 제한을 적용한다. 서비스는 요청 개수보다 한 건 더 읽어 다음 페이지 여부를 계산한다. 저장소는 생성 시각과 ID 정렬로 순서를 고정하며 JdbcClient의 이름 붙은 파라미터로 값을 바인딩한다. 작성자와 기존 수정 키의 처리는 서비스와 공통 소유권 코드를 함께 읽는다. [컨트롤러](https://github.com/seulgae/seulgae-tech-lab/blob/9328d6442ca412f5cd5b390d32569e27bc985fef/backend/src/main/java/kr/seulgae/techlab/meeting/agendas/controller/MeetingAgendaController.java) · [서비스](https://github.com/seulgae/seulgae-tech-lab/blob/9328d6442ca412f5cd5b390d32569e27bc985fef/backend/src/main/java/kr/seulgae/techlab/meeting/agendas/service/impl/MeetingAgendaServiceImpl.java) · [JDBC 저장소](https://github.com/seulgae/seulgae-tech-lab/blob/9328d6442ca412f5cd5b390d32569e27bc985fef/backend/src/main/java/kr/seulgae/techlab/meeting/agendas/repository/impl/JdbcMeetingAgendaRepository.java)
- 앱 시작점은 `TechLabApplication.java`다. 서버에서 기능을 추가할 때는 `backend/src/main/java/kr/seulgae/techlab/`의 기능별 패키지와 `controller`, `service`·`service/impl`, `repository`·`repository/impl`, `dto`, `entity`의 기존 배치를 확인한다. 스키마는 `backend/src/main/resources/db/migration/`에서 추적한다. [백엔드 패키지 문서](https://github.com/seulgae/seulgae-tech-lab/blob/9328d6442ca412f5cd5b390d32569e27bc985fef/docs/backend-structure.md) · [마이그레이션 디렉터리](https://github.com/seulgae/seulgae-tech-lab/blob/9328d6442ca412f5cd5b390d32569e27bc985fef/backend/src/main/resources/db/migration)

## 무엇부터 바꿀까

안내 문구나 조작은 상호작용 등록과 해당 React 패널을 먼저 본다. API 응답을 바꿀 때는 DTO, 호출 모듈, 화면과 테스트를 함께 확인한다. 안건 작성 실패는 HTTP 응답에서, 실시간 이동 실패는 WebSocket 상태에서 조사한다. CI의 PostgreSQL 계약 테스트 파일명은 `backend/tests/research-api.mjs`다. 파일명의 역사와 현재 계약은 테스트 본문 및 V15 적용 이후의 코드로 판단한다. 코드 기준은 `develop 9328d64`다. [API 계약 테스트](https://github.com/seulgae/seulgae-tech-lab/blob/9328d6442ca412f5cd5b390d32569e27bc985fef/backend/tests/research-api.mjs) · [CI 워크플로](https://github.com/seulgae/seulgae-tech-lab/blob/9328d6442ca412f5cd5b390d32569e27bc985fef/.github/workflows/ci.yml)
