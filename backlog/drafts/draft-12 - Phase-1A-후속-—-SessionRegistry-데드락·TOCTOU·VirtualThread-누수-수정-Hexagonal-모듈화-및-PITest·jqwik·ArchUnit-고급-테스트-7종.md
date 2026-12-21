---
id: DRAFT-12
title: >-
  Phase 1A 후속 — SessionRegistry 데드락·TOCTOU·VirtualThread 누수 수정, Hexagonal 모듈화 및
  PITest·jqwik·ArchUnit 고급 테스트 7종
status: Draft
assignee: []
created_date: '2026-12-11T15:50:00Z'
updated_date: '2026-12-11T15:50:00Z'
labels:
  - phase1a
  - concurrency
  - security
  - architecture
  - advanced-testing
dependencies: []
priority: high
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 왜 필요한가 (Why — 기존 DRAFT-11 및 DRAFT-1~10과 비중복 신규 감사 결과)
2026-12-12 Phase 1A 읽기 전용 감사(`freeride/references/quality-audits/2026-12-12-workspace-maturity/phase1a/audit-claude-factory-repos.md`, `freeride/references/quality-audits/2026-12-12-workspace-maturity/phase1a/audit-bin-and-cross-repo-cli.md`)에서 기존 `DRAFT-11`(비멱등 `reset()`, `WorktreeManager` 크래시 잔류, `cli/run.sh`, 기본 `jqwik` PBT)에 포함되지 않은 **신규 P0 4건(데드락·TOCTOU 고아 프로세스·가상 스레드 hang·옵션 인젝션)·P1/P2 6건·횡단 CLI 3건, Hexagonal OOP 구조화 및 고급 테스트 7종 + ArchUnit** 과제가 실측 확인되었다. (`dev-toolchain decision-25`에 따라 `claude` 담당 저장소의 코드·설정은 직접 수정하지 않고 후속 draft 1장으로 위임한다.)

### 신규 적대적 엣지케이스 (10건 + 횡단 CLI)
1. **[P0 / EC-AO1] `SessionRegistry.admit` 자가 영구 데드락 (`SessionRegistry.java:124-129`)**: `capacity=1` 상태에서 동일 `taskId` 중복 `admit` 시 `while (activeCount >= capacity) wait()`이 중복 검사보다 먼저 실행되어 자가 영구 데드락 발생.
2. **[P0 / EC-AO2] `attach` ↔ `retire` TOCTOU 고아 OS 프로세스 (`SessionRegistry.java:138-147,165-177`)**: `retire` 후 지연된 `attach`가 이미 취소된 슬롯에 프로세스를 붙여 종료 신호가 도달하지 않는 고아 프로세스 생성.
3. **[P0 / EC-AO3] `BacklogClient` VirtualThread `pool.close()` hang 및 무제한 `readAllBytes()` OOM (`BacklogClient.java:101-117,130`)**: 인터럽트/타임아웃 시 `ExecutorService.close()`가 무한 대기하고 stdout/stderr 무제한 버퍼링으로 OOM 위험.
4. **[P0 / EC-AO4] 중첩 원격 브랜치 오탐 차단 및 `Main.java:55` CLI 옵션 인젝션**: `taskId`로 `--all`, `../etc` 등 옵션/경로 문자열이 git/backlog 하위 프로세스에 `--` 없이 전달.
5. **[P1 / EC-AO5] `Duration.ofNanos(500_000).toMillis() == 0L` 타임아웃 절삭**: 서브밀리초 `Duration`이 `0ms`(무한 대기 또는 즉시 타임아웃)로 붕괴.
6. **[P1 / EC-AO6] `getOutputStream().close()` 고아화·`ByteArrayOutputStream` OOM·벽시계 `Instant.now()` 의존**: 단조 시계(`System.nanoTime()`/`Clock` 포트) 미사용으로 NTP 점프 시 타임아웃 오작동.
7. **[P1 / EC-AO7] `await()` 비인터럽트블 및 자식(descendant) 프로세스 탈출**: `Process.descendants()` 트리 정리 누락.
8. **[P1 / EC-AO8] 환경변수 파서 비대칭 및 `NoSuchElementException`**: 빈 값/공백/미지 키 처리 불일치.
9. **[P2 / EC-AO9] Description 본문 내 `Status: Done` 텍스트 오파싱**: YAML 프론트매터 경계 밖 문자열을 카드 상태로 오인.
10. **[P2 / EC-AO10] `Main.java:108-112` 비-데몬 `System.exit` 스레드 (Test-Induced Design Damage)**: JVM 종료 강제로 단위·통합 테스트 격리 불가.
11. **[횡단 CLI / `audit-bin-and-cross-repo-cli.md` EC-14, EC-15, EC-19]**: `--version` 미지원, `--` 옵션 종료 마커 미처리, `USAGE` 문구에 `agent-orchestrator` 명령명 불일치.

## 어떻게 동작하는가 (How — Hexagonal OOP 모듈화 · 개명 · 고급 테스트 7종 + ArchUnit)
- **OOP / Hexagonal 모듈화 (5개 대상, 파울러 `Split Phase` · 톰 홈버그 `클린아키텍처` · `JAVA CONCURRENCY IN PRACTICE`)**:
  1. `process` 패키지: Bounded stream reader(최대 바이트 상한), `Process.descendants()` 강제 회수, `Clock`/단조 시계 주입.
  2. `domain` 불변 `record`: `TaskId`(정규식 검증, 옵션/경로 인젝션 원천 차단), `SessionSlot`, `BacklogCard`.
  3. `backlog` Split Phase: YAML 프론트매터 경계 파서와 본문 분리 + `--` 종료 마커 강제.
  4. `orchestration` 유스케이스 계층 분리.
  5. `SessionCoordinator` + `ExitHandler` 포트(`System.exit` 격리, `admit` 중복 검사 선행 및 원자적 상태 머신 `ADMITTED → ATTACHED → RETIRING → RETIRED`).
- **가독성 식별자 개명 (10건, `읽기 쉬운 코드` · `이펙티브 자바 3편`)**: 축약·모호 변수/메서드 10건(`audit-claude-factory-repos.md` §3.2 명세) 도메인 용어로 개명.
- **고급 테스트 7종 + ArchUnit Fitness Functions (시나리오 M-2, S-2, MR-2, D-2, P-2, F-2, C-2, AU-1)**:
  1. **Mutation (`PITest 1.19.0+` Java 25)**: `SessionRegistry`/`BacklogClient`/`RunCommand` 도메인 변이 점수 **≥ 90%**.
  2. **Stateful / Model-Based (`jqwik` `ActionChain`)**: `admit`/`attach`/`retire`/`cancel`/`shutdown` 임의 시퀀스 모델 검증(고아 프로세스 0, 데드락 0, 용량 불변식 `0 <= active <= capacity`).
  3. **Metamorphic (Chen et al. 2018)**: 카드 본문 주석·공백 삽입 및 `isRunnable` 단조성 변성 관계 검증.
  4. **Differential (McKeeman 1998)**: `hasUnmergedTaskBranch` 로직 vs 실제 `git` CLI 오라클 차분 검증.
  5. **Combinatorial Pairwise (t=2, `jqwik`)**: `RunCommand.execute()` 7인자 `[HEAD 상태, 카드 상태, 워크트리 상태, 용량, 타임아웃, 취소 신호, 브랜치 중첩]` 2-way 커버링 어레이.
  6. **Fault-Injection / Signal Chaos**: `SIGSTOP`/`SIGTERM` 무시 자식 프로세스 회수, 스레드 `interrupt()` 복구, `ENOSPC`/대용량 출력 스트림 상한 절단 검증.
  7. **Concurrency / TOCTOU (`CyclicBarrier` + VirtualThreads)**: 다중 스레드 동시 `admit`/`attach`/`retire` 경합에서 데드락·고아 프로세스 0건.
  8. **ArchUnit 피트니스 함수 (`AU-1`, 5개 `@ArchTest` 규칙, 닐 포드 `The Hard Parts`)**: `domain`→`adapter`/`process` 의존 금지, `System.exit`는 `Main`/`ExitHandler` 외 금지, 순환 패키지 의존 0건 등 자동 강제.

## 무엇으로 확인하는가 (Verify)
- `./gradlew test pitest` (또는 Gradle 변이 태스크) 100% 통과, PITest Mutation Score ≥ 90%, ArchUnit 5개 규칙 100% 통과.
- `CyclicBarrier` 동시성 스트레스 테스트 100회 반복 0 flaky·0 deadlock·0 orphan process.
- `cli-audit --strict` 기준 `--version`, `--`, `USAGE` 명령명 일치 통과.

## 어디까지이고 한계는 무엇인가 (Limit & Trade-off)
- 기존 `DRAFT-11`(기본 `reset()` 멱등성·`cli/run.sh`·기본 `jqwik`) 및 `DRAFT-1~10`(포트/어댑터·토큰 예산·Lucene 설계)과 중복하지 않으며, 현행 Java 코드의 P0 동시성/보안 결함과 고급 테스트 7종 + ArchUnit 도입에 집중한다.
- 실제 외부 Claude API 네트워크 호출은 차분/장애 테스트에서 로컬 스텁 프로세스로 대체해 오프라인 결정론을 보장한다.
- 참고 근거: `freeride/references/quality-audits/2026-12-12-workspace-maturity/phase1a/audit-claude-factory-repos.md`, `freeride/references/quality-audits/2026-12-12-workspace-maturity/phase1a/audit-bin-and-cross-repo-cli.md`.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 EC-AO1~AO4 수정: SessionRegistry 중복 admit 자가 데드락 제거, attach/retire 원자적 상태 전이로 고아 프로세스 차단, BacklogClient 인터럽트 안전 종료 및 stdout/stderr 상한 버퍼, TaskId 검증 및 -- 마커로 CLI 옵션 인젝션 차단
- [ ] #2 EC-AO5~AO10 및 횡단 CLI 수정: 서브밀리초 Duration 보정, 단조 시계 주입, descendants() 회수, 프론트매터 경계 파싱, ExitHandler 분리, --version/--/USAGE 정렬
- [ ] #3 Hexagonal OOP 모듈화 5개 영역(process/domain/backlog/orchestration/SessionCoordinator) 및 식별자 10건 개명 완료
- [ ] #4 고급 테스트 7종(PITest >= 90%, jqwik ActionChain, Metamorphic, Differential git CLI, Pairwise 7인자, Fault/Signal Chaos, CyclicBarrier Concurrency) + ArchUnit 5개 @ArchTest 규칙 통과
<!-- AC:END -->

## Definition of Done
<!-- DOD:BEGIN -->
- [ ] #1 ./gradlew test 및 PITest(>= 90%)·ArchUnit 전체 통과, 동시성 스트레스 테스트 0 flaky
- [ ] #2 source-header lint --strict 0건 및 아키텍처 피트니스(순환 패키지 의존 0건, System.exit 격리) 통과
- [ ] #3 기존 DRAFT-11 및 DRAFT-1~10과 중복 없이 1커밋 단위로 정리
<!-- DOD:END -->
