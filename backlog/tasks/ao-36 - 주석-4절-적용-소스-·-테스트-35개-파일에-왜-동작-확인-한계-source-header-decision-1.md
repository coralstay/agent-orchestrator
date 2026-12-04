---
id: AO-36
title: '주석 4절 적용: 소스 · 테스트 35개 파일에 [왜] [동작] [확인] [한계] (source-header decision-1)'
status: In Progress
assignee: []
created_date: '2026-12-04T03:55:00Z'
updated_date: '2026-12-04T03:59:00Z'
labels:
  - docs
  - format
dependencies: []
references:
  - decision-7
documentation:
  - https://github.com/coralstay/source-header/blob/main/README.md
  - >-
    /Users/flynn_macpro/githubs/dev-tools/source-header/backlog/decisions/decision-1
    - 모든-소스-·-테스트-파일은-헤더-바로-아래에-왜-·-동작-·-확인-·-한계-4절을-둔다.md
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

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 Q001 이 가리키던 35개 파일이 모두 4절을 갖고 이 저장소에서 'source-header lint --strict' 가 exit 0 이다(B1)
- [ ] #2 주석만 바뀌었다: 주석 · 빈 줄을 뺀 줄이 기준 커밋과 같고(py 는 ast.dump, sh 는 dash -n), ./gradlew test · 커버리지 검증 결과가 같다(B2)
- [ ] #3 4절 적용을 검사하는 JUnit 테스트가 있다(추적되는 java · py · sh 파일의 4절 존재 · 순서, <ID>#n · #Bk 표식)
<!-- AC:END -->

## Definition of Done
<!-- DOD:BEGIN -->
- [ ] #1 gradle test · jacoco 커버리지 · source-header lint --strict 출력을 Notes 에 첨부
- [ ] #2 '미검증' · '알려진 한계 없음'으로 적은 파일 목록을 Notes 에 남긴다
<!-- DOD:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
### Subjective
유저: 모든 파일에 왜 · 동작 · 확인 · 한계 주석, 저장소마다 카드 한 장. 세 번째 저장소 agent-orchestrator.

### Objective
- lint: Q001 35 · N001 0. 소스: Main · RunCommand · AgentRunner · BacklogClient · TaskCardSource · BacklogCardSource · ModelPolicy · SessionRegistry · AgentSpawner · WorktreeManager, scripts/make-sandbox.sh, design/build-diagrams.py. 테스트 23(src/test/java)
- 커밋 전 testCommand(./gradlew test), testFirst(src/main · src/test), coverageCommand(jacoco 100% 검증)
- 근거: 각 클래스 javadoc · design/ 1.01 · 1.02 원칙 · decision-1~14 · 카드(AO-1~35)
- agile-hooks TASK-79 경험: 새 검사 테스트는 전 파일 적용 전엔 실패해 묶음별 커밋을 못 한다(커밋 전 테스트 · protect_tests)

### Assessment
TASK-79 · 180 과 같은 방식. java 는 // 접두사로 4절을 넣는다. 검사 테스트를 먼저 써서 실패를 본 뒤 전 파일에 적용하고 한 번에 커밋한다.

### Plan
1. AC #3 JUnit 검사 테스트 먼저 — 실패 확인(커밋하지 않음).
2. 소스 12 · 테스트 23 에 4절.
3. 코드 무변경 확인(기준 커밋 대비), gradle test · 커버리지, lint --strict → 한 번에 커밋.
4. Notes → Done → PR.
<!-- SECTION:PLAN:END -->
