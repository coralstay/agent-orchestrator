// ---
// title: AgentSpawnerTest
// description: AgentSpawner가 셸 스크립트로 주입한 가짜 claude를 띄우는 테스트
// authors: [coralstay]
// license: AGPL-3.0-only
// status: draft
// created_date: '2026-11-06'
// updated_date: '2026-11-17'
// ---
// [왜] AgentSpawner 를 바꿀 때 기존 동작 · 경계 조건이 깨지지 않았는지 기계로 지키려고(커버리지 100% 게이트, AO-32). AgentSpawner 를 만든 이유는 그 소스의
//   [왜] 에 있다.
// [동작] 준비: 가짜 실행기 · 임시 디렉터리(필요하면 임시 git 저장소 · 셸 스크립트) → 실행: 대상 클래스의 공개 메서드 → 단언: 반환 값 · 예외 · 종료 코드 · 파일 상태
// [확인] 이 파일 자체 — 테스트 15개. 2026-12-04 ./gradlew test 통과 · JaCoCo 100%(AO-36 Notes).
// [한계] 실제 backlog CLI · claude 대신 주입한 가짜 실행기나 셸 스크립트를 쓰는 경우가 많다 — 실제 도구의 출력 변화는 덮지 않는다(실제 실행은 AO-33 SB-1 실측).
package com.coralstay.orchestrator.spawn;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.coralstay.orchestrator.spawn.AgentSpawner.AgentResult;
import com.coralstay.orchestrator.spawn.AgentSpawner.SpawnedAgent;
import com.sun.management.HotSpotDiagnosticMXBean;
import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** spawn 테스트는 claude 대신 @TempDir에 쓴 셸 스크립트를 실행 파일로 주입한다 — 실제 claude는 띄우지 않는다. */
class AgentSpawnerTest {

    static final Duration TIMEOUT = Duration.ofSeconds(5);

    @TempDir
    Path tmp;

    /** {@code #!/bin/sh} + body를 실행 가능 파일로 쓴다. */
    Path fake(String body) throws IOException {
        Path script = tmp.resolve("fake-claude");
        Files.writeString(script, "#!/bin/sh\n" + body + "\n");
        Files.setPosixFilePermissions(script, PosixFilePermissions.fromString("rwx------"));
        return script;
    }

    /**
     * {@code dumpThreads(JSON)} 결과에서 이름이 name인 스레드의 virtual 여부. 스레드 객체마다 {@code "tid"}로 시작하고
     * virtual thread에만 {@code "virtual": true}가 붙는다. 그 이름의 스레드가 없으면 empty.
     */
    static Optional<Boolean> isVirtual(String json, String name) {  // ---- 1
        String nameField = "\"name\": \"" + name + "\"";
        return Arrays.stream(json.split("\"tid\":"))
                .filter(chunk -> chunk.contains(nameField))
                .findFirst()
                .map(chunk -> chunk.contains("\"virtual\": true"));
    }

    AgentSpawner spawner(Path executable) {
        return new AgentSpawner(executable.toString(), "acceptEdits");
    }

    // --- command ---

    @Test
    @DisplayName("AO-4#1 command는 claude -p와 권한 모드 인자를 조립한다")
    void commandBuildsHeadlessInvocationWithPermissionMode() {
        var spawner = new AgentSpawner("/opt/claude", "acceptEdits");

        assertEquals(
                List.of("/opt/claude", "-p", "do it", "--permission-mode", "acceptEdits",
                        "--permission-prompts", "none", "--output-format", "json", "--max-budget-usd", "1.00",
                        "--disallowedTools", "Bash(git push:*)"),
                spawner.command("implementer", "do it"));
    }

    @Test
    @DisplayName("AO-4#1 기본값은 claude·auto이고 --bare를 넣지 않는다")
    void commandDefaultsToClaudeWithAutoModeAndNeverBare() {
        List<String> command = new AgentSpawner().command("implementer", "x");

        assertEquals("claude", command.getFirst());
        assertEquals("auto", command.get(command.indexOf("--permission-mode") + 1));
        assertFalse(command.contains("--bare"), "bare는 훅을 끈다 (RFC 11절①)");
        assertFalse(command.contains("--dangerously-skip-permissions"));
    }

    @Test
    @DisplayName("AO-4#1 프롬프트는 argv 원소 하나로 그대로 넘긴다")
    void commandPassesPromptAsSingleArgumentVerbatim() {  // ---- 2
        String prompt = "line1\n\"quoted\" $HOME `id`; rm -rf / && echo";

        List<String> command = new AgentSpawner().command("implementer", prompt);

        assertEquals(prompt, command.get(command.indexOf("-p") + 1));
        assertEquals(13, command.size());
    }

    @Test
    @DisplayName("AO-33#4 AO-33#B4 command는 JSON 출력 · 비용 상한(기본 1.00) · push 금지를 늘 넣고, push 금지는 맨 끝이다")
    void commandAlwaysCapsBudgetAndDeniesPush() {  // ---- 3
        for (AgentSpawner spawner : List.of(
                new AgentSpawner(), new AgentSpawner("/opt/claude", "auto"),
                new AgentSpawner("/opt/claude", "auto", "2.5"))) {
            List<String> command = spawner.command("implementer", "x");

            assertEquals("json", command.get(command.indexOf("--output-format") + 1));
            assertTrue(command.indexOf("--max-budget-usd") > 0, command.toString());
            // --disallowedTools는 가변 인자(<tools...>)라 뒤 인자를 삼키지 않도록 맨 끝에 둔다
            assertEquals(List.of("--disallowedTools", "Bash(git push:*)"),
                    command.subList(command.size() - 2, command.size()));
            assertFalse(command.contains("--model"), "모델은 아직 고르지 않는다");
        }
        assertEquals("1.00", budget(new AgentSpawner("/opt/claude", "auto")));
        assertEquals("2.5", budget(new AgentSpawner("/opt/claude", "auto", "2.5")));
    }

    static String budget(AgentSpawner spawner) {
        List<String> command = spawner.command("implementer", "x");
        return command.get(command.indexOf("--max-budget-usd") + 1);
    }

    @Test
    @DisplayName("AO-33#4 AO-33#B4 비용 상한은 ORCHESTRATOR_MAX_BUDGET_USD로 바꾸고, 없거나 비면 1.00이다")
    void budgetComesFromEnvironmentWithDefault() {
        assertEquals("3.25", AgentSpawner.maxBudgetFrom(Map.of(AgentSpawner.MAX_BUDGET_ENV, "3.25")::get));
        assertEquals("1.00", AgentSpawner.maxBudgetFrom(name -> null));
        assertEquals("1.00", AgentSpawner.maxBudgetFrom(name -> " "));
        assertEquals(AgentSpawner.DEFAULT_MAX_BUDGET_USD, "1.00");
    }

    @ParameterizedTest
    @ValueSource(strings = {"abc", "0", "0.00", "-1", "1e3", "1.", ".5", "1,5"})
    @DisplayName("AO-33#4 AO-33#B4 비용 상한이 양의 소수가 아니면 조용히 넘어가지 않고 IllegalArgumentException")
    void invalidBudgetIsRejected(String value) {
        assertThrows(IllegalArgumentException.class,
                () -> AgentSpawner.maxBudgetFrom(Map.of(AgentSpawner.MAX_BUDGET_ENV, value)::get));
        assertThrows(IllegalArgumentException.class, () -> new AgentSpawner("/opt/claude", "auto", value));
    }

    @Test
    @DisplayName("AO-4 보조: 빈 실행 파일·권한 모드를 거부한다")
    void constructorRejectsBlankValues() {
        assertThrows(IllegalArgumentException.class, () -> new AgentSpawner(" ", "auto"));
        assertThrows(IllegalArgumentException.class, () -> new AgentSpawner("claude", ""));
        assertThrows(IllegalArgumentException.class, () -> new AgentSpawner("claude", "auto", null));
    }

    // --- spawn ---

    @Test
    @DisplayName("AO-4#2 spawn은 종료코드·stdout·stderr·PID를 돌려준다")
    void spawnReturnsExitCodeOutputsAndPid() throws IOException {
        Path cwd = Files.createDirectory(tmp.resolve("work")).toRealPath();
        Path exe = fake("""
                printf '%s\\n' "$@"
                pwd
                echo oops >&2
                exit 7""");

        AgentResult result = spawner(exe).spawn("implementer", cwd, "hello world", TIMEOUT);

        assertEquals(7, result.exitCode());
        assertEquals(
                "-p\nhello world\n--permission-mode\nacceptEdits\n--permission-prompts\nnone\n"
                        + "--output-format\njson\n--max-budget-usd\n1.00\n--disallowedTools\nBash(git push:*)\n"
                        + cwd + "\n",
                result.stdout());
        assertEquals("oops\n", result.stderr());
        assertFalse(result.timedOut());
        assertTrue(result.pid() > 0);
        assertTrue(result.duration().compareTo(Duration.ZERO) > 0);
    }

    @Test
    @DisplayName("AO-4#2 start는 완료 전에 PID를 노출한다")
    void startExposesPidBeforeCompletion() throws IOException {
        Path exe = fake("sleep 0.3; echo done");

        SpawnedAgent agent = spawner(exe).start("implementer", tmp, "p", TIMEOUT);

        assertTrue(agent.process().isAlive(), "start 직후 프로세스는 살아 있어야 레지스트리가 추적할 수 있다");
        assertEquals("implementer", agent.role());
        AgentResult result = agent.await();
        assertEquals(agent.pid(), result.pid());
        assertEquals("done\n", result.stdout());
        assertFalse(agent.process().isAlive());
        assertEquals(result, agent.await());
    }

    @Test
    @DisplayName("AO-4#2 대기·stdout·stderr 소비 스레드는 virtual thread다")
    void startWaitsAndDrainsOnVirtualThreads() throws Exception {
        // Thread.getAllStackTraces()는 virtual thread를 빼므로, virtual thread까지 담는 JSON 스레드 덤프로 확인한다
        Path exe = fake("sleep 30");
        SpawnedAgent agent = spawner(exe).start("implementer", tmp, "p", TIMEOUT);
        try {
            Path dump = tmp.resolve("threads.json");
            ManagementFactory.getPlatformMXBean(HotSpotDiagnosticMXBean.class)
                    .dumpThreads(dump.toString(), HotSpotDiagnosticMXBean.ThreadDumpFormat.JSON);
            String json = Files.readString(dump);

            for (String prefix : List.of("agent-wait-", "agent-stdout-", "agent-stderr-")) {
                String name = prefix + agent.pid();
                assertEquals(Optional.of(true), isVirtual(json, name), name + " 스레드가 virtual이어야 한다");
            }
            // 판별 로직 자체의 확인: 테스트를 돌리는 플랫폼 스레드는 virtual로 읽히면 안 된다
            assertEquals(Optional.of(false), isVirtual(json, Thread.currentThread().getName()));
        } finally {
            AgentSpawner.terminate(agent.process());
            agent.await();
        }
    }

    @Test
    @DisplayName("AO-4 보조: stdin을 닫아 EOF를 보게 한다")
    void spawnClosesStdinSoReadersSeeEof() throws IOException {
        Path exe = fake("cat; echo eof");

        AgentResult result = spawner(exe).spawn("implementer", tmp, "p", Duration.ofSeconds(2));

        assertFalse(result.timedOut(), "stdin이 열려 있으면 cat이 영원히 기다린다");
        assertEquals("eof\n", result.stdout());
    }

    @Test
    @DisplayName("AO-4 보조: 큰 출력도 막히지 않고 양쪽 스트림을 비운다")
    void spawnDrainsLargeOutputOnBothStreamsWithoutBlocking() throws IOException {  // ---- 4
        // 파이프 버퍼(64KiB 안팎)를 훨씬 넘는 양을 stdout·stderr 양쪽에 쓴다
        Path exe = fake("head -c 1048576 /dev/zero | tr '\\0' a; head -c 1048576 /dev/zero | tr '\\0' b >&2");

        AgentResult result = spawner(exe).spawn("implementer", tmp, "p", TIMEOUT);

        assertFalse(result.timedOut());
        assertEquals(0, result.exitCode());
        assertEquals(1048576, result.stdout().length());
        assertEquals(1048576, result.stderr().length());
    }

    @Test
    @DisplayName("AO-4 보조: 0 이하 타임아웃을 거부한다")
    void startRejectsNonPositiveTimeout() throws IOException {
        Path exe = fake("exit 0");

        assertThrows(IllegalArgumentException.class,
                () -> spawner(exe).start("implementer", tmp, "p", Duration.ZERO));
    }

    // --- timeout ---

    @Test
    @DisplayName("AO-4#3 타임아웃이면 프로세스와 자손을 모두 종료한다")
    void spawnTimeoutKillsProcessAndAllDescendants() throws IOException {  // ---- 5
        // 백그라운드 자식과 전경 자식을 하나씩 두고, 둘 다 30초 동안 버티게 한다
        Path pids = tmp.resolve("pids");
        Path exe = fake("""
                sleep 30 &
                echo $! > %s
                echo started
                sleep 30""".formatted(pids));

        AgentResult result = spawner(exe).spawn("implementer", tmp, "p", Duration.ofMillis(300));

        assertTrue(result.timedOut());
        assertNotEquals(0, result.exitCode());
        assertEquals("started\n", result.stdout(), "죽이기 전까지의 출력은 남는다");
        assertTrue(result.duration().compareTo(Duration.ofSeconds(2)) < 0, result.duration().toString());
        assertFalse(ProcessHandle.of(result.pid()).map(ProcessHandle::isAlive).orElse(false));
        long child = Long.parseLong(Files.readString(pids).strip());
        assertFalse(ProcessHandle.of(child).map(ProcessHandle::isAlive).orElse(false),
                "백그라운드 자식 sleep(pid " + child + ")이 남으면 안 된다");
    }

    @Test
    @DisplayName("AO-4#3 SIGTERM을 무시하면 SIGKILL로 강제 종료한다")
    void terminateForcesProcessThatIgnoresSigterm() throws IOException {  // ---- 6
        Path exe = fake("""
                trap '' TERM
                echo ready
                while :; do sleep 0.05; done""");

        AgentResult result = spawner(exe).spawn("implementer", tmp, "p", Duration.ofMillis(300));

        assertTrue(result.timedOut());
        assertFalse(ProcessHandle.of(result.pid()).map(ProcessHandle::isAlive).orElse(false),
                "SIGTERM을 무시해도 유예 후 SIGKILL로 끝나야 한다");
    }
}

// ======== 노트 ========
// 1 virtual thread 여부는 JSON 스레드 덤프로
//   설명: Thread.getAllStackTraces()는 virtual thread를 빼므로, virtual thread까지 담는 JSON 스레드 덤프에서 이름으로 찾아 virtual 여부를 읽는다.
//   개념: virtual thread
// 2 프롬프트는 argv 원소 하나
//   설명: 따옴표 · 개행 · $가 있어도 셸을 거치지 않고 그대로 전달된다.
//   관련: AO-4#1
// 3 B4: 비용 상한 · push 금지는 늘 들어간다
//   설명: 어떤 생성자로 만들어도 --output-format json, --max-budget-usd, --disallowedTools Bash(git push:*)가 argv에 있다. --disallowedTools는 가변 인자라 맨 끝에 둔다.
//   관련: AO-33
// 4 큰 출력도 막히지 않는다
//   설명: 파이프 버퍼(64KiB 안팎)를 훨씬 넘는 양을 stdout · stderr 양쪽에 써도 프로세스가 멈추지 않아야 한다.
//   관련: AO-4
//   개념: 파이프 교착
// 5 타임아웃은 자손까지 종료
//   설명: 백그라운드 자식과 전경 자식을 하나씩 두고 둘 다 죽는지 본다.
//   관련: AO-4#3, AgentSpawner.terminate
// 6 SIGTERM을 무시하면 SIGKILL
//   설명: 유예 뒤에도 살아 있는 프로세스는 destroyForcibly로 강제 종료된다.
//   관련: AO-4#3
