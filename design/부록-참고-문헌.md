---
title: 부록-참고-문헌
description: 인용하는 외부 문헌과 검증 상태
authors: [coralstay]
license: AGPL-3.0-only
status: draft
created_date: '2026-11-06'
updated_date: '2026-11-29'
---
# 부록 참고 문헌

> 작성 중 — 15편 등록(AO-34 · AO-35). 읽기 노트는 논문별 카드로 쓴다.

이 문서가 인용하는 외부 문헌과 검증 상태.
원문은 저장소에 넣지 않는다(최상위 design/참고-노트 저작권 규칙). 작업용 원문은 로컬 `references/`(`.git/info/exclude`, 색인 `references/README.md`)에 이 표와 같은 15편만 둔다.

## 담을 내용

- [ ] Claude Code 헤드리스 모드 · 권한 모드 · `--output-format json` 문서
- [ ] backlog.md CLI 문서와 upstream issue(#918 · #229)
- [ ] JDK `ProcessHandle` · virtual thread 문서
- [ ] 최상위 부록 참고 문헌에서 이어받는 항목

## 이 저장소의 문헌

번호는 이 저장소 안 번호다(최상위 번호와 별개). 검증 상태는 모두 "서지 확인(arXiv), 읽기 노트 없음"이다. 연결 열은 근거가 아니라 "읽을 때 대볼 곳"이다. 고른 기준은 1.01 무엇을 하는가 · 1.02 원칙(프로세스 격리 · kill 회수 · 태스크별 worktree · 종료 코드 판정 · 모델 · 토큰 정책)에 가까운가다.

### 유저가 필요하다고 정한 것

| 번호 | 문헌 | 이 저장소와의 연결 |
| --- | --- | --- |
| [54] | Yubin Kim et al., "Towards a Science of Scaling Agent Systems", [arXiv:2512.08296](https://arxiv.org/abs/2512.08296) v3 | 아래 이어받은 항목 [54] 와 같은 문헌(김유빈님 논문). 에이전트 구조별 한계 — 태스크 하나 = 에이전트 하나(decision-7) |
| [R1] | Junda He et al., "LLM-Based Multi-Agent Systems for Software Engineering: Literature Review, Vision and the Road Ahead", [arXiv:2404.04834](https://arxiv.org/abs/2404.04834) (ACM TOSEM) | 다중 에이전트 SE 시스템 문헌 조사 — 이 저장소가 놓인 자리를 보는 지도 |

### 만들 때 참고

| 번호 | 문헌 | 이 저장소와의 연결 |
| --- | --- | --- |
| [R2] | Mei et al., "AIOS: LLM Agent Operating System", [arXiv:2403.16971](https://arxiv.org/abs/2403.16971) (COLM 2025) | 에이전트를 OS 프로세스처럼 스케줄 · 자원 제한 · 회수 — `AgentSpawner` · `SessionRegistry` · 동시성 `Semaphore` · kill 회수(원칙 P1 · 최상위 P3) |
| [R3] | Wang et al., "The OpenHands Software Agent SDK", [arXiv:2511.03690](https://arxiv.org/abs/2511.03690) | 운영용 에이전트 실행부 구성 — `AgentRunner` 포트와 `ClaudeCodeRunner` 경계(decision-7) |
| [R4] | Fourney et al., "Magentic-One: A Generalist Multi-Agent System for Solving Complex Tasks", [arXiv:2411.04468](https://arxiv.org/abs/2411.04468) | 오케스트레이터 루프와 작업 · 진행 기록 — run 흐름 배선 · `runs.jsonl`(AO-7) |

### 가까운 문헌

| 번호 | 문헌 | 이 저장소와의 연결 |
| --- | --- | --- |
| [R5] | Lei Hua, "Beyond the Agent Harness: Boundary Criteria for Software-Factory Orchestration", [arXiv:2611.06946](https://arxiv.org/abs/2611.06946) | 실행 하나를 넘는 장치 = factory 층 — 오케스트레이터 범위(1.03) |
| [R6] | Huang et al., "Proof-or-Stop: Don't Trust the Agent, Trust the Evidence", [arXiv:2607.14890](https://arxiv.org/abs/2607.14890) | 증거로만 상태 전이 — 판정은 종료 코드 · 브랜치 상태(원칙 P4, 최상위 P5) |
| [R7] | Yan et al., "Harness-of-Harness: Multi-Day Autonomous Software Development with Continual Improvement", [arXiv:2609.01481](https://arxiv.org/abs/2609.01481) | 여러 실행에 걸친 상태 인계 — 단발 run 다음의 감시 루프(원칙 P10) |
| [R8] | Geng, Neubig, "Effective Strategies for Asynchronous Software Engineering Agents", [arXiv:2603.21489](https://arxiv.org/abs/2603.21489) | 브랜치별 작업 후 병합 — 태스크별 worktree(원칙 P9, AO-3) |
| [R9] | Naryeong Kim, Shin Yoo, "Atropos: Improving Cost-Benefit Trade-off of LLM-based Agents", [arXiv:2604.15075](https://arxiv.org/abs/2604.15075) | 조기 종료 · 모델 교체 — `AllocationPolicy`(DRAFT-4) · 실행 중 감시(DRAFT-8) |
| [R10] | Zhao et al., "Harnessing LLMs as Agents: What Does It Cost?", [arXiv:2610.02488](https://arxiv.org/abs/2610.02488) | 실행 틀 자원을 비용으로 셈 — Token Budget(decision-6, DRAFT-6) |
| [R11] | Chen, Zaharia, Zou, "FrugalGPT: How to Use Large Language Models While Reducing Cost and Improving Performance", [arXiv:2305.05176](https://arxiv.org/abs/2305.05176) | 비용에 따라 모델을 단계적으로 고름 — `AllocationPolicy`(decision-12) |
| [R12] | Yang et al., "SWE-agent: Agent-Computer Interfaces Enable Automated Software Engineering", [arXiv:2405.15793](https://arxiv.org/abs/2405.15793) (NeurIPS 2024) | 에이전트가 쓰는 도구 · 인터페이스 제한 — 실행 방식(원칙 P8) |
| [R13] | Wang et al., "OpenHands: An Open Platform for AI Software Developers as Generalist Agents", [arXiv:2407.16741](https://arxiv.org/abs/2407.16741) (ICLR 2025) | 샌드박스 실행 · 에이전트 위임 — 격리 실행 |
| [R14] | Cemri et al., "Why Do Multi-Agent LLM Systems Fail?", [arXiv:2503.13657](https://arxiv.org/abs/2503.13657) | 다중 에이전트 실패 분류 — 회수 · 실패 사유 기록(1.04 리스크) |

## 이어받은 항목

| 최상위 번호 | 문헌 | 이 저장소와의 연결 |
| --- | --- | --- |
| [54] | Kim et al., "Towards a Science of Scaling Agent Systems", arXiv:2512.08296 v3 — [최상위 노트](https://github.com/coralstay/coralstay-software-factory/blob/main/design/참고-노트/54-2512.08296.md) | 소프트웨어 공학 벤치마크에서 다중 에이전트가 단일보다 낮고(§4.2), 중앙형 오케스트레이터가 오류 증폭을 억제한다(§1). AO-33의 "태스크 하나 = 에이전트 하나, 판정은 오케스트레이터(decision-7)"와 같은 방향이고, 병렬화는 한 태스크를 쪼개지 않고 서로 독립인 태스크 사이(`SessionRegistry` 동시 실행 수)에서 한다. 과제 성공률을 잰 연구라 판정 독립성의 근거로는 쓰지 않는다 |

## 원천

- decision-6 · decision-7
- `AgentSpawner` javadoc
- 최상위 부록 참고 문헌
