---
title: 알림 저장·Outbox·Kafka·FCM · 슬개 오디세이
date: 2026-11-30
createdAt: 2026-11-30T18:35:16+09:00
category: seulgae-odyssey
tags: Kafka, Transactional Outbox, FCM, PostgreSQL, PWA
summary: 알림 생성, 모바일 푸시, 재시도와 DLT를 수정할 때 필요한 소스 경로와 검증 기준을 확인한다.
---

[협업 문서 목차](/blog/seulgae-odyssey-01-overview) · [브라우저 타이머 알림](/blog/seulgae-odyssey-10-pomodoro) · [운영 배포](/blog/seulgae-odyssey-05-shared-deployment)

## 작업 시작점

- **적용 범위** · 알림 생성, 모바일 푸시, 재시도와 DLT를 수정할 때
- **먼저 열 파일** · `backend/src/main/java/com/seulgae/odyssey/notification/service/impl/NotificationServiceImpl.java`
- **변경 후 확인** · PushDbTest와 PushKafkaFlowTest로 저장·중복·재시도를 확인하고 단말 전달은 별도로 확인한다.

## 앱 안에 보이는 알림부터 추적하기

아침 요약 스케줄러는 `DailySummaryServiceImpl`을 호출한다. 서비스는 대상 회원의 설정 시각과 요약 내용을 확인하고 회원·일자에 대한 중복 키로 `NotificationServiceImpl.create`를 호출한다. 설정 화면의 시험 알림도 같은 생성 경로를 사용한다. 공고의 지원 상태 변경이 곧바로 모바일 푸시를 발행하는 구현은 확인되지 않는다. 채용 기록과 알림의 업무 경계를 분리해 읽는다. [DailySummaryServiceImpl.java](https://github.com/seulgae/seulgae-odyssey/blob/5da00af095347b783c990707843bfa33315c0281/backend/src/main/java/com/seulgae/odyssey/notification/service/impl/DailySummaryServiceImpl.java) · [NotificationServiceImpl.java](https://github.com/seulgae/seulgae-odyssey/blob/5da00af095347b783c990707843bfa33315c0281/backend/src/main/java/com/seulgae/odyssey/notification/service/impl/NotificationServiceImpl.java)

```text
요약 또는 시험 알림
  → 같은 PostgreSQL 트랜잭션에서 알림 + 조건부 Outbox 저장
  → Outbox 발행기 → Kafka 요청 토픽
  → Kafka 소비자 → 알림·설정·활성 기기 재조회
  → 기기별 FCM 전송 및 결과 기록 → 서비스 워커가 알림 표시
```

## 실패가 생기는 경계

| 경계 | 처리와 선택 이유 |
| --- | --- |
| 알림 저장 | 내부 링크와 회원별 중복 키를 검사한다. Outbox가 켜져 있고 회원의 푸시 설정이 허용할 때 알림과 발행 의도를 같은 트랜잭션으로 저장한다. 트랜잭션 실패 시 함께 롤백되며, Outbox를 끈 상태에서는 앱 내 알림을 남긴다. |
| DB → Kafka | `OutboxPublishScheduler`가 준비된 PENDING 행을 `OutboxPublisher`로 처리한다. `KafkaOutboxSender`는 브로커 응답을 기다린 뒤 성공한 행을 PUBLISHED로 표시한다. 실패한 행은 지수 백오프로 미루고 현재 배치를 중단한다. `OutboxEvent`는 실패 10회에 FAILED로 전환한다. 이 상태는 소비자 DLT와 별개다. |
| Kafka → 소비자 | 발행 키는 회원 ID, 요청 토픽은 `notification.push.requested`다. `PushRequestedConsumer`가 형식·버전을 확인하고 알림 ID로 발송을 요청한다. 일시 오류는 기본 1초부터 두 배씩 최대 3회 재시도한 뒤 `notification.push.dlt`로 보낸다. 잘못된 이벤트는 즉시 DLT로 보낸다. |
| 소비자 → FCM | `PushDispatchServiceImpl`은 현재 설정·알림 나이·활성 기기를 다시 평가한다. 보낸 기기의 SENT 행은 건너뛴다. 무효 토큰은 기기를 비활성화하고, 영구 오류는 실패로 기록하며, 일시 오류가 남으면 재시도를 요청한다. 일별 요약은 한국 날짜가 바뀌면 건너뛴다. |
| FCM → 브라우저 | 모바일 설정에서 기기를 등록하고 토큰을 서버에 연결한다. `frontend/public/sw.js`는 수신 메시지로 알림을 표시하고 클릭 시 허용된 내부 경로로 이동한다. 토큰·서비스 계정·사용자 데이터는 운영 문서나 예제에 복사하지 않는다. |

위 흐름은 `backend/src/main/java/com/seulgae/odyssey/push/`의 발행기와 소비자, `V15__create_notification_push.sql`의 저장 구조에서 확인할 수 있다. [OutboxPublisher.java](https://github.com/seulgae/seulgae-odyssey/blob/5da00af095347b783c990707843bfa33315c0281/backend/src/main/java/com/seulgae/odyssey/push/service/impl/OutboxPublisher.java) · [PushKafkaConfig.java](https://github.com/seulgae/seulgae-odyssey/blob/5da00af095347b783c990707843bfa33315c0281/backend/src/main/java/com/seulgae/odyssey/push/kafka/PushKafkaConfig.java) · [PushDispatchServiceImpl.java](https://github.com/seulgae/seulgae-odyssey/blob/5da00af095347b783c990707843bfa33315c0281/backend/src/main/java/com/seulgae/odyssey/push/service/impl/PushDispatchServiceImpl.java) · [FCM 오류 분류](https://github.com/seulgae/seulgae-odyssey/blob/5da00af095347b783c990707843bfa33315c0281/backend/src/main/java/com/seulgae/odyssey/push/fcm/FcmErrorClassifier.java) · [V15 마이그레이션](https://github.com/seulgae/seulgae-odyssey/blob/5da00af095347b783c990707843bfa33315c0281/backend/src/main/resources/db/migration/V15__create_notification_push.sql) · [서비스 워커](https://github.com/seulgae/seulgae-odyssey/blob/5da00af095347b783c990707843bfa33315c0281/frontend/public/sw.js)

## 중복과 장애를 어떻게 확인할까

브로커 수락과 DB의 PUBLISHED 커밋은 서로 다른 시스템에서 일어난다. 그 사이에 프로세스가 멈추면 같은 이벤트가 다시 발행될 수 있다. 기기별 SENT 기록은 이미 저장된 성공을 건너뛰게 하지만, FCM 수락 직후 DB 기록이 실패하는 창까지 닫지는 않는다. 장애를 볼 때는 Outbox의 FAILED·대기 시각, Kafka DLT, 기기별 발송 결과를 차례로 확인한다. 운영 DLT를 자동으로 재처리하는 절차는 확인하지 못했다.

`PushDbTest`에는 발행 배치 중단, 중복 수신, 무효 토큰, 실패 기기 재시도, 오래된 알림 생략이 있다. `PushKafkaFlowTest`는 내장 Kafka와 테스트 발송기로 정상 소비, 재시도 후 DLT, 형식 오류의 즉시 DLT를 시험한다. `NotificationOutboxOffDbTest`는 Outbox를 꺼도 앱 내 알림이 저장되는 경계를 검사한다. [PushDbTest.java](https://github.com/seulgae/seulgae-odyssey/blob/5da00af095347b783c990707843bfa33315c0281/backend/src/test/java/com/seulgae/odyssey/PushDbTest.java) · [PushKafkaFlowTest.java](https://github.com/seulgae/seulgae-odyssey/blob/5da00af095347b783c990707843bfa33315c0281/backend/src/test/java/com/seulgae/odyssey/PushKafkaFlowTest.java) · [NotificationOutboxOffDbTest.java](https://github.com/seulgae/seulgae-odyssey/blob/5da00af095347b783c990707843bfa33315c0281/backend/src/test/java/com/seulgae/odyssey/NotificationOutboxOffDbTest.java)

코드 기준은 `develop 5da00af`, 기능 병합 근거는 PR #30이다. 작업 기록에는 내장 브로커 테스트가 있고, 운영 Kafka 연결과 실제 안드로이드 수신은 미확인으로 남아 있다. 이후 배포 작업 성공 기록에서도 FCM 전달을 독립적으로 검증한 결과는 확인되지 않았다. [PR #30](https://github.com/seulgae/seulgae-odyssey/pull/30) · [푸시 작업 기록](https://github.com/seulgae/seulgae-odyssey/blob/5da00af095347b783c990707843bfa33315c0281/docs/worklog/2026-11-30-01-mobile-push.md) · [기기 설정 가이드](https://github.com/seulgae/seulgae-odyssey/blob/5da00af095347b783c990707843bfa33315c0281/docs/guides/mobile-push-setup.md)
