---
id: DRAFT-9
title: 참고 문헌을 로컬에 남긴 15편 기준으로 줄이고 2차 색인을 지운다
status: Draft
assignee: []
created_date: '2026-11-29T11:42:00Z'
labels:
  - docs
  - references
dependencies: []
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
