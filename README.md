# agent-orchestrator

- **소개**: [coralstay-software-factory](https://github.com/coralstay/coralstay-software-factory) (Sigkill Foundry) 설계에서 태스크 카드(`backlog.md`)를 읽어 격리 `git worktree`와 역할형 코딩 에이전트(`Implementer` · `Reviewer` · `Verifier` · `Logger`)를 독립 프로세스로 스폰·감시·회수하는 `Java 25` 기반 자바 가상 머신(Java Virtual Machine) 명령줄 오케스트레이터입니다.
- **실측 · 특징**: 외부 런타임 의존성 `0건`(`Java 25` 가상 스레드·`ProcessHandle`·공정 `Semaphore`), 구현 완료 클래스 `JaCoCo 0.8.16` 줄·분기 커버리지 `100%` 강제 게이트(`@Tag("pending")` 미구현 스텁 분리), `SIGTERM` → `500ms` 유예 → `SIGKILL` 자손 포함 회수 및 `main` 카드 무변경·브랜치 상태 판정.
- **설치 · CLI**: `./gradlew installDist` (`~/githubs/bin/agent-orchestrator`) · `agent-orchestrator run <taskId>` · `plan [--json|--format text|json] [--from-stdin|<taskId>...]` · [실행 · 명령줄 인터페이스 가이드 (`docs/GUIDE.md`)](docs/GUIDE.md)
- **설계 · 운영 문서**: [시스템 구성 (`design/3-아키텍처-설계서/01-시스템-구성.md`)](design/3-아키텍처-설계서/01-시스템-구성.md) · [명령줄 인터페이스 계약 · 실행 가이드 (`docs/GUIDE.md`)](docs/GUIDE.md) · [원칙 · 보안 경계 (`design/1-제안서/02-원칙.md`)](design/1-제안서/02-원칙.md) · [전체 설계 문서 색인 (`design/README.md`)](design/README.md) · [기술 스택 7종 추적 허브](docs/tech-stack/README.md)
- **실측 · 근거**: [표준 검증 리포트 (`docs/docsync/VERIFICATION.md`)](docs/docsync/VERIFICATION.md) · [참고 문헌 15편 (`design/부록-참고-문헌.md`)](design/부록-참고-문헌.md)

---

## 1. 핵심 구조

```mermaid
flowchart LR
    CLI["명령줄 진입점<br/>Main · RunCommand<br/>run {taskId} · plan"] --> Card["backlog · card<br/>태스크 카드·토큰 예산 파싱"]
    Card --> Policy["policy · workspace<br/>할당 정책 · 격리 git worktree"]
    Policy --> Spawn["spawn · agent<br/>역할형 에이전트 프로세스 스폰·회수"]
    Spawn --> Reg["registry<br/>세션 추적 · Semaphore · 상태 기록"]
```

| 영역 | 구성 |
| :--- | :--- |
| **런타임 · 빌드** | `Java 25` (Gradle Toolchain, 외부 런타임 의존성 없음), `Gradle` (`Kotlin` 빌드 스크립트, [`build.gradle.kts`](build.gradle.kts)) |
| **격리 · 프로세스 회수** | 태스크별 형제 `git worktree`(`../<repo>-wt/<id>`, `task/<id>`), 공정 `Semaphore`(기본 `1`), `SIGTERM` → `500ms` → `SIGKILL` 자손 포함 회수 |
| **테스트 · 커버리지** | `JUnit 5.13.4` (`@Tag("pending")` 분리 실행), `JaCoCo 0.8.16` (구현 클래스 `LINE` · `BRANCH` `1.0` `100%` 커버리지 강제 게이트) |
| **로컬 게이트 · 문서** | `.claude-code-agile-hooks.json`(`testCommand` · `testFirst` · `coverageCommand`), `docsync v2`, `source-header` |
| **상위 설계 연동** | [`coralstay/coralstay-software-factory`](https://github.com/coralstay/coralstay-software-factory) · [`design/README.md`](design/README.md) |

---

## 2. 저장소 구조

```text
agent-orchestrator/
├── build.gradle.kts                             # Java 25 · JUnit 5 · JaCoCo 100% 게이트 · pendingTest 정의
├── src/main/java/com/coralstay/orchestrator/
│   ├── Main.java                                # CLI 진입점 (run · plan · --help · --version)
│   ├── RunCommand.java                          # run <taskId> 단발 실행 조정기 및 브랜치 판정
│   ├── agent/                                   # 에이전트 실행 포트 추상화 및 Claude Code 러너 (pending 스텁)
│   ├── backlog/                                 # backlog.md CLI 연동 및 미병합 브랜치 실행 가능 판정
│   ├── card/                                    # 태스크 카드·토큰 예산 포트 모델 (pending 스텁)
│   ├── policy/                                  # 모델·역할 할당 정책 포트 (pending 스텁)
│   ├── registry/                                # 생존 세션 레지스트리 및 공정 Semaphore 동시성 제어
│   ├── spawn/                                   # claude -p 헤드리스 스폰 및 자손 포함 회수
│   └── workspace/                               # 태스크별 격리 git worktree(task/<id>) 관리
├── src/test/                                    # 단위·경계·구조·커버리지 설정·샌드박스 테스트 및 픽스처
├── scripts/make-sandbox.sh                      # 실제 1회 실행 검증용 일회용 샌드박스(SB-1) 생성 스크립트
├── design/                                      # 제안서 · 요구사항 · 아키텍처 · 구현 계획 · 결과 보고서 · 참고 문헌
└── docs/                                        # GUIDE.md(CLI·실행 가이드) · docsync/(사실 원장·증거·검증 리포트)
```

---

## 3. 빠른 시작

```bash
# 구현 완료 테스트 + JaCoCo 줄·분기 100% 커버리지 검증
./gradlew check

# 구현 완료 테스트만 단독 실행 (@Tag("pending") 제외)
./gradlew test

# 미구현 예정(@Tag("pending")) 테스트만 분리 실행
./gradlew pendingTest

# 로컬 CLI 배포판 생성 (~/githubs/bin/agent-orchestrator 링크 대상)
./gradlew installDist

# 태스크 단위 단발 실행 및 파이프 실행 계획(JSON) 출력
agent-orchestrator run <taskId>
agent-orchestrator plan --json <taskId>
```

---

## 4. 문서 지도

| 문서 | 경로 | 내용 |
| :--- | :--- | :--- |
| **실행 · 명령줄 인터페이스 가이드** | [`docs/GUIDE.md`](docs/GUIDE.md) | `run`·`plan` 명령 계약, 종료 코드, `JSON` 봉투, 환경 변수, 실행 생명주기, 샌드박스 검증 |
| **시스템 구성 (아키텍처)** | [`design/3-아키텍처-설계서/01-시스템-구성.md`](design/3-아키텍처-설계서/01-시스템-구성.md) | 패키지 지도·의존성 다이어그램·동시성 모델·상위 Sigkill Foundry 대응표 |
| **원칙 · 보안 경계** | [`design/1-제안서/02-원칙.md`](design/1-제안서/02-원칙.md) | 프로세스 격리, `--bare`·`git push` 금지, `main` 카드 무변경 등 불변 원칙 `P1`~`P10` |
| **배경과 문제** | [`design/1-제안서/01-배경과-문제.md`](design/1-제안서/01-배경과-문제.md) | Sigkill Foundry 계층 내 역할, 실행 순서 7단계, 의도적 제외 범위 |
| **전체 설계 문서 색인** | [`design/README.md`](design/README.md) | 스펙 주도 개발(Specification-Driven Development) 5부 설계 문서 및 [`00-문서-정보.md`](design/00-문서-정보.md) 목차 |
| **표준 검증 리포트** | [`docs/docsync/VERIFICATION.md`](docs/docsync/VERIFICATION.md) | `docsync v2` 기반 사실 원장(`facts.v1.json`) 및 문서일치 검증 요약 |
| **참고 문헌 15편** | [`design/부록-참고-문헌.md`](design/부록-참고-문헌.md) | `AIOS`·`OpenHands`·`Magentic-One`·`Proof-or-Stop` 등 15편 서지 및 컴포넌트 연결 |
| **기술 스택 추적 허브** | [`docs/tech-stack/README.md`](docs/tech-stack/README.md) | 7종 기술 스택·공식 문서·표준/오픈소스 추적 지도 |

---

## 5. 적용 경계 및 라이선스

- **적용 경계**: 현재 구현은 단발 실행(`run <taskId>`)·파이프 계획(`plan`)과 `Claude Code` 헤드리스 실행(`Implementer` 단독, 기본 동시성 `1`)에 집중하며, `agent`·`card`·`policy` 포트는 `@Tag("pending")` 시그니처 스텁으로 분리되어 있습니다. 에이전트 내부 규율 강제(`claude-code-agile-hooks`), 코드 커밋, 토큰 계량, 상시 보드 감시 루프는 의도적으로 제외하며, 원격 지속적 통합 워크플로(`.github/workflows`) 없이 로컬 `Gradle`·`JaCoCo`·훅 게이트로 검증합니다.
- **라이선스**: [GNU AGPL-3.0-only](./LICENSE) — 저장소 전체에 적용된다(전문: [`LICENSE`](./LICENSE), [GNU AGPL-3.0 원문](https://www.gnu.org/licenses/agpl-3.0.html)). 네트워크 서비스 제공이나 상용 사용 시에도 `AGPL` 조건에 따라 수정 소스를 공개해야 한다.
  - **상용 라이선스**: 저작권자가 단독이므로 듀얼 라이선스가 가능하다. `AGPL` 조건(네트워크 서비스 제공 시 수정 소스 공개)이 맞지 않는 상용 사용은 별도 협의한다. 문의: 이 저장소의 GitHub Issue.
  - **기여**: 듀얼 라이선스 유지를 위해, 기여자는 자신의 기여를 `AGPL-3.0-only`와 상용 라이선스 양쪽으로 배포할 권리를 저작권자에게 허여하는 데 동의한 것으로 본다.
