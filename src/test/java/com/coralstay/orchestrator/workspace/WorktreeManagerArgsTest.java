// ---
// title: WorktreeManagerArgsTest
// description: WorktreeManager의 null 태스크 ID 거부 테스트
// authors: [coralstay]
// license: AGPL-3.0-only
// status: draft
// created_date: '2026-11-06'
// updated_date: '2026-11-06'
// ---
// [왜] WorktreeManager 를 바꿀 때 기존 동작 · 경계 조건이 깨지지 않았는지 기계로 지키려고(커버리지 100% 게이트, AO-32). WorktreeManager 를 만든 이유는 그
//   소스의 [왜] 에 있다.
// [동작] 준비: 가짜 실행기 · 임시 디렉터리(필요하면 임시 git 저장소 · 셸 스크립트) → 실행: 대상 클래스의 공개 메서드 → 단언: 반환 값 · 예외 · 종료 코드 · 파일 상태
// [확인] 이 파일 자체 — 테스트 1개. 2026-12-04 ./gradlew test 통과 · JaCoCo 100%(AO-36 Notes).
// [한계] 실제 backlog CLI · claude 대신 주입한 가짜 실행기나 셸 스크립트를 쓰는 경우가 많다 — 실제 도구의 출력 변화는 덮지 않는다(실제 실행은 AO-33 SB-1 실측).
// AO-32: WorktreeManager의 null 태스크 ID 거부를 덮는다(형식 오류는 기존 테스트가 본다).
package com.coralstay.orchestrator.workspace;

import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class WorktreeManagerArgsTest {

    // == AC/DoD ==

    @Test
    @DisplayName("AO-32#3 null 태스크 ID는 git을 부르기 전에 IllegalArgumentException")
    void nullTaskIdIsRejected() {  // ---- 1
        assertThrows(IllegalArgumentException.class, () -> WorktreeManager.branchName(null));
    }

    // == Coverage ==
}

// ======== 노트 ========
// 1 null ID는 git을 부르기 전에 거부
//   설명: ID 검증이 git 호출보다 앞서야 경로 조작과 의미 없는 git 실패를 막는다.
//   관련: workspace/WorktreeManager.java
