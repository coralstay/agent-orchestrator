// ---
// title: ReferencesAppendixTest
// description: 부록 참고 문헌이 로컬 references/ 에 남긴 15편과 같은 집합이고, 지운 문헌 · 2차 색인 · 원문 PDF가 저장소에 없는지 검증하는 테스트
// authors: [coralstay]
// license: AGPL-3.0-only
// status: draft
// created_date: '2026-11-29'
// updated_date: '2026-11-29'
// task: AO-35
// ---
// [왜] 부록 참고 문헌을 로컬 원문 15편과 맞추고 공개 저장소에 원문 PDF 를 넣지 않기로 했다(AO-34 · 35).
// [동작] 준비: design/부록-참고-문헌.md · README → 실행: arXiv 번호 집합 · 뺀 문헌 · git ls-files 의 .pdf 를 읽음 → 단언: 15편 집합 일치, 뺀 것
//   · 2차 색인 · PDF 없음
// [확인] 이 파일 자체 — 테스트 5개. 2026-12-04 ./gradlew test 통과 · JaCoCo 100%(AO-36 Notes).
// [한계] 링크 · 번호만 본다 — 각 문헌의 연결 설명이 맞는지는 사람이 본다.
// AO-34: 참고 문헌 — 1차 논문과 그 참고 문헌을 부록에 넣는다(원문은 로컬 references/ 에만, 저장소에는 링크만).
// AO-35: 참고 문헌을 로컬에 남긴 15편 기준으로 줄이고 2차 색인을 지운다.
package com.coralstay.orchestrator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** 저장소 루트(Gradle 테스트 작업 디렉토리)의 design/ 문서를 읽는다. */
class ReferencesAppendixTest {

    private static final Path DESIGN = Path.of("design");
    private static final Path APPENDIX = DESIGN.resolve("부록-참고-문헌.md");
    private static final Path SECONDARY = DESIGN.resolve("참고-문헌-2차.md");
    private static final String OWN_SECTION = "## 이 저장소의 문헌";
    private static final Set<String> KEPT = Set.of( // ---- 1
            "2512.08296", "2404.04834", "2403.16971", "2511.03690", "2411.04468", "2611.06946", "2607.14890",
            "2609.01481", "2603.21489", "2604.15075", "2610.02488", "2405.15793", "2407.16741", "2503.13657",
            "2305.05176");
    private static final List<String> DROPPED = List.of( // ---- 2
            "2605.25665", "2609.00006", "2606.10106", "2606.06324", "2603.25928", "2403.15852", "2509.13942");
    private static final Pattern ARXIV_LINK = Pattern.compile("https://arxiv\\.org/abs/(\\d{4}\\.\\d{4,5})");

    private static String read(Path path) throws IOException {
        return Files.readString(path, StandardCharsets.UTF_8);
    }

    /** {@code ## 이 저장소의 문헌} 절(다음 {@code ## } 앞까지)의 arXiv 번호 집합. */
    static Set<String> ownSectionIds(String text) {
        int start = text.indexOf(OWN_SECTION);
        if (start < 0) {
            return Set.of();
        }
        int end = text.indexOf("\n## ", start + OWN_SECTION.length());
        String section = end < 0 ? text.substring(start) : text.substring(start, end);
        Set<String> ids = new TreeSet<>();
        Matcher m = ARXIV_LINK.matcher(section);
        while (m.find()) {
            ids.add(m.group(1));
        }
        return ids;
    }

    // == AC/DoD ==

    @Test
    @DisplayName("AO-35#1 AO-35#B1 AO-35#D2 이 저장소 문헌 표는 로컬 references/ 의 15편과 같은 집합이고, 김유빈님 논문은 [54] 이어받기 행을 유지한다")
    void ownSectionIsTheKeptFifteen() throws IOException {
        String text = read(APPENDIX);
        assertEquals(new TreeSet<>(KEPT), ownSectionIds(text));
        assertTrue(text.contains("| [54] | Kim et al."));
        assertTrue(text.contains("Yubin Kim"));
        assertTrue(text.contains("### 만들 때 참고"));
        assertTrue(text.contains("### 유저가 필요하다고 정한 것"));
    }

    @Test
    @DisplayName("AO-35#2 AO-35#B2 15편 밖으로 뺀 문헌은 부록에 없고 2차 색인 파일과 README 행도 없다")
    void droppedWorksAreGone() throws IOException {
        String text = read(APPENDIX);
        for (String id : DROPPED) {
            assertFalse(text.contains(id), id);
        }
        assertFalse(Files.exists(SECONDARY));
        assertFalse(text.contains("참고-문헌-2차"));
        assertFalse(read(DESIGN.resolve("README.md")).contains("참고-문헌-2차"));
    }

    @Test
    @DisplayName("AO-35#3 AO-35#D1 저장소가 추적하는 파일에 원문 PDF가 없다(원문은 로컬 references/ 에만)")
    void noPdfIsTracked() throws IOException, InterruptedException {
        Process git = new ProcessBuilder("git", "ls-files").redirectErrorStream(true).start(); // ---- 3
        String out = new String(git.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        assertTrue(git.waitFor(30, TimeUnit.SECONDS));
        assertEquals(0, git.exitValue(), out);
        assertTrue(out.lines().noneMatch(l -> l.toLowerCase().endsWith(".pdf")), out);
    }

    // == Coverage ==

    @Test
    void ownSectionIdsStopsAtTheNextSection() {
        String text = "x\n## 이 저장소의 문헌\n[a](https://arxiv.org/abs/1111.22222)\n## 다음\n[b](https://arxiv.org/abs/3333.44444)\n";
        assertEquals(Set.of("1111.22222"), ownSectionIds(text));
    }

    @Test
    void ownSectionIdsReadsToTheEndOrIsEmptyWithoutTheSection() {
        assertEquals(Set.of("1111.22222"), ownSectionIds("## 이 저장소의 문헌\nhttps://arxiv.org/abs/1111.22222\n"));
        assertEquals(Set.of(), ownSectionIds("## 다른 절\nhttps://arxiv.org/abs/1111.22222\n"));
    }
}

// ======== 노트 ========
// 1 남긴 15편
//   설명: 로컬 references/README.md 에 원문을 남긴 15편의 arXiv 번호다. 김유빈님 논문(2512.08296)과 ACM 문헌조사(2404.04834)는 유저가 필요하다고 정했고, AIOS · OpenHands SDK · Magentic-One 은 오케스트레이터를 만들 때 참고할 3편이다.
//   관련: AO-35
// 2 뺀 1차 7편
//   설명: AO-34 에서 넣었다가 15편 밖으로 뺀 문헌. 부록에 남지 않아야 한다. 서지는 git 이력(AO-34)에 남는다.
//   관련: AO-34, AO-35
// 3 git ls-files 로 추적 파일만 본다
//   설명: 로컬 references/ 는 .git/info/exclude 로 제외돼 있어 디스크에 PDF가 있어도 추적되지 않는다. 저장소가 공개라 원문을 커밋하면 재배포가 되므로, 추적 목록에 .pdf 가 없는지만 본다.
//   관련: AO-34, 최상위 design/참고-노트/README.md(저작권)
