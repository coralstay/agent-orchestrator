---
id: DRAFT-9
title: '주석 4절 적용: 소스 · 테스트 35개 파일에 [왜] [동작] [확인] [한계] (source-header decision-1)'
status: Draft
assignee: []
created_date: '2026-12-04T03:55:00Z'
labels:
  - docs
  - format
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 배경
유저(2026-11-30 · 12-04): 모든 소스 · 테스트 파일에 네 가지(왜 · 동작 · 확인 · 한계)를 주석으로, 저장소마다 카드 한 장. 규칙: source-header decision-1 · TASK-44. agile-hooks TASK-79 · dev-toolchain TASK-180 다음 세 번째 저장소.
2026-12-04 이 저장소 source-header lint: Q001 35건(소스 12 = src/main/java 10 · scripts/make-sandbox.sh · design/build-diagrams.py, 테스트 23 = src/test/java), N001 0.

## 비즈니스 규칙
- B1 (AC #1) 4절은 근거가 있는 사실만. 근거가 없으면 '[확인] 미검증 — <이유>', '[한계] 알려진 한계 없음(날짜 기준)'
- B2 (AC #2) 주석만 바꾼다 — 주석 · 빈 줄을 뺀 줄이 변경 전과 같고 gradle test · 커버리지 결과가 같다

## 하지 않는 것
동작 변경, md · 설정 파일(build.gradle.kts 등)
<!-- SECTION:DESCRIPTION:END -->
