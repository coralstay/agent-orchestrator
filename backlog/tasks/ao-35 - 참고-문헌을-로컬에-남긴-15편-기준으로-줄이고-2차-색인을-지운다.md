---
id: AO-35
title: 참고 문헌을 로컬에 남긴 15편 기준으로 줄이고 2차 색인을 지운다
status: Done
assignee: []
created_date: '2026-11-29T11:42:00Z'
updated_date: '2026-11-29T11:46:00Z'
labels:
  - docs
  - references
dependencies: []
references:
  - decision-7
documentation:
  - references/README.md (로컬 전용
  - 15편 색인)
  - https://arxiv.org/abs/2512.08296
  - https://arxiv.org/abs/2404.04834
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 배경
AO-34 로 부록에 1차 14편과 2차 색인(538편)을 넣었다. 유저(2026-11-29)가 저장소를 다시 본 뒤 가장 가까운 논문만 남기고 나머지를 지우라고 했고("가장 근접한 논문들만 … 나머지 지워", "15편 기준으로 고쳐. 나머지는 지운다"), 로컬 references/ 는 15편(45MB)으로 줄였다(색인 references/README.md).
김유빈님 논문과 ACM 문헌조사(He et al., TOSEM, 2404.04834)는 유저가 필요하다고 정한 것이다.

## 15편
- 유저 지정: Yubin Kim et al. 2512.08296([54] 이어받기), He et al. 2404.04834(ACM TOSEM 문헌 리뷰)
- 만들 때 참고 3편: AIOS 2403.16971, OpenHands Software Agent SDK 2511.03690, Magentic-One 2411.04468
- 가까운 1차 6편: Hua 2611.06946, Proof-or-Stop 2607.14890, Harness-of-Harness 2609.01481, Geng · Neubig 2603.21489, Atropos 2604.15075, Zhao(LAM) 2610.02488
- 가까운 참고 문헌 4편: SWE-agent 2405.15793, OpenHands 2407.16741, Why Do Multi-Agent LLM Systems Fail? 2503.13657, FrugalGPT 2305.05176

## 비즈니스 규칙
- B1 (AC #1) 부록의 이 저장소 문헌 표는 로컬 references/README.md 의 15편과 같은 집합이다
- B2 (AC #2) 지운 문헌(1차 8편 · 2차 색인)은 저장소에 남기지 않는다 — git 이력에만 남는다

## 하지 않는 것
읽기 노트 작성(논문별 별도 카드), 원문 PDF 커밋
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 design/부록-참고-문헌.md 의 '이 저장소의 문헌' 표가 15편(arXiv 링크 · 이 저장소와의 연결 한 줄)이고, 김유빈님 논문은 [54] 이어받기 행을 유지한다. 만들 때 참고 3편과 ACM 문헌조사가 따로 묶여 있다(B1)
- [x] #2 AO-34 에서 넣은 문헌 중 15편 밖의 8편(Sengupta · Barbaste · de Macedo · HarnessFix · TheBotCompany · SOEN-101 · Ha · 2차 색인 전체)이 저장소에서 빠지고 design/참고-문헌-2차.md 가 삭제된다. design/README.md 의 2차 색인 행도 빠진다(B2)
- [x] #3 ReferencesAppendixTest 가 15개 arXiv 번호, 15편 밖 번호의 부재, 2차 색인 파일 부재, 추적 파일에 .pdf 없음을 검사한다(표식 <ID>#n · #Bk)
<!-- AC:END -->

## Definition of Done
<!-- DOD:BEGIN -->
- [x] #1 ./gradlew test jacocoTestReport jacocoTestCoverageVerification 출력과 source-header lint 결과를 Notes 에 첨부
- [x] #2 로컬 references/README.md 의 arXiv 번호 집합과 부록 표의 집합이 같음을 Notes 에 첨부
<!-- DOD:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
### Subjective
유저(2026-11-29): 저장소를 다시 보고 가장 가까운 논문만 남기고 나머지는 지운다, 15편 기준으로 고친다. 김유빈님 논문과 ACM 문헌조사는 유저가 필요하다고 넣은 것.

### Objective
- AO-34(병합): 부록 [54] + [R1]~[R13], design/참고-문헌-2차.md(arXiv 306 · 그 밖 232), ReferencesAppendixTest 6개
- 로컬 references/ 는 15편으로 줄였다(README.md 색인). 지운 원문 325개
- 15편 중 새로 들어오는 것: He et al.(ACM TOSEM) · AIOS · OpenHands SDK · Magentic-One · SWE-agent · OpenHands · Why Do MAS Fail · FrugalGPT

### Assessment
부록 표를 15편으로 다시 쓰고 번호를 [R1]~[R14] 로 다시 매긴다([54] 유지). 2차 색인은 파일째 지운다. 테스트는 15편 집합과 지운 것의 부재를 본다.

### Plan
1. ReferencesAppendixTest 를 15편 기준으로 먼저 고친다 — 실패 확인.
2. 부록 표 재작성, 참고-문헌-2차.md 삭제, design/README.md 행 정리.
3. gradle test · coverage, lint, 집합 비교 → Done → PR.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
구현(8dfb097): 부록 '이 저장소의 문헌'을 15편으로 재작성 — 유저 지정([54] Yubin Kim et al., [R1] He et al. ACM TOSEM), 만들 때 참고([R2] AIOS · [R3] OpenHands SDK · [R4] Magentic-One), 가까운 문헌 [R5]~[R14]. 15편 밖 1차 7편 제거, design/참고-문헌-2차.md 삭제, design/README.md 행 제거. ReferencesAppendixTest 5개(15편 집합 · 뺀 것 부재 · 2차 색인 부재 · PDF 미추적) — 먼저 2 failed 확인.
검증 2026-11-29: ./gradlew test jacocoTestReport jacocoTestCoverageVerification → exit 0, 테스트 166개 실패 0. source-header lint(테스트 · 부록) exit 0. git ls-files 의 .pdf 0.
집합 비교: 부록 '이 저장소의 문헌' arXiv 15개 = 로컬 references/README.md arXiv 15개(same=True).
<!-- SECTION:NOTES:END -->

## Final Summary

<!-- SECTION:FINAL_SUMMARY:BEGIN -->
부록 참고 문헌을 로컬 references/ 에 남긴 15편과 같은 집합으로 줄였다: 유저 지정 2편(김유빈님 논문 [54], ACM TOSEM 문헌조사), 오케스트레이터를 만들 때 참고할 3편(AIOS · OpenHands SDK · Magentic-One), 가까운 문헌 10편. 15편 밖 1차 7편과 2차 색인 파일은 지웠다(git 이력에만 남음). 테스트 5개, 전체 166 통과, 커버리지 게이트 통과.
<!-- SECTION:FINAL_SUMMARY:END -->
