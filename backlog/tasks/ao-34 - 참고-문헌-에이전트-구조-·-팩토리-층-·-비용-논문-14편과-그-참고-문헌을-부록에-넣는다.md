---
id: AO-34
title: '참고 문헌: 에이전트 구조 · 팩토리 층 · 비용 논문 14편과 그 참고 문헌을 부록에 넣는다'
status: Done
assignee: []
created_date: '2026-11-29T11:07:00Z'
updated_date: '2026-11-29T11:18:00Z'
labels:
  - docs
  - references
dependencies: []
references:
  - decision-7
documentation:
  - references/README.md (로컬 전용)
  - https://arxiv.org/abs/2512.08296
  - >-
    https://github.com/coralstay/coralstay-software-factory/blob/main/design/참고-노트/README.md
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 배경
유저(2026-11-29): 오케스트레이터 쪽 레퍼런스로 김유빈님 논문(Yubin Kim et al., Towards a Science of Scaling Agent Systems, arXiv 2512.08296)을 반드시 넣고, 관련 논문 중 원문을 구할 수 있는 것은 모두 받아 레퍼런스에 넣고, 그 논문들이 참고한 논문도 모두 넣는다.
원문 PDF 는 저장소 밖 ~/githubs-backup/references/(1차 14편, README.md 색인)와 references/cited/(참고 문헌)에 받았다. 저장소에는 링크 · 서지 · 한 줄 관계만 둔다(최상위 design/참고-노트 저작권 규칙).

## 1차 논문(14편)
- Yubin Kim et al., Towards a Science of Scaling Agent Systems — 2512.08296(최상위 [54], 이미 이어받음)
- Lei Hua, Beyond the Agent Harness — 2611.06946
- Proof-or-Stop — 2607.14890 / Harness-of-Harness — 2609.01481 / Sengupta et al. — 2605.25665
- Barbaste et al. — 2609.00006 / de Macedo — 2606.10106 / HarnessFix — 2606.06324
- Atropos(KAIST) — 2604.15075 / Geng · Neubig(CMU) — 2603.21489 / Zhao et al.(Georgia Tech) — 2610.02488
- TheBotCompany — 2603.25928 / SOEN-101 — 2403.15852 / Ha et al. — 2509.13942

## 범위(안)
- design/부록-참고-문헌.md: 1차 14편에 번호 · 서지 · 이 저장소와의 연결(AO 카드 · decision · DRAFT-4/6/8 등)을 붙인다
- 참고 문헌(2차, 약 540편: arXiv 306 · 그 밖 232)은 부록 본문이 아니라 별도 색인 파일(예: design/참고-문헌-2차.md)에 "누가 인용했나" 열과 함께 둔다 — 형식은 계획 단계에서 정한다
- 최상위(coralstay-software-factory) 부록과 번호를 어떻게 맞출지 정한다(최상위 [54] 이어받기 방식)

## 하지 않는 것
원문 PDF 를 저장소에 넣기, 읽기 노트 작성(논문별 별도 카드)
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 design/부록-참고-문헌.md 에 1차 논문 14편이 번호 · 저자 · 제목 · arXiv 링크 · 이 저장소와의 연결 한 줄로 있다. 김유빈님 논문(2512.08296)은 최상위 [54] 이어받기 행을 유지하고 이 표에서도 가리킨다
- [x] #2 design/참고-문헌-2차.md 에 1차 논문이 참고한 논문 전체(arXiv · arXiv 밖)가 링크 · 인용 횟수 · 인용한 1차 논문 열과 함께 있다. 원문 PDF 는 저장소에 넣지 않는다(로컬 references/ 는 .git/info/exclude)
- [x] #3 design/README.md 문서 목록에 2차 색인이 있고 부록 상태가 '작성 전'에서 바뀐다
- [x] #4 JUnit 테스트가 부록의 14개 arXiv 번호와 2차 색인 행 수 · PDF 미포함을 검사한다(<ID>#n · #Bk 표식)
<!-- AC:END -->

## Definition of Done
<!-- DOD:BEGIN -->
- [x] #1 ./gradlew test · coverageCommand 출력을 Notes 에 첨부
- [x] #2 git ls-files 에 .pdf 가 없음을 Notes 에 첨부
<!-- DOD:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
### Subjective
유저(2026-11-29): 김유빈님 논문을 꼭 넣고, 원문을 구할 수 있는 관련 논문 모두와 그 논문들이 참고한 논문도 모두 레퍼런스에 넣는다. 원문은 githubs 아래 해당 프로젝트에 두고 작업하면서 쓴다.

### Objective
- 1차 14편 원문: references/(로컬, .git/info/exclude `/references/`), 색인 references/README.md
- 2차: Semantic Scholar 참고 문헌 API 로 arXiv 306편 · arXiv 밖 232편(중복 제거), 원문은 references/cited/ 와 cited/README.md(생성 중)
- 저장소는 PUBLIC. 최상위 design/참고-노트 규칙: 원문 사본은 저장소에 넣지 않고 링크만
- 부록-참고-문헌.md 는 '작성 전', 이어받은 항목 [54](Kim et al.)만 있다
- testFirst: src/test/java/** — Done 게이트에 테스트 표식이 필요

### Assessment
부록에는 1차 14편만 번호를 붙여 넣고, 2차는 양이 커서 별도 색인 파일로 뺀다. 2차 색인은 references/cited/README.md 에서 원문 열을 뺀 링크 표로 만든다. 번호는 이 저장소 안 번호 [R1]~ 로 하고 최상위 [54] 는 그대로 이어받는다.

### Plan
1. JUnit 테스트 먼저(부록 14개 arXiv 번호, 2차 색인 행 수, 저장소에 .pdf 없음) — 실패 확인.
2. 부록-참고-문헌.md 1차 표, 참고-문헌-2차.md 생성, design/README.md 갱신.
3. ./gradlew test · coverage, git ls-files 확인 → Done → PR.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
구현(712ebbd): design/부록-참고-문헌.md '이 저장소의 문헌' 표 — [54] Yubin Kim et al.(김유빈님 논문, 이어받기 행 유지) + [R1]~[R13]. design/참고-문헌-2차.md — arXiv 306 · arXiv 밖 232(Semantic Scholar 참고 문헌 API 2026-11-29, [R3] · [R5]는 PDF 본문 arXiv 번호만). design/README.md 부록 행 갱신. 테스트 ReferencesAppendixTest 6개 — 먼저 3 failed 확인(커밋 훅이 실패 커밋을 막아 구현과 한 커밋).
검증 2026-11-29: ./gradlew test jacocoTestReport jacocoTestCoverageVerification → exit 0, 테스트 167개 실패 0. source-header lint(테스트 · 부록 · 2차 색인) exit 0. git ls-files | grep -ci '\.pdf$' → 0.
원문: 로컬 references/(1차 14편, README.md) · references/cited/(다운로드 후 옮김), .git/info/exclude '/references/'.
<!-- SECTION:NOTES:END -->

## Final Summary

<!-- SECTION:FINAL_SUMMARY:BEGIN -->
부록 참고 문헌에 1차 논문 14편(김유빈님 논문 [54] 포함, [R1]~[R13])을 arXiv 링크와 이 저장소와의 연결 한 줄로 넣고, 그 논문들이 참고한 문헌 538편(arXiv 306 · 그 밖 232)을 인용 횟수 · 인용한 1차 논문 열과 함께 2차 색인 파일로 만들었다. 원문 PDF 는 공개 저장소에 넣지 않고 로컬 references/ 에만 둔다(.git/info/exclude). JUnit 6개, 전체 167 통과, 커버리지 게이트 통과.
<!-- SECTION:FINAL_SUMMARY:END -->
