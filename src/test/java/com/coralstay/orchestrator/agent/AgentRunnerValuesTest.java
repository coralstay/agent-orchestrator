// ---
// title: AgentRunnerValuesTest
// description: AgentRunner 값 타입(Tokens·Session 등)의 동작 테스트
// authors: [coralstay]
// license: AGPL-3.0-only
// status: draft
// created_date: '2026-11-06'
// updated_date: '2026-11-06'
// ---
// [왜] AgentRunner 를 바꿀 때 기존 동작 · 경계 조건이 깨지지 않았는지 기계로 지키려고(커버리지 100% 게이트, AO-32). AgentRunner 를 만든 이유는 그 소스의 [왜]
//   에 있다.
// [동작] 준비: 가짜 실행기 · 임시 디렉터리(필요하면 임시 git 저장소 · 셸 스크립트) → 실행: 대상 클래스의 공개 메서드 → 단언: 반환 값 · 예외 · 종료 코드 · 파일 상태
// [확인] 이 파일 자체 — 테스트 4개. 2026-12-04 ./gradlew test 통과 · JaCoCo 100%(AO-36 Notes).
// [한계] 실제 backlog CLI · claude 대신 주입한 가짜 실행기나 셸 스크립트를 쓰는 경우가 많다 — 실제 도구의 출력 변화는 덮지 않는다(실제 실행은 AO-33 SB-1 실측).
// AO-32: AgentRunner의 기본 run · Tokens · Session 값 규칙을 덮는다(ClaudeCodeRunner 스텁은 측정 제외).
package com.coralstay.orchestrator.agent;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.coralstay.orchestrator.agent.AgentRunner.AgentRun;
import com.coralstay.orchestrator.agent.AgentRunner.RunningAgent;
import com.coralstay.orchestrator.agent.AgentRunner.Session;
import com.coralstay.orchestrator.agent.AgentRunner.Tokens;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class AgentRunnerValuesTest {

    // == AC/DoD ==

    @Test
    @DisplayName("AO-32#3 기본 run은 start에 인자를 그대로 넘기고 그 핸들의 await 결과를 돌려준다")
    void runStartsThenAwaits() {
        AgentRun expected = new AgentRun(0, "out", "err", 42L, false, Duration.ofSeconds(1),
                Session.unavailable("no json"));
        List<Object> started = new ArrayList<>();
        AgentRunner runner = (role, cwd, prompt, model, timeout) -> {  // ---- 1
            started.addAll(List.of(role, cwd, prompt, model, timeout));
            return new RunningAgent() {
                public String role() {
                    return role;
                }

                public long pid() {
                    return 42L;
                }

                public ProcessHandle process() {
                    return ProcessHandle.current();
                }

                public Instant startedAt() {
                    return Instant.EPOCH;
                }

                public AgentRun await() {
                    return expected;
                }
            };
        };

        AgentRun run = runner.run("implementer", Path.of("/w"), "p", "sonnet", Duration.ofMinutes(1));

        assertSame(expected, run);
        assertEquals(List.of("implementer", Path.of("/w"), "p", "sonnet", Duration.ofMinutes(1)), started);
    }

    @Test
    @DisplayName("AO-32#3 Tokens는 0은 받고 in · out 어느 쪽이든 음수면 거부한다")
    void tokensRejectNegative() {
        assertEquals(0L, new Tokens(0, 0).in());
        assertThrows(IllegalArgumentException.class, () -> new Tokens(-1, 0));
        var e = assertThrows(IllegalArgumentException.class, () -> new Tokens(0, -1));
        assertTrue(e.getMessage().contains("out=-1"), e.getMessage());  // ---- 2
    }

    @Test
    @DisplayName("AO-32#3 Session.of는 읽은 세션, unavailable은 사유만 있는 세션이다")
    void sessionAvailability() {
        Session read = Session.of("s-1", new Tokens(10, 2));
        assertTrue(read.available());
        assertNull(read.unavailableReason());

        Session missing = Session.unavailable("파싱 실패");
        assertFalse(missing.available());
        assertNull(missing.sessionId());
        assertNull(missing.tokens());
        assertEquals("파싱 실패", missing.unavailableReason());
    }

    @Test
    @DisplayName("AO-32#3 Session 팩토리는 null 값을 받지 않는다")
    void sessionFactoriesRejectNull() {
        assertThrows(NullPointerException.class, () -> Session.of(null, new Tokens(1, 1)));
        assertThrows(NullPointerException.class, () -> Session.of("s", null));
        assertThrows(NullPointerException.class, () -> Session.unavailable(null));
    }

    // == Coverage ==
}

// ======== 노트 ========
// 1 포트를 람다로 구현한 가짜
//   설명: start만 구현하면 되는 함수형 모양이라 람다로 가짜 러너를 만든다. 기본 메서드 run이 start 뒤 await를 부르는지 본다.
//   관련: agent/AgentRunner.java
// 2 음수 토큰 거부 메시지에 값이 들어간다
//   설명: in · out 어느 쪽이든 음수면 거부하고, 메시지에 문제가 된 값이 포함돼야 진단된다.
//   관련: AgentRunner.Tokens
