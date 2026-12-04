---
title: 홈서버 전환 기록 — 개발 VM과 물리 운영 서버를 나눈 이유
date: 2026-11-29
createdAt: 2026-11-29T07:31:16+09:00
tags: Home Server, Ubuntu, GitHub Actions, Docker, PostgreSQL, Tailscale, OIDC, Flyway
summary: 11월 29일 홈서버 전환의 배경과 DB 인증 수정 사례를 기록하고 12월 2일 기준 재구축 절차로 연결한다.
category: home-server
---

## 개발 환경과 운영 서버를 나눈 이유

2026년 11월 29일에는 Hyper-V에서 물리 Ubuntu로 서비스를 옮긴 뒤 개발 환경도 다시 정리했다. 개발 PC에서 앱을 실행할 때는 개발 VM의 공용 인프라를 쓰고, 물리 서버에서는 두 앱을 별도 릴리스로 운영하는 방향이었다. 기존 시스템에서 연구소는 GitHub Actions가 서버에 배포를 요청했고, 오디세이는 서버의 systemd timer가 변경을 가져왔다.

전환에서 해결하려던 문제는 검사한 커밋과 운영 서버에서 실행하는 이미지가 어긋날 수 있다는 점이었다. 배포 요청에 CI 실행 ID와 전체 SHA를 연결하고, 서버는 릴리스에 기록된 digest를 확인하도록 구성했다. 이전에 이미지와 Compose 버전이 어긋났던 사례는 [초기 CI/CD 구축 기록](/blog/home-server-github-actions-cicd)에 남아 있다.

## 운영 PostgreSQL 인증 수정

운영 PostgreSQL 인증 관련 수정은 연구소 커밋 68d1ee6에 반영됐다. 검증용 DB 접속을 컨테이너 안에서 수행하도록 조정하고 마이그레이션 컨테이너 테스트를 보완했다. 사전 검증과 실제 마이그레이션이 어떤 접속 경로와 인증 정보를 사용하는지 함께 확인해야 한다는 점을 보여 준다.

## 이후 확인과 현재 절차

11월 30일에는 두 프로젝트의 CI와 후속 배포 작업이 성공했고, 두 공개 화면과 헬스 경로의 응답을 확인했다는 기록이 남았다. 12월 2일 기준 앱 구성과 설치 순서는 재구축 연재에서 확인할 수 있다. Kafka 푸시의 설정과 실제 전달 확인 범위는 Kafka 편에 정리했다.

- [11월 30일 두 서비스 배포 검증 기록](/blog/seulgae-odyssey-05-shared-deployment)
- [12월 2일 기준 인프라 재구축 순서](/blog/side-project-infra-01-overview)
- [Kafka DEV·PRD 구성과 푸시 검증](/blog/side-project-infra-03-kafka)
