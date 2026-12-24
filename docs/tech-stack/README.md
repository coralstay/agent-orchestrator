---
title: agent-orchestrator 기술 스택 · 공식 문서 · 표준·오픈소스 추적 허브
description: 'agent-orchestrator의 Java 25 프로세스 격리 오케스트레이터, Gradle Kotlin DSL, Git Worktree·Backlog.md 연동, JUnit 5·JaCoCo 0.8.16 및 거버넌스 전 기술 스택 추적 지도'
authors: [coralstay, ai-antigravity]
license: AGPL-3.0-only
status: draft
created_date: '2026-12-24'
updated_date: '2026-12-24'
---
<!--
[왜] agent-orchestrator 기술 스택을 코드·공식 문서·표준/오픈소스로 1:1 추적한다.
[동작] catalog.json에서 영역별 문서와 전체 기술 표를 결정론적으로 렌더링한다.
[확인] python3 scripts/generate_tech_stack_docs.py --check 및 python3 -m unittest scripts/test_tech_stack_docs.py -v 실행으로 검증한다.
[한계] 오프라인 정합성만 검증하며 외부 URL 응답 코드는 별도 점검 대상이다.
-->

# agent-orchestrator 기술 스택 · 공식 문서 · 표준·오픈소스 추적 허브

이 디렉터리는 `agent-orchestrator` 저장소에 적용된 전체 기술 스택을 **우리 코드 → 공식 문서 루트 → 공식 문서 세부 절 → 표준·오픈소스 고정 참조** 4단계로 추적하는 단일 정본 허브입니다.

- **단일 정본 데이터**: [`catalog.json`](catalog.json) (총 **7종 기술** · 공식 문서 세부 절 **7건** · 표준/오픈소스 고정 참조 **1건**)
- **자동 무결성 검증**: `python3 scripts/generate_tech_stack_docs.py --check` (로컬 경로 실존 · 움직이는 브랜치 금지 · 워크플로 커버리지 · 마크다운 일치)
- **연계 문서**: [실행 · CLI 가이드 (docs/GUIDE.md)](../GUIDE.md)
- **연계 문서**: [시스템 구성 아키텍처](../../design/3-아키텍처-설계서/01-시스템-구성.md)
- **연계 문서**: [설계 원칙 (02-원칙.md)](../../design/1-제안서/02-원칙.md)
- **연계 문서**: [표준 검증 리포트 (VERIFICATION.md)](../docsync/VERIFICATION.md)

---

## 1. 영역별 상세 추적 문서

| 영역 문서 | 포함 기술 수 | 다루는 범위 |
| :--- | ---: | :--- |
| [01. Java 25 코어 · Gradle · Git Worktree 격리 · Backlog.md 연동](01-java-core-and-isolation.md) | 4 | Java 25 JVM 툴체인, Gradle Kotlin DSL, Git Worktree 프로세스 경계 격리 및 Backlog.md 태스크 카드 어댑터, POSIX 샌드박스 스크립트 |
| [02. JUnit 5 · JaCoCo 0.8.16 · 문서 일관성 · 훅 거버넌스](02-testing-and-governance.md) | 3 | JUnit Jupiter 5.13.4(@Tag pending 분리), JaCoCo 0.8.16 Java 25 커버리지 게이트, docsync v2·source-header·agile-hooks 계층 |

---

## 2. 전체 기술 스택 한눈에 보기

| 영역 | 기술 | 버전 / 고정 기준 | 역할 요약 | 공식 문서 | 상세 추적 카드 |
| :--- | :--- | :--- | :--- | :--- | :--- |
| 01. Java 25 코어 · Gradle · Git Worktree 격리 · Backlog.md 연동 | **Java 25 (JVM Toolchain)** | `Java 25 (UTF-8 stdout/stderr)` | 역할형 코딩 에이전트 프로세스 생성·회수, 상태 전이 및 JSON 봉투 CLI를 Java 25 강타입 모듈로 구현 | [공식 문서](https://docs.oracle.com/en/java/javase/25/) | [상세 추적](01-java-core-and-isolation.md#java-25-jvm-toolchain-java-25-utf-8-stdoutstderr) |
| 01. Java 25 코어 · Gradle · Git Worktree 격리 · Backlog.md 연동 | **Gradle (Kotlin DSL · Application Plugin)** | `Gradle Wrapper · application · jacoco` | ./gradlew installDist 배포판 생성, pendingTest 분리 실행 및 JaCoCo 커버리지 검증 자동화 | [공식 문서](https://docs.gradle.org/current/userguide/application_plugin.html) | [상세 추적](01-java-core-and-isolation.md#gradle-kotlin-dsl--application-plugin-gradle-wrapper--application--jacoco) |
| 01. Java 25 코어 · Gradle · Git Worktree 격리 · Backlog.md 연동 | **Git Worktree Isolation & Backlog.md Card Adapter** | `Git Worktree · Backlog.md CLI` | 태스크 카드 단위로 독립 git worktree를 할당해 에이전트 간 문맥 오염과 파일 충돌을 차단 | [공식 문서](https://git-scm.com/docs/git-worktree) | [상세 추적](01-java-core-and-isolation.md#git-worktree-isolation--backlogmd-card-adapter-git-worktree--backlogmd-cli) |
| 01. Java 25 코어 · Gradle · Git Worktree 격리 · Backlog.md 연동 | **POSIX Shell Sandbox Harness** | `POSIX sh (make-sandbox.sh)` | 실제 저장소를 오염시키지 않고 오케스트레이터 실행 흐름을 재현하는 일회용 테스트 샌드박스 구성 | [공식 문서](https://pubs.opengroup.org/onlinepubs/9799919799/) | [상세 추적](01-java-core-and-isolation.md#posix-shell-sandbox-harness-posix-sh-make-sandboxsh) |
| 02. JUnit 5 · JaCoCo 0.8.16 · 문서 일관성 · 훅 거버넌스 | **JUnit 5 (Jupiter & Parameterized Tests)** | `junit-bom 5.13.4` | 구현 완료 스위트(test)와 미구현 스텁(@Tag pending -> pendingTest)을 분리해 TDD 계약을 유지 | [공식 문서](https://junit.org/junit5/docs/current/user-guide/) | [상세 추적](02-testing-and-governance.md#junit-5-jupiter--parameterized-tests-junit-bom-5134) |
| 02. JUnit 5 · JaCoCo 0.8.16 · 문서 일관성 · 훅 거버넌스 | **JaCoCo (Java 25 Classfile Coverage)** | `JaCoCo 0.8.16` | Java 25 클래스 파일 정식 지원 버전(0.8.16)으로 오케스트레이터 핵심 모듈 커버리지 게이트 강제 | [공식 문서](https://www.jacoco.org/jacoco/trunk/doc/) | [상세 추적](02-testing-and-governance.md#jacoco-java-25-classfile-coverage-jacoco-0816) |
| 02. JUnit 5 · JaCoCo 0.8.16 · 문서 일관성 · 훅 거버넌스 | **docsync v2 · source-header · agile-hooks** | `docsync v2 · source-header · agile-hooks` | 스펙 주도 5부 설계 문서 정합성, 4절 헤더, TDD·서명 훅 규율을 저장소에 연동 | [공식 문서](https://github.com/coralstay/docsync) | [상세 추적](02-testing-and-governance.md#docsync-v2--source-header--agile-hooks-docsync-v2--source-header--agile-hooks) |
