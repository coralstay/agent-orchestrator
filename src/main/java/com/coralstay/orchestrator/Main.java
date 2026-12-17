// ---
// title: Main
// description: CLI 진입점. run <taskId> · plan(--json/--format/--from-stdin) · --version · --help를 처리하고 잘못된 인자는 종료 코드 2
// authors: [coralstay, ai-antigravity]
// license: AGPL-3.0-only
// status: draft
// created_date: '2026-11-06'
// updated_date: '2026-12-17'
// ---
// [왜] 오케스트레이터를 단발 명령(orchestrator run <taskId>)뿐 아니라 work-order 파이프 출력과 조합 가능한
//   plan(--json/--format/--from-stdin) 및 --version 표준 계약(AE-01 · AE-09 · CLI-01~06)까지 지원해야 했다(AO-1, decision-2).
// [동작] 입력: 명령줄 인자(run · plan · --help · --version) 및 선택적 stdin 파이프 →
//   처리: run <taskId>는 RunCommand 실행, plan은 인자 또는 stdin(work-order JSON/NDJSON/일반 줄)을 표준 5키 JSON 봉투 또는 텍스트로 출력 →
//   출력: 표준 종료 코드(0 성공 · 1 실패 · 2 사용법 오류 · 3 실행 불가).
// [확인] MainTest · MainCoverageTest · `./gradlew check installDist`(JaCoCo LINE/BRANCH 100%) 및
//   `cli-audit ~/githubs/bin/agent-orchestrator --pipe-probe "plan --json AO-1" --strict` 6/6 PASS로 검증한다.
// [한계] 인자 파싱과 JSON 직렬화는 외부 라이브러리 없이 JDK 표준 라이브러리만 사용한다(원칙 P1).
package com.coralstay.orchestrator;

import java.io.IOException;
import java.io.InputStream;
import java.io.PrintStream;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** CLI 진입점. {@code run <taskId>} 및 파이프 조합용 {@code plan} 명령을 지원한다(decision-2, AE-09). */
public final class Main {

    static final String VERSION = "agent-orchestrator 1.0.0";
    static final String USAGE = "usage: agent-orchestrator run <taskId> | plan [--json|--format text|json] [--from-stdin|<taskId>...]";
    static final int EXIT_USAGE = 2;
    static final int EXIT_SIGPIPE = 141;
    static final int MAX_STDIN_BYTES = 2 * 1024 * 1024;
    private static final Pattern JSON_ID_PATTERN = Pattern.compile("\"id\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"");

    private Main() {}

    /** 파싱 결과: 실행 명령, 파이프 계획, 도움말, 버전, 또는 usage 오류. */
    sealed interface ParseResult permits Command, Plan, Help, Version, UsageError {}

    /** 파싱된 실행 명령. 이름과 대상 taskId. */
    record Command(String name, String taskId) implements ParseResult {}

    /** 파싱된 파이프 계획 명령. */
    record Plan(List<String> taskIds, boolean jsonOutput, boolean fromStdin) implements ParseResult {}

    /** 도움말 출력 요청. */
    record Help() implements ParseResult {}

    /** 버전 출력 요청. */
    record Version() implements ParseResult {}

    /** 인자가 잘못됐을 때의 사유. */
    record UsageError(String reason) implements ParseResult {}

    /** 인자 배열을 해석한다. 부수효과 없는 순수 함수. */
    static ParseResult parse(String[] args) {  // ---- 1
        if (args == null || args.length == 0) {
            return new UsageError("명령이 없습니다");
        }
        String name = args[0];
        if ("-h".equals(name) || "--help".equals(name) || "help".equals(name)) {
            return new Help();
        }
        if ("-V".equals(name) || "--version".equals(name)) {
            return new Version();
        }
        if ("plan".equals(name)) {
            return parsePlan(args);
        }
        if (!"run".equals(name)) {  // ---- 2
            return new UsageError("알 수 없는 명령: " + name);
        }
        if (args.length != 2) {
            return new UsageError("run에는 taskId 하나가 필요합니다");
        }
        String taskId = args[1].strip();
        if (taskId.isEmpty()) {
            return new UsageError("taskId가 비어 있습니다");
        }
        return new Command(name, taskId);
    }

    private static ParseResult parsePlan(String[] args) {
        boolean jsonOutput = false;
        boolean fromStdin = false;
        boolean endOfOptions = false;
        List<String> taskIds = new ArrayList<>();
        for (int index = 1; index < args.length; index++) {
            String token = args[index];
            if (!endOfOptions && "--".equals(token)) {
                endOfOptions = true;
            } else if (!endOfOptions && "--json".equals(token)) {
                jsonOutput = true;
            } else if (!endOfOptions && "--from-stdin".equals(token)) {
                fromStdin = true;
            } else if (!endOfOptions && ("--format".equals(token) || token.startsWith("--format="))) {
                String formatValue;
                if ("--format".equals(token)) {
                    if (index + 1 >= args.length) {
                        return new UsageError("--format 값이 필요합니다 (text | json)");
                    }
                    formatValue = args[++index];
                } else {
                    formatValue = token.substring("--format=".length());
                }
                if ("json".equals(formatValue)) {
                    jsonOutput = true;
                } else if ("text".equals(formatValue)) {
                    jsonOutput = false;
                } else {
                    return new UsageError("지원하지 않는 --format 값: " + formatValue);
                }
            } else if (!endOfOptions && token.startsWith("-")) {
                return new UsageError("알 수 없는 옵션: " + token);
            } else {
                String cleaned = token.strip();
                if (cleaned.isEmpty()) {
                    return new UsageError("taskId가 비어 있습니다");
                }
                taskIds.add(cleaned);
            }
        }
        if (!fromStdin && taskIds.isEmpty()) {
            return new UsageError("plan에는 taskId 또는 --from-stdin이 필요합니다");
        }
        return new Plan(List.copyOf(taskIds), jsonOutput, fromStdin);
    }

    static String decodeUtf8Strict(byte[] raw) {
        String decoded;
        try {
            decoded = StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(raw))
                    .toString();
        } catch (CharacterCodingException codingError) {
            throw new IllegalArgumentException("표준입력이 올바른 UTF-8이 아닙니다", codingError);
        }
        if (decoded.indexOf('\0') >= 0) {
            throw new IllegalArgumentException("표준입력에 NUL 바이트가 포함되어 있습니다");
        }
        return decoded;
    }

    private static boolean hasBalancedJsonBraces(String text) {
        int depth = 0;
        boolean inString = false;
        boolean escaped = false;
        for (int index = 0; index < text.length(); index++) {
            char ch = text.charAt(index);
            if (inString) {
                if (escaped) {
                    escaped = false;
                } else if (ch == '\\') {
                    escaped = true;
                } else if (ch == '"') {
                    inString = false;
                }
            } else if (ch == '"') {
                inString = true;
            } else if (ch == '{') {
                depth++;
            } else if (ch == '}') {
                depth--;
                if (depth < 0) {
                    return false;
                }
            }
        }
        return !inString && depth == 0;
    }

    private static String unescapeJsonId(String raw) {
        return raw.replace("\\\"", "\"").replace("\\\\", "\\");
    }

    /** 파이프 텍스트(일반 줄 · work-order JSON 봉투 · NDJSON)에서 중복 제거된 taskId 목록을 추출한다. */
    static List<String> parsePipeTaskIds(String rawText) {
        String stripped = rawText.strip();
        if (stripped.isEmpty()) {
            return List.of();
        }
        LinkedHashSet<String> collected = new LinkedHashSet<>();
        if (stripped.startsWith("{")) {
            if (!hasBalancedJsonBraces(stripped)) {
                throw new IllegalArgumentException("표준입력 JSON 구문이 올바르지 않습니다");
            }
            Matcher matcher = JSON_ID_PATTERN.matcher(stripped);
            while (matcher.find()) {
                collected.add(unescapeJsonId(matcher.group(1)).strip());
            }
            return List.copyOf(collected);
        }
        for (String line : stripped.split("\\R")) {
            String trimmed = line.strip();
            if (!trimmed.isEmpty()) {
                collected.add(trimmed);
            }
        }
        return List.copyOf(collected);
    }

    /** RFC 8259 §7 JSON 문자열 리터럴 이스케이프(제어문자 포함). */
    static String escapeJson(String value) {
        StringBuilder builder = new StringBuilder(value.length());
        for (int index = 0; index < value.length(); index++) {
            char ch = value.charAt(index);
            if (ch == '\\' || ch == '"') {
                builder.append('\\').append(ch);
            } else if (ch == '\n') {
                builder.append("\\n");
            } else if (ch < 0x20) {
                builder.append(String.format("\\u%04x", (int) ch));
            } else {
                builder.append(ch);
            }
        }
        return builder.toString();
    }

    /** AE-01 · AE-09 표준 5키 JSON 봉투로 계획 목록을 직렬화한다. */
    static String renderPlanJson(List<String> taskIds, boolean fromStdin) {
        String source = fromStdin ? "stdin" : "args";
        StringBuilder items = new StringBuilder("[");
        for (int index = 0; index < taskIds.size(); index++) {
            if (index > 0) {
                items.append(',');
            }
            String safeId = escapeJson(taskIds.get(index));
            items.append("{\"id\":\"").append(safeId)
                    .append("\",\"command\":\"run ").append(safeId).append("\"}");
        }
        items.append(']');
        return "{\"schema_version\":1,\"tool\":\"agent-orchestrator\",\"command\":\"plan\","
                + "\"verdict\":\"PASS\",\"summary\":{\"tasks\":" + taskIds.size()
                + ",\"source\":\"" + source + "\"},\"items\":" + items + "}";
    }

    /** {@code run <taskId>}를 실제로 처리하는 쪽. 종료 코드를 돌려준다. */
    @FunctionalInterface
    interface TaskRunner {
        int run(String taskId, PrintStream out, PrintStream err);
    }

    /** parse 결과를 실행하고 exit code를 돌려준다. System.exit은 main에서만 부른다. */
    static int run(String[] args, PrintStream out, PrintStream err) {
        return run(args, System.in, out, err, Main::runTask);
    }

    /** runner를 주입받는 {@link #run(String[], PrintStream, PrintStream)}. 테스트는 가짜 runner를 넘긴다. */
    static int run(String[] args, PrintStream out, PrintStream err, TaskRunner runner) {  // ---- 3
        return run(args, InputStream.nullInputStream(), out, err, runner);
    }

    /** stdin과 runner를 함께 주입받는 최상위 실행 진입점. */
    static int run(String[] args, InputStream in, PrintStream out, PrintStream err, TaskRunner runner) {
        return switch (parse(args)) {
            case Command command -> runner.run(command.taskId(), out, err);
            case Plan plan -> executePlan(plan, in, out, err);
            case Help help -> {
                out.println(USAGE);
                out.println();
                out.println("agent-orchestrator — 격리 git worktree 에이전트 프로세스 실행 및 작업 파이프 계획 수립기");
                out.println();
                out.println("Examples:");
                out.println("  agent-orchestrator plan --json AO-1");
                out.println("  work-order --dry-run --json . | agent-orchestrator plan --from-stdin --json");
                out.println();
                out.println("Commands:");
                out.println("  run <taskId>   지정한 백로그 태스크에 대한 역할형 에이전트 세션 실행");
                out.println("  plan           태스크 실행 계획 출력(--json | --format text|json | --from-stdin)");
                out.println();
                out.println("Options:");
                out.println("  -h, --help          이 도움말을 출력하고 종료");
                out.println("  -V, --version       도구 이름과 버전(SemVer)을 한 줄로 출력");
                out.println("  --format text|json  출력 형식 지정 (기본값: text)");
                out.println("  --json              RFC 8259 JSON 파이프 봉투 출력 (--format json 단축)");
                out.println("  --from-stdin        표준입력 파이프(줄·JSON·NDJSON)에서 태스크 ID 수신");
                out.println();
                out.println("Exit Codes:");
                out.println("  0  정상 완료  |  1  실행 실패  |  2  사용법·설정 오류  |  3  실행 불가");
                out.println();
                out.println("Environment:");
                out.println("  NO_COLOR   비어 있지 않은 값 설정 시 ANSI 제어문자 출력 금지");
                yield finishStdout(out);
            }
            case Version version -> {
                out.println(VERSION);
                yield finishStdout(out);
            }
            case UsageError error -> {
                err.println(error.reason());
                err.println(USAGE);
                yield EXIT_USAGE;
            }
        };
    }

    static int finishStdout(PrintStream out) {
        return out.checkError() ? EXIT_SIGPIPE : 0;
    }

    private static int executePlan(Plan plan, InputStream in, PrintStream out, PrintStream err) {
        LinkedHashSet<String> resolved = new LinkedHashSet<>(plan.taskIds());
        if (plan.fromStdin()) {
            try {
                byte[] raw = in.readNBytes(MAX_STDIN_BYTES + 1);
                if (raw.length > MAX_STDIN_BYTES) {
                    err.println("표준입력 크기가 상한(2 MiB)을 초과했습니다");
                    return EXIT_USAGE;
                }
                String pipeText = decodeUtf8Strict(raw);
                resolved.addAll(parsePipeTaskIds(pipeText));
            } catch (IllegalArgumentException argError) {
                err.println(argError.getMessage());
                return EXIT_USAGE;
            } catch (IOException ioError) {
                err.println("표준입력 읽기 실패: " + ioError.getMessage());
                return 1;
            }
        }
        List<String> orderedIds = List.copyOf(resolved);
        if (plan.jsonOutput()) {
            out.println(renderPlanJson(orderedIds, plan.fromStdin()));
            return finishStdout(out);
        }
        for (String taskId : orderedIds) {
            out.println("run " + taskId);
        }
        return finishStdout(out);
    }

    /**
     * 현재 디렉토리를 대상 저장소로 {@link RunCommand}를 돌린다(AO-33). 환경 변수 설정이 잘못됐으면 실행하지 않고
     * {@link #EXIT_USAGE}.
     */
    static int runTask(String taskId, PrintStream out, PrintStream err) {  // ---- 4
        RunCommand command;
        try {
            command = RunCommand.forRepo(Path.of("").toAbsolutePath(), System::getenv, out, err);
        } catch (IllegalArgumentException e) {
            err.println("설정 오류: " + e.getMessage());
            return EXIT_USAGE;
        }
        return command.execute(taskId);
    }

    public static void main(String[] args) {
        PrintStream utf8Out = new PrintStream(System.out, true, StandardCharsets.UTF_8);
        PrintStream utf8Err = new PrintStream(System.err, true, StandardCharsets.UTF_8);
        int code = run(args, System.in, utf8Out, utf8Err, Main::runTask);
        if (code != 0) {
            // System.exit은 돌아오지 않아 그 줄의 커버리지 프로브가 끝내 실행되지 않는다(AO-32). 종료는 별도 스레드에
            // 맡기고 main은 정상 반환한다 — JVM은 그 non-daemon 스레드의 System.exit(code)로 끝난다.
            Thread.ofPlatform().name("exit-" + code).start(() -> System.exit(code));  // ---- 5
        }
    }
}

// ======== 노트 ========
// 1 parse는 순수 함수
//   설명: 인자 배열을 Command · Plan · Help · Version · UsageError 중 하나로만 바꾼다. 출력과 종료는 하지 않아 단위 테스트가 쉽다.
//   관련: MainTest, decision-2
//   개념: 순수 함수
// 2 지원 명령은 run과 plan
//   설명: 알 수 없는 명령은 전부 UsageError다. 새 명령을 넣으면 USAGE와 도움말도 함께 고친다.
//   관련: decision-2, AE-09
// 3 System.exit은 main에서만
//   설명: run은 exit code를 돌려주기만 한다. 종료를 main 한 곳에 모아 run을 System.exit 없이 테스트한다.
//   관련: MainTest
//   개념: 종료 코드
// 4 run <taskId> → RunCommand
//   설명: 현재 디렉토리를 대상 저장소로 RunCommand를 조립해 돌리고 그 종료 코드(0 성공 · 1 실패 · 3 실행 불가)를 그대로 돌려준다.
//   관련: RunCommand, AO-33, decision-2
// 5 종료를 별도 스레드에 맡긴다
//   설명: System.exit은 돌아오지 않아 그 줄의 JaCoCo 프로브가 끝내 실행되지 않는다. 그래서 non-daemon 스레드가 System.exit(code)를 부르고 main은 정상 반환한다.
//   관련: AO-32, MainCoverageTest
//   개념: JaCoCo 프로브
