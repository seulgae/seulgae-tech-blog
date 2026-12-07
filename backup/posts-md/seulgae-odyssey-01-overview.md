---
title: 협업 문서 목차 · 슬개 오디세이
date: 2026-11-30
createdAt: 2026-11-30T18:58:06+09:00
category: seulgae-odyssey
tags: Seulgae Odyssey, React, Spring Boot, Onboarding
summary: 로컬 실행과 첫 PR, 일정·학습·채용·알림의 코드 진입점과 검증 방법을 작업별로 찾는다.
---

[오디세이 카테고리](/blog?category=seulgae-odyssey) · [기술 연구소 협업 목차](/blog/seulgae-tech-lab-01-overview)

오디세이는 할 일, 학습, 채용 활동을 관리하는 개인 대시보드다.

## 첫날 읽는 순서

1. [첫 실행과 PR 예제](/blog/seulgae-odyssey-04-first-pr)를 따라 로컬 앱을 띄운다. 일정 플래너를 열고 기간을 바꿔 목록이 갱신되는지 본다.
2. [화면과 서버 구조](/blog/seulgae-odyssey-02-architecture)에서 방금 사용한 화면의 입력이 서버까지 전달되는 경로를 따라간다.
3. 수정할 기능이 정해지면 [기능별 소스와 검증 위치](/blog/seulgae-odyssey-06-feature-map)에서 파일과 후속 글을 찾는다. 배포를 맡았다면 [운영 인프라 재구축 목차](/blog/side-project-infra-01-overview)에서 시작한다.

## 리뷰에 올리기 전에

- 재현 경로와 바뀐 동작을 적고, 화면 변경이면 로그인 전후 또는 모바일 상태 중 영향이 있는 쪽을 캡처한다.
- API·DB 변경은 회원 소유권, 오류 응답, 기존 데이터에 미치는 영향을 확인한다. DB 검증은 격리된 테스트 DB에서 실행한다.
- 작업 PR은 `develop`을 기준으로 준비하고, 운영 릴리스는 `develop → main`으로 진행한다. 검증 명령과 병합 후 확인 항목은 [개발 환경과 PR](/blog/seulgae-odyssey-04-first-pr)에 있다.

## 소스와 운영의 기준

오디세이 `develop 5da00af095347b783c990707843bfa33315c0281`의 코드·테스트를 기준으로 정리했다. 운영 릴리스 근거는 `main 9cd7b44c1880058d2857e0ec1aa103f08748ac50`과 연결된 배포 이력이다. 두 커밋의 파일 트리는 일치했다. 작업할 때는 현재 브랜치의 README와 CI를 확인한다. [개발 기준 커밋](https://github.com/seulgae/seulgae-odyssey/commit/5da00af095347b783c990707843bfa33315c0281) · [운영 반영 PR #32](https://github.com/seulgae/seulgae-odyssey/pull/32)
