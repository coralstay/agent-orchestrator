// ---
// title: CardValuesTest
// description: 카드 포트 값 타입(CardCheck)의 동등성 테스트
// authors: [coralstay]
// license: AGPL-3.0-only
// status: draft
// created_date: '2026-11-06'
// updated_date: '2026-11-06'
// ---
// [왜] Card 를 바꿀 때 기존 동작 · 경계 조건이 깨지지 않았는지 기계로 지키려고(커버리지 100% 게이트, AO-32). Card 를 만든 이유는 그 소스의 [왜] 에 있다.
// [동작] 준비: 가짜 실행기 · 임시 디렉터리(필요하면 임시 git 저장소 · 셸 스크립트) → 실행: 대상 클래스의 공개 메서드 → 단언: 반환 값 · 예외 · 종료 코드 · 파일 상태
// [확인] 이 파일 자체 — 테스트 1개. 2026-12-04 ./gradlew test 통과 · JaCoCo 100%(AO-36 Notes).
// [한계] 실제 backlog CLI · claude 대신 주입한 가짜 실행기나 셸 스크립트를 쓰는 경우가 많다 — 실제 도구의 출력 변화는 덮지 않는다(실제 실행은 AO-33 SB-1 실측).
// AO-32: 카드 포트의 측정 대상 값 타입 CardCheck를 덮는다(메서드가 전부 스텁인 타입은 측정 제외).
package com.coralstay.orchestrator.card;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.coralstay.orchestrator.card.TaskCardSource.CardCheck;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class CardValuesTest {

    // == AC/DoD ==

    @Test
    @DisplayName("AO-32#3 CardCheck는 판정과 사유를 값으로 담는다(같은 내용이면 같다)")
    void cardCheckIsValue() {
        CardCheck ok = new CardCheck(true, List.of());
        CardCheck missing = new CardCheck(false, List.of("AC 없음"));  // ---- 1

        assertTrue(ok.ok());
        assertEquals(List.of("AC 없음"), missing.reasons());
        assertEquals(new CardCheck(false, List.of("AC 없음")), missing);
        assertNotEquals(ok, missing);
    }

    // == Coverage ==
}

// ======== 노트 ========
// 1 판정과 사유를 값으로 담는다
//   설명: CardCheck는 ok 여부와 사유 목록을 담는 값 타입이다. 같은 내용이면 같다.
//   관련: card/TaskCardSource.java
