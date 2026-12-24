---
title: agent-orchestrator 기술 스택 — 01. Java 25 코어 · Gradle · Git Worktree 격리 · Backlog.md 연동
description: 'Java 25 JVM 툴체인, Gradle Kotlin DSL, Git Worktree 프로세스 경계 격리 및 Backlog.md 태스크 카드 어댑터, POSIX 샌드박스 스크립트'
authors: [coralstay, ai-antigravity]
license: AGPL-3.0-only
status: draft
created_date: '2026-12-24'
updated_date: '2026-12-24'
---
<!--
[왜] 01. Java 25 코어 · Gradle · Git Worktree 격리 · Backlog.md 연동 영역의 기술 근거·코드·공식 문서 참조를 고정한다.
[동작] docs/tech-stack/catalog.json에서 영역별 기술 카드를 렌더링한다.
[확인] python3 scripts/generate_tech_stack_docs.py --check 실행으로 1:1 일치를 검증한다.
[한계] 외부 문서 URL 도달 가능성은 오프라인 --check 범위 밖이다.
-->

# 01. Java 25 코어 · Gradle · Git Worktree 격리 · Backlog.md 연동

> 상위 허브: [agent-orchestrator 기술 스택 추적 허브](README.md) · 단일 정본: [`catalog.json`](catalog.json)

Java 25 JVM 툴체인, Gradle Kotlin DSL, Git Worktree 프로세스 경계 격리 및 Backlog.md 태스크 카드 어댑터, POSIX 샌드박스 스크립트

---

## Java 25 (JVM Toolchain) (`Java 25 (UTF-8 stdout/stderr)`)

- **분류**: 오케스트레이터 런타임 언어
- **역할**: 역할형 코딩 에이전트 프로세스 생성·회수, 상태 전이 및 JSON 봉투 CLI를 Java 25 강타입 모듈로 구현
- **공식 문서 루트**: [https://docs.oracle.com/en/java/javase/25/](https://docs.oracle.com/en/java/javase/25/)
- **오픈소스 · 표준 저장소**: [https://github.com/openjdk/jdk25u](https://github.com/openjdk/jdk25u) (`jdk-25+36`)

### 1. 우리 코드 적용 지점

| 경로 | 적용 내용 |
| :--- | :--- |
| [`build.gradle.kts`](../../build.gradle.kts) | JavaLanguageVersion.of(25) 툴체인 및 UTF-8 기본 JVM 인자 고정 |
| [`src/main/java/com/coralstay/orchestrator/Main.java`](../../src/main/java/com/coralstay/orchestrator/Main.java) | 오케스트레이터 CLI 메인 진입점 |
| [`src/main/java/com/coralstay/orchestrator/RunCommand.java`](../../src/main/java/com/coralstay/orchestrator/RunCommand.java) | 태스크 실행·세션 격리 명령 구현 |

### 2. 공식 문서 세부 절 · 동작 원리

| 주제 | 공식 문서 | 동작 원리 |
| :--- | :--- | :--- |
| Java SE 25 ProcessBuilder & Concurrency | [링크](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/lang/ProcessBuilder.html) | 하위 에이전트 프로세스를 OS 경계에서 생성·격리·회수 |

---

## Gradle (Kotlin DSL · Application Plugin) (`Gradle Wrapper · application · jacoco`)

- **분류**: 빌드 · 배포 패키징
- **역할**: ./gradlew installDist 배포판 생성, pendingTest 분리 실행 및 JaCoCo 커버리지 검증 자동화
- **공식 문서 루트**: [https://docs.gradle.org/current/userguide/application_plugin.html](https://docs.gradle.org/current/userguide/application_plugin.html)
- **오픈소스 · 표준 저장소**: [https://github.com/gradle/gradle](https://github.com/gradle/gradle) (`v8.12.0`)

### 1. 우리 코드 적용 지점

| 경로 | 적용 내용 |
| :--- | :--- |
| [`build.gradle.kts`](../../build.gradle.kts) | application·jacoco 플러그인 및 test/pendingTest 태스크 구성 |
| [`settings.gradle.kts`](../../settings.gradle.kts) | 프로젝트 루트 설정 |
| [`gradlew`](../../gradlew) | 재현 가능한 Gradle 래퍼 |

### 2. 공식 문서 세부 절 · 동작 원리

| 주제 | 공식 문서 | 동작 원리 |
| :--- | :--- | :--- |
| Gradle Application Plugin | [링크](https://docs.gradle.org/current/userguide/application_plugin.html) | installDist로 ~/githubs/bin 연동용 실행 배포본 자동 생성 |

---

## Git Worktree Isolation & Backlog.md Card Adapter (`Git Worktree · Backlog.md CLI`)

- **분류**: 작업 공간 격리 · 태스크 카드 연동
- **역할**: 태스크 카드 단위로 독립 git worktree를 할당해 에이전트 간 문맥 오염과 파일 충돌을 차단
- **공식 문서 루트**: [https://git-scm.com/docs/git-worktree](https://git-scm.com/docs/git-worktree)
- **오픈소스 · 표준 저장소**: [https://github.com/coralstay/Backlog.md](https://github.com/coralstay/Backlog.md) (`2026-12`)

### 1. 우리 코드 적용 지점

| 경로 | 적용 내용 |
| :--- | :--- |
| [`src/main/java/com/coralstay/orchestrator/agent/AgentRunner.java`](../../src/main/java/com/coralstay/orchestrator/agent/AgentRunner.java) | 격리 작업 공간에서 에이전트 프로세스 실행 인터페이스 |
| [`src/main/java/com/coralstay/orchestrator/backlog/BacklogClient.java`](../../src/main/java/com/coralstay/orchestrator/backlog/BacklogClient.java) | Backlog.md 태스크 카드 조회·상태 갱신 어댑터 |
| [`docs/GUIDE.md`](../../docs/GUIDE.md) | run/plan CLI 계약 및 실행 생명주기 정본 |

### 2. 공식 문서 세부 절 · 동작 원리

| 주제 | 공식 문서 | 동작 원리 |
| :--- | :--- | :--- |
| git-worktree(1) | [링크](https://git-scm.com/docs/git-worktree) | 단일 객체 저장소를 공유하며 작업 단위별 독립 작업 트리 분리 |

---

## POSIX Shell Sandbox Harness (`POSIX sh (make-sandbox.sh)`)

- **분류**: 일회용 샌드박스 검증
- **역할**: 실제 저장소를 오염시키지 않고 오케스트레이터 실행 흐름을 재현하는 일회용 테스트 샌드박스 구성
- **공식 문서 루트**: [https://pubs.opengroup.org/onlinepubs/9799919799/](https://pubs.opengroup.org/onlinepubs/9799919799/)
- **소스 공개 경계**: `standard` (공식 표준·규격 또는 플랫폼 내장 — 공식 문서 참조)

### 1. 우리 코드 적용 지점

| 경로 | 적용 내용 |
| :--- | :--- |
| [`scripts/make-sandbox.sh`](../../scripts/make-sandbox.sh) | 일회용 Git/Backlog 샌드박스 생성 스크립트 |

### 2. 공식 문서 세부 절 · 동작 원리

| 주제 | 공식 문서 | 동작 원리 |
| :--- | :--- | :--- |
| POSIX Shell Command Language | [링크](https://pubs.opengroup.org/onlinepubs/9799919799/utilities/V3_chap02.html) | 이식성 있는 일회용 테스트 저장소 구성 |
