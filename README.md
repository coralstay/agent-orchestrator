# agent-orchestrator

[coralstay-software-factory](https://github.com/coralstay/coralstay-software-factory) (Sigkill Foundry) 설계에서 **역할형 코딩 에이전트(Implementer · Reviewer · Verifier · Logger)를 독립 프로세스로 스폰·감시·회수하는 `Java 25` 기반 자바 가상 머신(Java Virtual Machine) 오케스트레이터**입니다.

태스크 카드(`backlog.md` 계층)를 읽어 작업 공간(`workspace`)과 할당 정책(`policy`)을 결정한 뒤, `orchestrator run <taskId>` 명령줄 인터페이스로 역할별 에이전트 세션을 격리 프로세스로 실행하고 종료 시 회수합니다. 모든 구현 완료 클래스에 대해 `JaCoCo` 줄·분기 커버리지 `100%` 게이트를 강제하며, 아직 구현되지 않은 항목은 `@Tag("pending")`으로 분리 관리합니다.

---

## 시스템 아키텍처

```mermaid
flowchart LR
    CLI["CLI 진입점<br/>Main · RunCommand<br/>orchestrator run <taskId>"] --> Card["backlog · card<br/>태스크 카드·토큰 예산 파싱"]
    Card --> Policy["policy · workspace<br/>할당 정책 · 격리 작업 공간"]
    Policy --> Spawn["spawn · agent<br/>역할형 에이전트 프로세스 스폰·회수"]
    Spawn --> Reg["registry<br/>실행 결과 · 상태 기록"]
```

---

## 확정 기술 스택

| 영역 | 구성 |
| :--- | :--- |
| **런타임 · 빌드** | `Java 25` (Gradle Toolchain), `Gradle` (`Kotlin` 빌드 스크립트, [`build.gradle.kts`](build.gradle.kts)) |
| **테스트 · 커버리지** | `JUnit 5.13.4` (`@Tag("pending")` 분리 실행), `JaCoCo 0.8.16` (구현 클래스 `LINE` · `BRANCH` `1.0` 100% 커버리지 강제 게이트) |
| **상위 설계 연동** | [`coralstay/coralstay-software-factory`](https://github.com/coralstay/coralstay-software-factory) · [`design/README.md`](design/README.md) |

---

## 저장소 구조

```text
agent-orchestrator/
├── build.gradle.kts                             # Java 25 · JUnit 5 · JaCoCo 100% 게이트 · pendingTest 정의
├── src/main/java/com/coralstay/orchestrator/
│   ├── Main.java                                # CLI 진입점
│   ├── RunCommand.java                          # orchestrator run <taskId> 실행 조정기
│   ├── agent/                                   # 에이전트 실행기 추상화 및 Claude Code 러너
│   ├── backlog/                                 # backlog.md 계층 연동
│   ├── card/                                    # 태스크 카드·토큰 예산 모델
│   ├── policy/                                  # 모델·역할 할당 정책
│   ├── registry/                                # 실행 레지스트리
│   ├── spawn/                                   # 외부 프로세스 스폰 및 회수
│   └── workspace/                               # 태스크별 격리 워크스페이스 관리
├── src/test/                                    # 단위 테스트 및 리소스 픽스처
├── design/                                      # 제안서 · 요구사항 · 아키텍처 · 구현 계획 · 결과 보고서
└── docs/docsync/                                # docsync 사실 원장 및 증거 매니페스트
```

---

## 빠른 시작

```bash
# 구현 완료 테스트 + JaCoCo 줄·분기 100% 커버리지 검증
./gradlew check

# 구현 완료 테스트만 단독 실행 (@Tag("pending") 제외)
./gradlew test

# 미구현 예정(@Tag("pending")) 테스트만 분리 실행
./gradlew pendingTest

# 태스크 단위 실행
orchestrator run <taskId>
```

---

## 라이선스

[GNU AGPL-3.0-only](./LICENSE) — 저장소 전체에 적용된다(전문: [`LICENSE`](./LICENSE), [GNU AGPL-3.0 원문](https://www.gnu.org/licenses/agpl-3.0.html)). 네트워크 서비스 제공이나 상용 사용 시에도
AGPL 조건에 따라 수정 소스를 공개해야 한다.

- 상용 라이선스 — 저작권자가 단독이므로 듀얼 라이선스가 가능하다. AGPL 조건(네트워크
  서비스 제공 시 수정 소스 공개)이 맞지 않는 상용 사용은 별도 협의한다.
  문의: 이 저장소의 GitHub Issue.
- 기여 — 듀얼 라이선스 유지를 위해, 기여자는 자신의 기여를 AGPL-3.0-only와 상용 라이선스 양쪽으로
  배포할 권리를 저작권자에게 허여하는 데 동의한 것으로 본다.
