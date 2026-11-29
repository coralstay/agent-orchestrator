// ---
// title: ReferencesAppendixTest
// description: 부록 참고 문헌에 1차 논문 14편이, 2차 색인에 그 논문들이 참고한 문헌이 링크로만 들어 있고 원문 PDF는 저장소에 없는지 검증하는 테스트
// authors: [coralstay]
// license: AGPL-3.0-only
// status: draft
// created_date: '2026-11-29'
// updated_date: '2026-11-29'
// task: AO-34
// ---
// AO-34: 참고 문헌 — 1차 논문 14편과 그 참고 문헌을 부록에 넣는다(원문은 로컬 references/ 에만, 저장소에는 링크만).
package com.coralstay.orchestrator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** 저장소 루트(Gradle 테스트 작업 디렉토리)의 design/ 문서를 읽는다. */
class ReferencesAppendixTest {

    private static final Path DESIGN = Path.of("design");
    private static final Path APPENDIX = DESIGN.resolve("부록-참고-문헌.md");
    private static final Path SECONDARY = DESIGN.resolve("참고-문헌-2차.md");
    private static final List<String> PRIMARY = List.of( // ---- 1
            "2512.08296", "2611.06946", "2607.14890", "2609.01481", "2605.25665", "2609.00006", "2606.10106",
            "2606.06324", "2604.15075", "2603.21489", "2610.02488", "2603.25928", "2403.15852", "2509.13942");
    private static final int MIN_SECONDARY_ROWS = 500;

    private static String read(Path path) throws IOException {
        return Files.readString(path, StandardCharsets.UTF_8);
    }

    static long tableRows(String text) {
        return text.lines().filter(l -> l.startsWith("| ") && !l.startsWith("| ---")).count();
    }

    // == AC/DoD ==

    @Test
    @DisplayName("AO-34#1 AO-34#B1 부록에 1차 논문 14편이 arXiv 링크와 함께 있고, 김유빈님 논문(2512.08296)은 [54] 이어받기 행을 유지한다")
    void appendixListsPrimaryPapers() throws IOException {
        String text = read(APPENDIX);
        for (String id : PRIMARY) {
            assertTrue(text.contains("https://arxiv.org/abs/" + id), id);
        }
        assertTrue(text.contains("| [54] | Kim et al."));
        assertTrue(text.contains("Yubin Kim"));
    }

    @Test
    @DisplayName("AO-34#2 2차 색인에 1차 논문이 참고한 문헌이 인용 횟수 · 인용한 1차 논문 열과 함께 있다")
    void secondaryIndexListsCitedWorks() throws IOException {
        String text = read(SECONDARY);
        assertTrue(tableRows(text) >= MIN_SECONDARY_ROWS, () -> "rows=" + tableRows(text));
        assertTrue(text.contains("인용 횟수"));
        assertTrue(text.contains("인용한 1차 논문"));
        assertFalse(text.contains(".pdf)"), "2차 색인은 로컬 원문 PDF를 가리키지 않는다");
    }

    @Test
    @DisplayName("AO-34#2 AO-34#B2 AO-34#D2 저장소가 추적하는 파일에 원문 PDF가 없다(원문은 로컬 references/ 에만)")
    void noPdfIsTracked() throws IOException, InterruptedException {
        Process git = new ProcessBuilder("git", "ls-files").redirectErrorStream(true).start(); // ---- 2
        String out = new String(git.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        assertTrue(git.waitFor(30, TimeUnit.SECONDS));
        assertEquals(0, git.exitValue(), out);
        assertTrue(out.lines().noneMatch(l -> l.toLowerCase().endsWith(".pdf")), out);
    }

    @Test
    @DisplayName("AO-34#3 design/README 문서 목록에 2차 색인이 있고 부록이 '작성 전'이 아니다")
    void designReadmeListsSecondaryIndex() throws IOException {
        String readme = read(DESIGN.resolve("README.md"));
        assertTrue(readme.contains("참고-문헌-2차.md"));
        assertFalse(readme.contains("[참고 문헌](./부록-참고-문헌.md) | 작성 전"));
    }

    @Test
    @DisplayName("AO-34#4 AO-34#D1 이 테스트 자체가 AC · DoD 표식을 갖고 gradle test 로 돈다")
    void markersArePresent() throws IOException {
        String self = read(Path.of("src/test/java/com/coralstay/orchestrator/ReferencesAppendixTest.java"));
        for (String marker : List.of("AO-34#1", "AO-34#2", "AO-34#3", "AO-34#4", "AO-34#D1", "AO-34#D2")) {
            assertTrue(self.contains(marker), marker);
        }
    }

    // == Coverage ==

    @Test
    void tableRowsCountsBodyRowsOnly() {
        assertEquals(2, tableRows("| a | b |\n| --- | --- |\n| 1 | 2 |\ntext\n"));
    }
}

// ======== 노트 ========
// 1 1차 논문 14편
//   설명: 유저가 고른 논문(김유빈님 논문 포함)과 관련 논문의 arXiv 번호. 원문은 로컬 references/ 에, 색인은 references/README.md 에 있다.
//   관련: AO-34
// 2 git ls-files 로 추적 파일만 본다
//   설명: 로컬 references/ 는 .git/info/exclude 로 제외돼 있어 디스크에 PDF가 있어도 추적되지 않는다. 저장소가 공개라 원문을 커밋하면 재배포가 되므로, 추적 목록에 .pdf 가 없는지만 본다.
//   관련: AO-34, 최상위 design/참고-노트/README.md(저작권)
