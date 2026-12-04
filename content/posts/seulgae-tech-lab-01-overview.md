---
title: 협업 문서 목차 · 슬개 기술 연구소
date: 2026-11-30
createdAt: 2026-11-30T18:58:06+09:00
category: seulgae-tech-lab
tags: Seulgae Tech Lab, Phaser, React, Spring Boot, Onboarding
summary: 로컬 실행과 첫 PR, 로비·업무·게임·서버의 코드 진입점과 검증 방법을 작업별로 찾는다.
---

[기술 연구소 카테고리](/blog?category=seulgae-tech-lab) · [오디세이 협업 목차](/blog/seulgae-odyssey-01-overview)

연구소는 Phaser 로비에서 오브젝트와 상호작용해 업무 패널과 게임을 여는 웹 서비스다.

## 첫날 읽는 순서

1. [로컬 실행과 첫 PR](/blog/seulgae-tech-lab-04-first-pr)의 메모리 로비를 띄운다. 테스트 로비에서 방명록을 열고 닫은 뒤 캐릭터가 다시 움직이는지 본다.
2. [Phaser와 React 패널 구조](/blog/seulgae-tech-lab-02-architecture)에서 오브젝트 선택이 패널 열기로 이어지는 경로를 따라간다.
3. [공간별 소스와 검증 위치](/blog/seulgae-tech-lab-05-feature-map)에서 담당 기능의 구현 문서를 찾는다. 운영 변경은 [운영 인프라 재구축 목차](/blog/side-project-infra-01-overview)를 확인한다.

## 리뷰에 올리기 전에

- 재현 경로에 방 이름과 상호작용할 대상을 적는다. 패널을 여닫는 작업은 닫은 뒤 게임 입력이 복구되는지도 확인한다.
- 네트워크나 데이터 변경은 비회원·회원, 브라우저 두 개 또는 테스트 DB 중 해당 기능이 요구하는 조건을 준비한다.
- README의 기본 PR 대상은 `main`이다. 최근에는 `develop` 통합 뒤 릴리스 PR을 올린 기록도 있으므로 착수할 때 작업 대상 브랜치를 확인한다. [개발 환경과 PR](/blog/seulgae-tech-lab-04-first-pr)에서 두 경우의 검증 절차를 확인할 수 있다.

## 소스와 운영의 기준

연구소 `develop 9328d6442ca412f5cd5b390d32569e27bc985fef`의 코드·테스트를 기준으로 정리했다. 운영 릴리스 근거는 `main 69b7d857e79b5a88641eb3e4b00a665ac2043058`의 배포 이력이다. 두 커밋의 파일 트리는 일치했다. [개발 기준 커밋](https://github.com/seulgae/seulgae-tech-lab/commit/9328d6442ca412f5cd5b390d32569e27bc985fef) · [운영 반영 PR #136](https://github.com/seulgae/seulgae-tech-lab/pull/136)
