---
title: 11월 30일 운영 배포 검증 기록 · 오디세이와 기술 연구소
date: 2026-11-30
createdAt: 2026-11-30T18:35:16+09:00
tags: 홈 서버, Tailscale Funnel, Docker Compose, PostgreSQL, Flyway, GitHub Actions, GHCR
summary: 두 앱의 배포 실행과 공개 헬스 응답을 확인한 11월 30일 기록이다.
category: home-server
---

최초 운영 배포, 자동화 및 복구 절차는 [인프라 재구축 연재](/blog/side-project-infra-01-overview)에서 이어서 확인할 수 있다.

## 2026년 11월 30일 운영 확인 범위

오디세이 main `9cd7b44c1880058d2857e0ec1aa103f08748ac50`와 연구소 main `69b7d857e79b5a88641eb3e4b00a665ac2043058`의 CI와 후속 배포 job 성공을 확인했다. 서버로 검증 릴리스를 요청하는 단계도 성공했다. 이는 해당 배포 시점의 기록이다. 2026년 11월 30일에 두 서비스의 공개 화면과 헬스 경로에서 HTTP 200을 확인했다. 연구소의 공개 빌드 응답 SHA는 해당 배포 기록과 일치했다. DB와 컨테이너는 운영 서버에서 별도 조회가 필요하다. OAuth 로그인, 운영 Kafka에서 FCM 단말까지의 전달과 회의실 WebSocket 왕복도 개별 검증 항목이다. [오디세이 CI](https://github.com/seulgae/seulgae-odyssey/actions/runs/46371898139) · [오디세이 배포 실행](https://github.com/seulgae/seulgae-odyssey/actions/runs/46372541403) · [연구소 CI](https://github.com/seulgae/seulgae-tech-lab/actions/runs/46371920742) · [연구소 배포 실행](https://github.com/seulgae/seulgae-tech-lab/actions/runs/46372613118)
