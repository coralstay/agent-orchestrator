---
title: agent-orchestrator 기술 스택 — 02. JUnit 5 · JaCoCo 0.8.16 · 문서 일관성 · 훅 거버넌스
description: 'JUnit Jupiter 5.13.4(@Tag pending 분리), JaCoCo 0.8.16 Java 25 커버리지 게이트, docsync v2·source-header·agile-hooks 계층'
authors: [coralstay, ai-antigravity]
license: AGPL-3.0-only
status: draft
created_date: '2026-12-24'
updated_date: '2026-12-24'
---
<!--
[왜] 02. JUnit 5 · JaCoCo 0.8.16 · 문서 일관성 · 훅 거버넌스 영역의 기술 근거·코드·공식 문서 참조를 고정한다.
[동작] docs/tech-stack/catalog.json에서 영역별 기술 카드를 렌더링한다.
[확인] python3 scripts/generate_tech_stack_docs.py --check 실행으로 1:1 일치를 검증한다.
[한계] 외부 문서 URL 도달 가능성은 오프라인 --check 범위 밖이다.
-->

# 02. JUnit 5 · JaCoCo 0.8.16 · 문서 일관성 · 훅 거버넌스

> 상위 허브: [agent-orchestrator 기술 스택 추적 허브](README.md) · 단일 정본: [`catalog.json`](catalog.json)

JUnit Jupiter 5.13.4(@Tag pending 분리), JaCoCo 0.8.16 Java 25 커버리지 게이트, docsync v2·source-header·agile-hooks 계층

---

## JUnit 5 (Jupiter & Parameterized Tests) (`junit-bom 5.13.4`)

- **분류**: 단위 · 파라미터화 테스트
- **역할**: 구현 완료 스위트(test)와 미구현 스텁(@Tag pending -> pendingTest)을 분리해 TDD 계약을 유지
- **공식 문서 루트**: [https://junit.org/junit5/docs/current/user-guide/](https://junit.org/junit5/docs/current/user-guide/)
- **오픈소스 · 표준 저장소**: [https://github.com/junit-team/junit5](https://github.com/junit-team/junit5) (`r5.11.4`)

### 1. 우리 코드 적용 지점

| 경로 | 적용 내용 |
| :--- | :--- |
| [`build.gradle.kts`](../../build.gradle.kts) | junit-bom 5.13.4 및 excludeTags/includeTags('pending') 분리 구성 |

### 2. 공식 문서 세부 절 · 동작 원리

| 주제 | 공식 문서 | 동작 원리 |
| :--- | :--- | :--- |
| JUnit 5 Tagging and Filtering | [링크](https://junit.org/junit5/docs/current/user-guide/#writing-tests-tagging-and-filtering) | 활성 테스트와 계획 중인 pending 테스트를 빌드 태스크 수준에서 분리 |

### 3. 표준 · 오픈소스 고정 참조

| 항목 | 고정 참조 | 근거 |
| :--- | :--- | :--- |
| junit-team/junit5 r5.11.4 태그 | [참조](https://github.com/junit-team/junit5/releases/tag/r5.11.4) | JUnit Jupiter 공식 참조 태그 |

---

## JaCoCo (Java 25 Classfile Coverage) (`JaCoCo 0.8.16`)

- **분류**: 바이트코드 커버리지 게이트
- **역할**: Java 25 클래스 파일 정식 지원 버전(0.8.16)으로 오케스트레이터 핵심 모듈 커버리지 게이트 강제
- **공식 문서 루트**: [https://www.jacoco.org/jacoco/trunk/doc/](https://www.jacoco.org/jacoco/trunk/doc/)
- **오픈소스 · 표준 저장소**: [https://github.com/jacoco/jacoco](https://github.com/jacoco/jacoco) (`v0.8.12`)

### 1. 우리 코드 적용 지점

| 경로 | 적용 내용 |
| :--- | :--- |
| [`build.gradle.kts`](../../build.gradle.kts) | jacoco toolVersion 0.8.16 및 커버리지 검증 규칙 설정 |

### 2. 공식 문서 세부 절 · 동작 원리

| 주제 | 공식 문서 | 동작 원리 |
| :--- | :--- | :--- |
| JaCoCo Gradle Plugin | [링크](https://docs.gradle.org/current/userguide/jacoco_plugin.html) | JVM 바이트코드 계측으로 분기·명령 커버리지 자동 측정 |

---

## docsync v2 · source-header · agile-hooks (`docsync v2 · source-header · agile-hooks`)

- **분류**: 문서 일관성 · 에이전트 훅 거버넌스
- **역할**: 스펙 주도 5부 설계 문서 정합성, 4절 헤더, TDD·서명 훅 규율을 저장소에 연동
- **공식 문서 루트**: [https://github.com/coralstay/docsync](https://github.com/coralstay/docsync)
- **오픈소스 · 표준 저장소**: [https://github.com/coralstay/docsync](https://github.com/coralstay/docsync) (`72af3e40225236dafcda09ea668db8650ca8585f`)

### 1. 우리 코드 적용 지점

| 경로 | 적용 내용 |
| :--- | :--- |
| [`.docsync.json`](../../.docsync.json) | cli_engine 문서 매트릭스 및 검증 설정 |
| [`.source-header.json`](../../.source-header.json) | 소스·문서 4절 주석 설정 |
| [`.claude-code-agile-hooks.json`](../../.claude-code-agile-hooks.json) | 로컬 에이전트 훅 정책 연동 설정 |

### 2. 공식 문서 세부 절 · 동작 원리

| 주제 | 공식 문서 | 동작 원리 |
| :--- | :--- | :--- |
| docsync v2 Documentation Matrix | [링크](https://github.com/coralstay/docsync) | 설계 문서와 가이드·검증 리포트 간 링크·구조 일치 유지 |
