---
id: DRAFT-11
title: 멱등성·회귀 결함 보강 및 jqwik 프로퍼티 기반 테스트 도입 (CLI·scripts·build-diagrams)
status: Draft
assignee: []
created_date: '2026-12-11T13:38:00Z'
updated_date: '2026-12-11T13:38:00Z'
labels:
  - testing
  - idempotency
  - pbt
  - regression
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 배경 (Why)
2026-12-11 읽기 전용 감사 결과, Java 25 CLI에는 예제 기반 단위 테스트(JaCoCo 100%)가 갖춰져 있으나 프로퍼티 기반 테스트(`jqwik` 등)가 0건이고, `design/build-diagrams.py`에는 테스트가 전무하며, 아래 멱등성·상태 누수·회귀 결함이 확인되었다.

1. **실패/인터럽트 시 워크트리·브랜치 누수 및 재시도 비멱등 (`RunCommand.java:170-181`)**: `worktrees.create(taskId)`를 `registry.admit()`보다 먼저 호출하므로, `admit` 거부·인터럽트로 에이전트를 한 번도 띄우지 못한 경우에도 `<repo>-wt/<id>` 워크트리와 0커밋 `task/<id>` 브랜치가 디스크에 남아 후속 `execute(taskId)` 재시도가 `EXIT_NOT_RUNNABLE`로 영구 막힌다(`RunCommandTest.java:336,508-530`). 또한 성공/실패 후 같은 `taskId`로 `execute()`를 2회 연속 호출했을 때의 재진입 멱등 회귀 테스트가 없다.
2. **`WorktreeManager.remove(taskId)` 연속 재호출 멱등성 미검증 (`WorktreeManager.java:101-107`)**: `WorktreeManagerTest`에 `remove(id); remove(id)` 2회 연속 호출 멱등 단언이 없다.
3. **`Main.parse(String[] args)` null 원소 NPE (`Main.java:55`)**: `args = new String[]{"run", null}` 입력 시 `args[1].strip()`이 `NullPointerException`을 던진다.
4. **`BacklogClient.parse` 섹션 덮어쓰기·AC 인덱스 오버플로 (`BacklogClient.java:206,248,263`)**: Description 등에 `Acceptance Criteria:
---`가 포함되면 `sections.put()`이 앞 섹션을 덮어쓰고, `#99999999999999999999` 같은 큰 AC 번호는 `Integer.parseInt`가 `NumberFormatException`을 던진다. `RunCommand.verdict`의 빈 AC 목록(`Done` + AC 0개 + 커밋 0개 → `SUCCESS`) 경계도 미검증이다.
5. **`scripts/make-sandbox.sh` 비원자적 생성 및 `--help` 오동작 (`scripts/make-sandbox.sh:23-38`)**: `--help`/`-h`를 경로로 취급해 `mkdir -p --help`를 시도하며, `mkdir -p "$DIR"` 이후 `backlog init`/`draft`/`git commit` 실패 시 `trap` 정리가 없어 반쯤 만든 디렉터리가 남아 재실행을 막는다.
6. **`design/build-diagrams.py` 테스트 0건·비멱등 (`design/build-diagrams.py:99-125,156`)**: `finish(finish(svg))`가 `<style>`과 `<svg>` 속성을 중복 삽입해 XML이 깨짐을 실측 확인(`finish_idemp: False`)했고, `--help` 가드도 없어 `--help` 실행 시 SVG를 덮어쓴다.
7. **프로퍼티 기반 테스트(PBT) 전무**: `build.gradle.kts`에 `jqwik` 등 PBT 의존성·테스트가 없다.

## 제안 동작 (How)
- `RunCommand.execute()`에서 `admit` 실패/인터럽트(에이전트 미기동) 시 생성한 빈 워크트리·브랜치를 정리하거나 `admit` 순서를 조정해 재시도 가능성을 확보하고, 성공·실패 후 중복 실행 및 `WorktreeManager.remove()` 연속 호출 멱등 테스트를 추가한다.
- `Main.parse`의 `args[1] == null` 방어, `BacklogClient.parse`의 섹션/정수 파싱 경계, `RunCommand.verdict`의 빈 AC 경계 회귀 테스트를 추가한다.
- `scripts/make-sandbox.sh`에 `-h`/`--help` 처리와 실패 시 `trap` 정리(반쪽 디렉터리 제거)를 추가하고 `MakeSandboxScriptTest`에 검증 케이스를 보강한다.
- `build.gradle.kts`에 `net.jqwik:jqwik`을 추가해 순수 함수(`Main.parse`, `BacklogClient.parse`/`isRunnable`, `RunCommand.verdict`/`timeoutFrom`, `WorktreeManager.worktreePath`/`branchName` 경로 탈출 불변식, `AgentSpawner.maxBudgetFrom`)와 `SessionRegistry` 동시 `admit`/`retire` 허가 보존 불변식을 PBT로 검증한다.
- `design/build-diagrams.py`의 `finish()`/`tokenize()` 멱등성·`--help`/`--check` 지원과 단위 테스트를 추가한다.

## 적용 경계 및 한계 (Limit)
- 타 에이전트 담당 저장소 규약(`decision-25`)에 따라 `antigravity`가 초안 1장만 작성하고 코드·설정은 수정하지 않음 — 담당 `claude` 에이전트가 검토·승격 후 반영한다.
- `pendingStubClasses`(`DRAFT-1..4` 스텁)의 미구현 메서드는 이 초안 범위 밖이며, 기존 JaCoCo line+branch 100% 게이트를 유지한다.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 RunCommand.execute()의 admit 실패/인터럽트 시 워크트리·브랜치 누수가 없고, 성공/실패 후 동일 taskId 재실행 및 WorktreeManager.remove() 2회 연속 호출의 멱등 테스트가 통과한다
- [ ] #2 Main.parse(new String[]{"run", null}), BacklogClient.parse(중복 섹션 헤더·오버플로 AC 번호), RunCommand.verdict(빈 AC 목록) 회귀 테스트가 통과한다
- [ ] #3 build.gradle.kts에 jqwik을 도입해 Main.parse · BacklogClient.parse/isRunnable · RunCommand.verdict/timeoutFrom · WorktreeManager.worktreePath/branchName · AgentSpawner.maxBudgetFrom · SessionRegistry 허가 보존 불변식 프로퍼티 테스트가 통과한다
- [ ] #4 scripts/make-sandbox.sh의 --help 처리 및 중간 실패 시 잔여 디렉터리 자동 정리(trap) 테스트가 MakeSandboxScriptTest에 추가되어 통과한다
- [ ] #5 design/build-diagrams.py의 finish() 멱등성·--help/--check 및 단위 테스트가 통과한다
<!-- AC:END -->

## Definition of Done
<!-- DOD:BEGIN -->
- [ ] #1 ./gradlew check(단위·jqwik·JaCoCo line+branch 100% 게이트)와 build-diagrams 테스트가 모두 통과한다
<!-- DOD:END -->
