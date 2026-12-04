// ---
// title: FourSectionsTest
// description: 저장소의 추적되는 java · py · sh 파일이 헤더 바로 아래 [왜] [동작] [확인] [한계] 4절을 갖는지 검증하는 테스트
// authors: [coralstay]
// license: AGPL-3.0-only
// status: draft
// created_date: '2026-12-04'
// updated_date: '2026-12-04'
// task: AO-36
// ---
// [왜] 파일을 열어도 왜 만들었고 어디까지 확인됐는지 몰라 카드 · 커밋을 뒤져야 했다(2026-11-30 유저 결정,
//   source-header decision-1). lint Q001 은 기본 경고라, 이 저장소에서 빠지면 바로 드러나게 고정한다.
// [동작] 준비: git ls-files 로 java · py · sh 목록 → 실행: 파일마다 닫는 헤더 줄 다음에 이어지는 `<접두사> [이름]`
//   절을 읽음 → 단언: 4절이 이 순서로 있다. 카드 Notes 에 검증 출력이 있는지도 본다
// [확인] 이 파일 자체. AO-36 에서 처음 실패를 본 뒤 35개 파일에 4절을 달고 통과(카드 Notes).
// [한계] 4절이 있는지 · 순서만 본다. 코드 줄이 그대로인지는 AO-36 때 한 번 비교했고(카드 Notes) 고정하지
//   않는다 — 이후의 정상 코드 변경을 막지 않으려고. 내용이 사실인지는 사람이 카드 근거로 확인한다.
// AO-36: 주석 4절 적용 — 소스 · 테스트 파일에 [왜] [동작] [확인] [한계]
package com.coralstay.orchestrator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** 저장소 루트(Gradle 테스트 작업 디렉토리)의 파일을 읽는다. */
class FourSectionsTest {

    private static final List<String> TAGS = List.of("왜", "동작", "확인", "한계");

    static String prefixOf(String path) {
        return path.endsWith(".java") ? "//" : "#";
    }

    /** 닫는 헤더 줄 다음에 이어지는 `<접두사> [이름]` 절 이름들. 이어지는 줄은 `<접두사>   `. 헤더가 없으면 빈 목록. */
    static List<String> sectionsAfterHeader(String text, String prefix) {
        String[] lines = text.split("\n", -1);
        int start = lines.length > 0 && lines[0].startsWith("#!") ? 1 : 0;
        String fence = prefix + " ---";
        List<String> tags = new ArrayList<>();
        if (start >= lines.length || !lines[start].equals(fence)) {
            return tags;
        }
        int end = start + 1;
        while (end < lines.length && !lines[end].equals(fence)) {
            end++;
        }
        Pattern head = Pattern.compile("^" + Pattern.quote(prefix) + " \\[([^\\]]+)\\]");
        for (int i = end + 1; i < lines.length; i++) {
            Matcher m = head.matcher(lines[i]);
            if (m.find()) {
                tags.add(m.group(1));
            } else if (tags.isEmpty() || !lines[i].startsWith(prefix + "   ")) {
                break;
            }
        }
        return tags;
    }

    static List<String> trackedSources() throws IOException, InterruptedException {
        Process git = new ProcessBuilder("git", "ls-files", "*.java", "*.py", "*.sh").redirectErrorStream(true).start();
        String out = new String(git.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        assertTrue(git.waitFor(30, TimeUnit.SECONDS));
        return out.lines().filter(l -> !l.isBlank() && !l.startsWith("references/")).toList();
    }

    // == AC/DoD ==

    @Test
    @DisplayName("AO-36#1 AO-36#B1 AO-36#3 추적되는 java · py · sh 파일은 헤더 바로 아래 [왜] [동작] [확인] [한계] 를 이 순서로 갖는다")
    void everyTrackedSourceHasTheFourSections() throws IOException, InterruptedException {
        List<String> missing = new ArrayList<>();
        for (String rel : trackedSources()) {
            String text = Files.readString(Path.of(rel), StandardCharsets.UTF_8);
            List<String> tags = sectionsAfterHeader(text, prefixOf(rel));
            if (tags.size() < TAGS.size() || !tags.subList(0, TAGS.size()).equals(TAGS)) {
                missing.add(rel);
            }
        }
        assertEquals(List.of(), missing);
    }

    @Test
    @DisplayName("AO-36#2 AO-36#B2 AO-36#D1 AO-36#D2 카드 Notes 에 코드 무변경 비교 · gradle · 커버리지 · lint 결과와 '미검증' 목록이 있다")
    void cardRecordsTheChecks() throws IOException {
        Path card;
        try (Stream<Path> s = Files.list(Path.of("backlog", "tasks"))) {
            card = s.filter(p -> p.getFileName().toString().startsWith("ao-36 - ")).findFirst().orElseThrow();
        }
        String text = Files.readString(card, StandardCharsets.UTF_8);
        for (String phrase : List.of("코드 무변경", "jacoco", "lint --strict", "미검증")) {
            assertTrue(text.contains(phrase), phrase);
        }
    }

    // == Coverage ==

    @Test
    void sectionsAfterHeaderHandlesShebangContinuationAndMissingHeader() {
        String sh = "#!/bin/sh\n# ---\n# title: x\n# ---\n# [왜] a\n#   b\n# [동작] c\nx=1\n";
        assertEquals(List.of("왜", "동작"), sectionsAfterHeader(sh, "#"));
        assertEquals(List.of(), sectionsAfterHeader("package x;\n", "//"));
        assertEquals(List.of("왜"), sectionsAfterHeader("// ---\n// ---\n// [왜] a\n//  bad\n", "//"));
        assertEquals("//", prefixOf("A.java"));
        assertEquals("#", prefixOf("a.py"));
    }
}
