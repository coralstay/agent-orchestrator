---
title: agent-orchestrator-guide
description: agent-orchestrator 명령줄 인터페이스 계약·환경 변수·단발 실행 생명주기·샌드박스 검증 가이드
authors: [coralstay, ai-antigravity]
license: AGPL-3.0-only
status: draft
created_date: '2026-12-19'
updated_date: '2026-12-19'
---

# agent-orchestrator 실행 · 명령줄 인터페이스 가이드

<!-- [왜] 루트 README.md를 간결하게 유지하면서도 명령줄 인터페이스(CLI) 인자·종료 코드·JSON 봉투·환경 변수·실행 생명주기·샌드박스 절차를 코드 근거와 일치하게 안내해야 한다. -->
<!-- [동작] Main.java·RunCommand.java·AgentSpawner.java·WorktreeManager.java·SessionRegistry.java·build.gradle.kts·scripts/make-sandbox.sh의 구현 계약을 항목별 표와 명령 예시로 정리한다. -->
<!-- [확인] ./gradlew check(JUnit 5 + JaCoCo 줄·분기 100% 게이트), docsync check --strict, source-header lint --strict로 일치 여부를 확인한다. -->
<!-- [한계] 미구현 시그니처 스텁(agent·card·policy)과 runs.jsonl 기록은 후속 백로그 카드(DRAFT-1~4·AO-7) 구현 시 본 문서와 설계 문서를 함께 갱신한다. -->

---

## 1. 명령줄 인터페이스 계약

실행 진입점은 `com.coralstay.orchestrator.Main`이며, `./gradlew installDist`로 생성된 `build/install/agent-orchestrator/bin/agent-orchestrator`(`~/githubs/bin/agent-orchestrator` 심볼릭 링크 대상)로 호출한다.

| 명령 | 형식 | 동작 |
| :--- | :--- | :--- |
| **`run`** | `agent-orchestrator run <taskId>` | 현재 디렉터리를 대상 저장소로 `RunCommand`를 실행해 태스크 1건을 격리 워크트리에서 처리한다 |
| **`plan`** | `agent-orchestrator plan [--json\|--format text\|json] [--from-stdin\|<taskId>...]` | 인자 또는 표준입력(일반 줄·`work-order` `JSON`·`NDJSON`)에서 중복 제거된 태스크 ID를 추출해 실행 계획을 출력한다 |
| **`help`** | `agent-orchestrator -h \| --help \| help` | 사용법·예시·옵션·종료 코드·환경 변수를 표준출력으로 출력한다 |
| **`version`** | `agent-orchestrator -V \| --version` | 도구 이름과 버전(`agent-orchestrator 1.0.0`)을 한 줄로 출력한다 |

### 종료 코드

| 종료 코드 | 상수·의미 | 발생 조건 |
| :---: | :--- | :--- |
| **`0`** | 정상 완료 (`EXIT_SUCCESS`) | `run` 브랜치 판정 성공, 또는 `plan`·`--help`·`--version` 정상 종료 |
| **`1`** | 실행 실패 (`EXIT_FAILURE`) | 에이전트 실행 오류·타임아웃·착수 안 됨·브랜치 판정 미충족 또는 표준입력 입출력 오류 |
| **`2`** | 사용법·설정 오류 (`EXIT_USAGE`) | 잘못된 명령·옵션·빈 `taskId`, 잘못된 환경 변수, 표준입력 상한(`2 MiB`) 초과·잘못된 `UTF-8`·`NUL` 바이트·비정상 `JSON` |
| **`3`** | 실행 불가 (`EXIT_NOT_RUNNABLE`) | `HEAD`가 `main`이 아님, 카드 미존재 또는 `To Do` 아님, 직접 의존 미완료, 미병합 `task/<taskId>` 브랜치 존재, 워크트리 생성 실패 |
| **`141`** | 파이프 단절 (`EXIT_SIGPIPE`) | 표준출력 쓰기 오류(`PrintStream.checkError()`) 발생 |

### `plan --json` 출력 봉투

`plan --json` 또는 `plan --format json`은 외부 라이브러리 없이 `RFC 8259` 5키 표준 `JSON` 봉투를 한 줄로 출력한다.

```json
{"schema_version":1,"tool":"agent-orchestrator","command":"plan","verdict":"PASS","summary":{"tasks":1,"source":"args"},"items":[{"id":"AO-1","command":"run AO-1"}]}
```

```bash
# work-order 파이프 연동 예시
work-order --dry-run --json . | agent-orchestrator plan --from-stdin --json
```

---

## 2. 환경 변수 및 보안·권한 경계

| 환경 변수 | 기본값 | 허용 형식 및 검증 규칙 |
| :--- | :--- | :--- |
| **`ORCHESTRATOR_MAX_BUDGET_USD`** | `1.00` | 양의 소수(`[0-9]+(\.[0-9]+)?`, `> 0`)만 허용하며 `claude`의 `--max-budget-usd`로 전달한다. 형식이 틀리면 실행 전 종료 코드 `2`로 거부한다 |
| **`ORCHESTRATOR_TIMEOUT_MINUTES`** | `30` | 양의 정수(분)만 허용한다. 형식이 틀리면 실행 전 종료 코드 `2`로 거부한다 |
| **`NO_COLOR`** | 미설정 | 비어 있지 않은 값 설정 시 `ANSI` 제어문자 출력을 금지한다 |

- **에이전트 호출 경계 (`AgentSpawner`)**: `claude -p <prompt> --permission-mode auto --permission-prompts none --output-format json --max-budget-usd <amount> --disallowedTools "Bash(git push:*)"` 형식으로 셸을 거치지 않고 `argv` 원소로 직접 전달한다. `--bare`와 `--dangerously-skip-permissions`는 훅·게이트가 비활성화되므로 사용하지 않으며, `stdin`은 시작 직후 닫는다.
- **경로·브랜치 경계 (`WorktreeManager`)**: 태스크 ID는 `[A-Za-z0-9][A-Za-z0-9_-]*`만 허용해 경로 조작을 차단한다. 워크트리는 저장소 바깥 형제 디렉터리 `../<repo>-wt/<taskId>`와 `task/<taskId>` 브랜치로 생성하며, 제거 시 `--force`를 쓰지 않아 미커밋 변경이 남으면 보존한다.
- **불변 원칙 정본**: 권한 모드·프로세스 경계·회수 정책·브랜치 착수 기준의 전체 근거는 [`design/1-제안서/02-원칙.md`](../design/1-제안서/02-원칙.md)에 있다.

---

## 3. 단발 실행 생명주기와 판정 기준

`RunCommand.execute(taskId)`는 아래 순서로 태스크 1건을 실행하며 `main` 작업 트리의 카드는 수정하지 않는다.

1. **실행 가능 판정 (`notRunnableReason`)**: 대상 저장소 `HEAD`가 `main`인지, 카드 상태가 `To Do`인지, 직접 의존 태스크가 모두 `Done`인지, 로컬(`refs/heads/task/<id>`)·원격(`refs/remotes/*/task/<id>`) 미병합 브랜치가 없는지(`git cherry main <ref>`)를 확인한다. 조건 미충족 시 워크트리와 프로세스를 만들지 않고 종료 코드 `3`을 반환한다.
2. **격리 워크트리 생성**: `WorktreeManager.create(taskId)`로 `../<repo>-wt/<taskId>`와 `task/<taskId>` 브랜치를 생성한다.
3. **세션 등록·스폰·대기**: `SessionRegistry.admit(taskId, "Implementer")`로 공정 `Semaphore`(기본 용량 `1`, 같은 `taskId` 중복 거부) 허가를 획득한 뒤 `AgentSpawner.start`로 에이전트를 스폰하고, `attach`로 `ProcessHandle`을 등록해 가상 스레드(Virtual Thread)로 `stdout`·`stderr`를 동시 소비하며 제한 시간까지 대기한다.
4. **멱등 회수 (`finally`)**: 정상 종료·예외·타임아웃 모두 `finally`에서 `SessionRegistry.retire`를 호출한다. 부모 종료 전 자손 목록(`descendants()`)을 스냅샷해 `SIGTERM` → `500ms` 유예 → `SIGKILL` 순으로 종료하고, 레지스트리 제거가 성공한 호출에서만 허가를 반납한다.
5. **브랜치 상태 판정 (`verdict`)**: 워크트리의 카드와 `git rev-list --count main..task/<taskId>` 커밋 수로 판정한다(에이전트 종료 코드는 출력만 하고 판정 근거로 쓰지 않는다).
   - 카드가 `To Do` 그대로면 **`착수 안 됨`**(종료 코드 `1`, 워크트리 보존).
   - 카드가 `Done`이고 수용 기준(Acceptance Criteria)이 모두 체크됐으며 커밋 수 ≥ 수용 기준 수면 **`성공`**(종료 코드 `0`, 워크트리 제거·브랜치 유지).
   - 그 밖의 상태는 **`실패`**(종료 코드 `1`, 워크트리 보존).

---

## 4. 빌드 · 테스트 · 샌드박스 검증

```bash
# 1. 구현 완료 단위 테스트 + JaCoCo 줄·분기 100% 커버리지 게이트
./gradlew check

# 2. 단위 테스트 + JaCoCo XML/HTML 리포트 + 커버리지 검증 (.claude-code-agile-hooks coverageCommand)
./gradlew test jacocoTestReport jacocoTestCoverageVerification

# 3. 미구현 시그니처 스텁(@Tag("pending")) 테스트만 분리 실행
./gradlew pendingTest

# 4. 로컬 실행 배포판 생성 (~/githubs/bin/agent-orchestrator 링크 대상)
./gradlew installDist

# 5. 일회용 샌드박스 저장소(SB-1 카드) 생성 후 수동 계획 승인 서명 및 단발 실행
sh scripts/make-sandbox.sh ~/githubs-work/ao-sandbox
cd ~/githubs-work/ao-sandbox && git commit --allow-empty -S -m "Plan-Approved: SB-1"
agent-orchestrator run SB-1
```

- **커버리지 게이트 (`build.gradle.kts`)**: `JaCoCo 0.8.16`으로 구현 완료 클래스의 `LINE`·`BRANCH` 커버리지 `1.0`(`100%`) 미달 시 빌드를 실패시킨다. `pendingStubClasses` 7개 항목은 본문이 `UnsupportedOperationException("pending: DRAFT-n")`인 미구현 스텁만 등록되며 `CoverageBuildConfigTest`가 이를 기계 검증한다.
- **커밋 게이트 (`.claude-code-agile-hooks.json`)**: `testCommand`(`./gradlew test`), `testFirst`(`src/main/java/**` · `src/test/java/**`), `coverageCommand`로 로컬 품질 게이트를 강제한다.
