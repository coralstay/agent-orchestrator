// ---
// title: CardSourceApiTest
// description: 카드 포트 공개 API 모양 테스트
// authors: [coralstay]
// license: AGPL-3.0-only
// status: draft
// created_date: '2026-11-06'
// updated_date: '2026-11-06'
// ---
// [왜] CardSource 를 바꿀 때 기존 동작 · 경계 조건이 깨지지 않았는지 기계로 지키려고(커버리지 100% 게이트, AO-32). CardSource 를 만든 이유는 그 소스의 [왜] 에
//   있다.
// [동작] 준비: 가짜 실행기 · 임시 디렉터리(필요하면 임시 git 저장소 · 셸 스크립트) → 실행: 대상 클래스의 공개 메서드 → 단언: 반환 값 · 예외 · 종료 코드 · 파일 상태
// [확인] 이 파일 자체 — 테스트 4개. 2026-12-04 ./gradlew test 통과 · JaCoCo 100%(AO-36 Notes).
// [한계] 실제 backlog CLI · claude 대신 주입한 가짜 실행기나 셸 스크립트를 쓰는 경우가 많다 — 실제 도구의 출력 변화는 덮지 않는다(실제 실행은 AO-33 SB-1 실측).
package com.coralstay.orchestrator.card;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * 카드 포트의 공개 API 모양(decision-14 · decision-5). 동작 테스트는 pending({@link TaskCardSourceTest},
 * {@link BacklogCardSourceTest})이고, 여기서는 구현 없이도 확인할 수 있는 계약만 본다.
 */
class CardSourceApiTest {

    static List<String> methodNames(Class<?> type) {
        return Arrays.stream(type.getDeclaredMethods()).map(Method::getName).toList();
    }

    static List<String> fieldNames(Class<?> type) {
        return Arrays.stream(type.getDeclaredFields()).map(Field::getName).toList();
    }

    static List<String> nestedNames(Class<?> type) {
        return Arrays.stream(type.getDeclaredClasses()).map(Class::getSimpleName).toList();
    }

    // --- AO-30#1 claim · 사람 락 제거(decision-14) ---

    @Test
    @DisplayName("AO-30#1 TaskCardSource에는 claim · IN_PROGRESS가, Card에는 claimedBy가 없다")
    void taskCardSourceHasNoClaim() {  // ---- 1
        assertFalse(methodNames(TaskCardSource.class).contains("claim"));
        assertFalse(fieldNames(TaskCardSource.class).contains("IN_PROGRESS"));
        assertFalse(methodNames(TaskCardSource.Card.class).contains("claimedBy"));
    }

    @Test
    @DisplayName("AO-30#1 BacklogCardSource에는 claim · isLocked · LockKind · LockVerdict · AGENT가 없다")
    void backlogCardSourceHasNoClaimOrHumanLock() {
        assertFalse(methodNames(BacklogCardSource.class).contains("claim"));
        assertFalse(methodNames(BacklogCardSource.class).contains("isLocked"));
        assertEquals(List.of("CommandRunner"), nestedNames(BacklogCardSource.class));
        assertFalse(fieldNames(BacklogCardSource.class).contains("AGENT"));
    }

    // --- AO-30#2 커밋 환경에서 지우는 변수(decision-5) ---

    @Test
    @DisplayName("AO-30#2 AO-30#B2 오케스트레이터 커밋 환경에서 AI_AGENT · CLAUDE_CODE_SESSION_ID · CLAUDE_PID를 지운다")
    void strippedEnvCoversAgentDetectionVariables() {  // ---- 2
        assertEquals(
                List.of("AI_AGENT", "CLAUDE_CODE_SESSION_ID", "CLAUDE_PID"), BacklogCardSource.STRIPPED_ENV);
    }

    // --- AO-30#4 Token Budget 실제치는 commits 없이 session만(decision-6 · decision-8, 최상위 Q-18 전) ---

    @Test
    @DisplayName("AO-30#4 AO-30#B3 commits 없이 session만으로 Attempt · Actual을 만든다")
    void attemptAndActualWithSessionOnly() {
        var session = new TaskCardSource.Tokens(150000, 3500);  // ---- 3

        var attempt = new TaskCardSource.Attempt(session, "claude-sonnet-4-5", "timeout");
        var actual = new TaskCardSource.Actual(session, 2);

        assertEquals(Optional.empty(), attempt.commits());
        assertEquals(session, attempt.session());
        assertEquals("claude-sonnet-4-5", attempt.model());
        assertEquals("timeout", attempt.reason());
        assertEquals(Optional.empty(), actual.commits());
        assertEquals(session, actual.session());
        assertEquals(2, actual.attempts());
    }
}

// ======== 노트 ========
// 1 claim · 사람 락은 없다
//   설명: 착수 전환은 에이전트 세션이 태스크 브랜치에서 하므로 포트에 claim이 없다. 리플렉션으로 이름이 없음을 확인한다.
//   관련: decision-14, AO-30#1
// 2 커밋 환경에서 지우는 변수
//   설명: AI_AGENT · CLAUDE_CODE_SESSION_ID · CLAUDE_PID를 지워야 오케스트레이터 커밋이 에이전트 세션 커밋으로 표시되지 않는다.
//   관련: decision-5, AO-30#B2
// 3 session만으로 시도 · 실제치를 만든다
//   설명: commits 없이 session만 기록한다. 토큰 계량 컴포넌트가 정해질 때까지(Q-18) 이 모양이 유지된다.
//   관련: decision-6, decision-8, AO-30#B3
