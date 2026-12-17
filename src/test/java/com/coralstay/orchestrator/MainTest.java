// ---
// title: MainTest
// description: Main.parse의 run <taskId> 파싱과 usage 오류 테스트
// authors: [coralstay]
// license: AGPL-3.0-only
// status: draft
// created_date: '2026-11-06'
// updated_date: '2026-11-17'
// ---
// [왜] Main 를 바꿀 때 기존 동작 · 경계 조건이 깨지지 않았는지 기계로 지키려고(커버리지 100% 게이트, AO-32). Main 를 만든 이유는 그 소스의 [왜] 에 있다.
// [동작] 준비: 가짜 실행기 · 임시 디렉터리(필요하면 임시 git 저장소 · 셸 스크립트) → 실행: 대상 클래스의 공개 메서드 → 단언: 반환 값 · 예외 · 종료 코드 · 파일 상태
// [확인] 이 파일 자체 — 테스트 9개. 2026-12-04 ./gradlew test 통과 · JaCoCo 100%(AO-36 Notes).
// [한계] 실제 backlog CLI · claude 대신 주입한 가짜 실행기나 셸 스크립트를 쓰는 경우가 많다 — 실제 도구의 출력 변화는 덮지 않는다(실제 실행은 AO-33 SB-1 실측).
package com.coralstay.orchestrator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.coralstay.orchestrator.Main.Command;
import com.coralstay.orchestrator.Main.Plan;
import com.coralstay.orchestrator.Main.UsageError;
import com.coralstay.orchestrator.Main.Version;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class MainTest {

    @Test
    @DisplayName("AO-1#1 run <taskId>를 파싱해 taskId를 꺼낸다")
    void parsesRunWithTaskId() {
        var result = Main.parse(new String[] {"run", "AO-1"});  // ---- 1
        assertEquals(new Command("run", "AO-1"), result);
    }

    @Test
    @DisplayName("AO-1 보조: run 뒤 taskId가 없으면 UsageError")
    void runWithoutTaskIdIsUsageError() {
        assertInstanceOf(UsageError.class, Main.parse(new String[] {"run"}));
    }

    @Test
    @DisplayName("AO-1 보조: run 뒤 인자가 둘 이상이면 UsageError")
    void runWithExtraArgsIsUsageError() {
        assertInstanceOf(UsageError.class, Main.parse(new String[] {"run", "AO-1", "AO-2"}));
    }

    @Test
    @DisplayName("AO-1 보조: 공백 taskId는 UsageError")
    void blankTaskIdIsUsageError() {
        assertInstanceOf(UsageError.class, Main.parse(new String[] {"run", "  "}));
    }

    @Test
    @DisplayName("AO-1#2 인자가 없으면 UsageError")
    void noArgsIsUsageError() {
        assertInstanceOf(UsageError.class, Main.parse(new String[] {}));
    }

    @Test
    @DisplayName("AO-1#2 알 수 없는 명령이면 UsageError")
    void unknownCommandIsUsageError() {
        assertInstanceOf(UsageError.class, Main.parse(new String[] {"watch"}));
    }

    @ParameterizedTest(name = "{displayName} [{index}] args=\"{0}\"")
    @DisplayName("AO-1#2 잘못된 인자면 usage를 stderr에 출력하고 exit 2")
    @ValueSource(strings = {"", "watch AO-1", "run"})  // ---- 2
    void badArgsPrintUsageToStderrAndExit2(String line) {
        String[] args = line.isEmpty() ? new String[0] : line.split(" ");
        var out = new ByteArrayOutputStream();
        var err = new ByteArrayOutputStream();

        int code = Main.run(args, print(out), print(err));

        assertEquals(2, code);
        assertEquals("", out.toString(StandardCharsets.UTF_8));
        assertTrue(err.toString(StandardCharsets.UTF_8).contains(Main.USAGE));
    }

    @ParameterizedTest(name = "{displayName} [{index}] exit={0}")
    @DisplayName("AO-33#5 run <taskId>는 RunCommand 실행기에 taskId를 넘기고 그 종료 코드를 그대로 돌려준다")
    @ValueSource(ints = {0, 1, 3})
    void runDelegatesToTaskRunner(int exit) {  // ---- 3
        var out = new ByteArrayOutputStream();
        var err = new ByteArrayOutputStream();
        List<String> seen = new ArrayList<>();

        int code = Main.run(new String[] {"run", " AO-1 "}, print(out), print(err), (taskId, o, e) -> {
            seen.add(taskId);
            o.println("ran " + taskId);
            return exit;
        });

        assertEquals(exit, code);
        assertEquals(List.of("AO-1"), seen);
        assertEquals("ran AO-1", out.toString(StandardCharsets.UTF_8).strip());
    }

    @ParameterizedTest(name = "{displayName} [{index}] args=\"{0}\"")
    @DisplayName("AO-33#5 usage 오류는 실행기를 부르지 않고 그대로 exit 2")
    @ValueSource(strings = {"", "watch AO-1", "run", "run AO-1 AO-2"})
    void usageErrorNeverRunsTask(String line) {
        String[] args = line.isEmpty() ? new String[0] : line.split(" ");
        var err = new ByteArrayOutputStream();

        int code = Main.run(args, print(new ByteArrayOutputStream()), print(err), (taskId, o, e) -> {
            throw new AssertionError("실행기를 부르면 안 된다: " + taskId);
        });

        assertEquals(Main.EXIT_USAGE, code);
        assertTrue(err.toString(StandardCharsets.UTF_8).contains(Main.USAGE));
    }

    @ParameterizedTest
    @ValueSource(strings = {"-V", "--version"})
    @DisplayName("CLI-02 -V · --version은 버전을 stdout에 출력하고 exit 0")
    void versionPrintsSemverAndExitsZero(String flag) {
        assertInstanceOf(Version.class, Main.parse(new String[] {flag}));
        var out = new ByteArrayOutputStream();
        var err = new ByteArrayOutputStream();

        int code = Main.run(new String[] {flag}, print(out), print(err));

        assertEquals(0, code);
        assertEquals(Main.VERSION, out.toString(StandardCharsets.UTF_8).strip());
        assertEquals("", err.toString(StandardCharsets.UTF_8));
    }

    @Test
    @DisplayName("AE-09 plan 명령은 인자·--format·--json·--from-stdin 파싱 및 오류 분기를 정확히 처리한다")
    void planParsingAndOutputCoverAllBranches() {
        assertEquals(
                new Plan(List.of("AO-1", "AO-2"), true, false),
                Main.parse(new String[] {"plan", "--json", "AO-1", "AO-2"}));
        assertEquals(
                new Plan(List.of("AO-1"), false, false),
                Main.parse(new String[] {"plan", "--format", "text", "AO-1"}));
        assertEquals(
                new Plan(List.of("AO-1"), true, false),
                Main.parse(new String[] {"plan", "--format", "json", "AO-1"}));
        assertEquals(
                new Plan(List.of("-dash-id"), true, false),
                Main.parse(new String[] {"plan", "--format=json", "--", "-dash-id"}));
        assertEquals(
                new Plan(List.of("--not-opt"), false, false),
                Main.parse(new String[] {"plan", "--format=text", "--", "--not-opt"}));
        assertInstanceOf(UsageError.class, Main.parse(new String[] {"plan"}));
        assertInstanceOf(UsageError.class, Main.parse(new String[] {"plan", "--format"}));
        assertInstanceOf(UsageError.class, Main.parse(new String[] {"plan", "--format", "yaml", "AO-1"}));
        assertInstanceOf(UsageError.class, Main.parse(new String[] {"plan", "--unknown"}));
        assertInstanceOf(UsageError.class, Main.parse(new String[] {"plan", "   "}));

        var badUtf8Err = new ByteArrayOutputStream();
        assertEquals(Main.EXIT_USAGE, Main.run(
                new String[] {"plan", "--from-stdin", "--json"},
                new ByteArrayInputStream(new byte[] {(byte) 0xff, (byte) 0xfe}),
                print(new ByteArrayOutputStream()), print(badUtf8Err), (id, o, e) -> 0));
        assertTrue(badUtf8Err.toString(StandardCharsets.UTF_8).contains("UTF-8"));

        var nulErr = new ByteArrayOutputStream();
        assertEquals(Main.EXIT_USAGE, Main.run(
                new String[] {"plan", "--from-stdin", "--json"},
                new ByteArrayInputStream("a\0b".getBytes(StandardCharsets.UTF_8)),
                print(new ByteArrayOutputStream()), print(nulErr), (id, o, e) -> 0));
        assertTrue(nulErr.toString(StandardCharsets.UTF_8).contains("NUL"));

        for (String badJson : List.of("{bad", "{\"id\":\"unclosed", "{}}", "{\"id\":\"a\\\"}")) {
            var jsonErr = new ByteArrayOutputStream();
            assertEquals(Main.EXIT_USAGE, Main.run(
                    new String[] {"plan", "--from-stdin", "--json"},
                    new ByteArrayInputStream(badJson.getBytes(StandardCharsets.UTF_8)),
                    print(new ByteArrayOutputStream()), print(jsonErr), (id, o, e) -> 0));
            assertTrue(jsonErr.toString(StandardCharsets.UTF_8).contains("JSON"));
        }
        assertEquals(List.of("AO-\"1\"\\x"), Main.parsePipeTaskIds("{\"id\":\"AO-\\\"1\\\"\\\\x\"}"));

        var jsonOut = new ByteArrayOutputStream();
        int jsonCode = Main.run(new String[] {"plan", "--json", "AO-1", "AO-2"}, print(jsonOut), print(new ByteArrayOutputStream()));
        assertEquals(0, jsonCode);
        String jsonText = jsonOut.toString(StandardCharsets.UTF_8).strip();
        assertTrue(jsonText.contains("\"schema_version\":1"));
        assertTrue(jsonText.contains("\"tool\":\"agent-orchestrator\""));
        assertTrue(jsonText.contains("\"id\":\"AO-1\""));
        assertTrue(jsonText.contains("\"id\":\"AO-2\""));

        var textOut = new ByteArrayOutputStream();
        int textCode = Main.run(new String[] {"plan", "AO-1"}, print(textOut), print(new ByteArrayOutputStream()));
        assertEquals(0, textCode);
        assertEquals("run AO-1", textOut.toString(StandardCharsets.UTF_8).strip());

        String pipeJson = "{\"schema_version\":1,\"items\":[{\"id\":\"TASK-1\"},{\"id\":\"TASK-2\"}]}";
        var pipeOut = new ByteArrayOutputStream();
        int pipeCode = Main.run(
                new String[] {"plan", "--from-stdin", "--json"},
                new ByteArrayInputStream(pipeJson.getBytes(StandardCharsets.UTF_8)),
                print(pipeOut),
                print(new ByteArrayOutputStream()),
                (id, o, e) -> 0);
        assertEquals(0, pipeCode);
        String pipeRendered = pipeOut.toString(StandardCharsets.UTF_8);
        assertTrue(pipeRendered.contains("\"source\":\"stdin\""));
        assertTrue(pipeRendered.contains("\"id\":\"TASK-1\""));
        assertTrue(pipeRendered.contains("\"id\":\"TASK-2\""));

        assertEquals(List.of(), Main.parsePipeTaskIds("   "));
        assertEquals(List.of("T-1", "T-2"), Main.parsePipeTaskIds("T-1\n\nT-2\nT-1\n"));
        assertEquals("a\\\"b\\\\c\\nd\\u0009\\u000d", Main.escapeJson("a\"b\\c\nd\t\r"));

        InputStream failingStream = new InputStream() {
            @Override
            public int read() throws IOException {
                throw new IOException("broken stdin");
            }
        };
        var errOut = new ByteArrayOutputStream();
        int failCode = Main.run(
                new String[] {"plan", "--from-stdin", "--json"},
                failingStream,
                print(new ByteArrayOutputStream()),
                print(errOut),
                (id, o, e) -> 0);
        assertEquals(1, failCode);
        assertTrue(errOut.toString(StandardCharsets.UTF_8).contains("broken stdin"));

        byte[] oversized = new byte[Main.MAX_STDIN_BYTES + 1];
        var capErr = new ByteArrayOutputStream();
        int capCode = Main.run(
                new String[] {"plan", "--from-stdin", "--json"},
                new ByteArrayInputStream(oversized),
                print(new ByteArrayOutputStream()),
                print(capErr),
                (id, o, e) -> 0);
        assertEquals(Main.EXIT_USAGE, capCode);
        assertTrue(capErr.toString(StandardCharsets.UTF_8).contains("2 MiB"));

        PrintStream brokenOut = new PrintStream(new java.io.OutputStream() {
            @Override
            public void write(int b) throws IOException {
                throw new IOException("Broken pipe");
            }
        }, true, StandardCharsets.UTF_8);
        assertEquals(Main.EXIT_SIGPIPE, Main.run(new String[] {"--help"}, brokenOut, print(new ByteArrayOutputStream())));
    }

    private static PrintStream print(ByteArrayOutputStream sink) {
        return new PrintStream(sink, true, StandardCharsets.UTF_8);
    }
}

// ======== 노트 ========
// 1 AC #1: run <taskId> 파싱
//   설명: 진입점의 기본 계약: run 뒤 taskId 하나를 Command로 읽는다.
//   관련: AO-1#1
// 2 AC #2: 잘못된 인자는 stderr + exit 2
//   설명: usage 오류는 stdout에 아무것도 쓰지 않고 stderr에 usage를 쓰며 종료 코드 2다.
//   관련: AO-1#2
// 3 run은 RunCommand로 연결된다
//   설명: 테스트는 실행기를 가짜로 넘겨 taskId 전달과 종료 코드(0 · 1 · 3) 전파만 본다. 실제 RunCommand 연결은 MainCoverageTest가 별도 JVM으로 확인한다.
//   관련: AO-33, RunCommand
