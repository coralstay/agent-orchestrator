// ---
// title: WorktreeManager
// description: 태스크별 git worktree와 task/<id> 브랜치를 만들고 지우는 관리자
// authors: [coralstay]
// license: AGPL-3.0-only
// status: draft
// created_date: '2026-11-06'
// updated_date: '2026-11-06'
// ---
// [왜] 에이전트끼리 같은 작업 트리에서 파일이 섞이면 태스크 = 파일 계층이 무너진다(AO-3, decision-3, 최상위 P7).
// [동작] 입력: 저장소 · 카드 ID → 처리: <parent>/<repo>-wt/<ID> 워크트리와 task/<ID> 브랜치를 main HEAD 에서 만들거나 지움 → 출력: 워크트리 경로
// [확인] WorktreeManagerTest 7개 · WorktreeManagerArgsTest 1개, 커버리지 100%.
// [한계] 미커밋 변경이 남은 워크트리는 강제로 지우지 않는다(사람이 판단). 브랜치 이름은 task/<ID> 고정이다(훅의 브랜치 확인과 맞추려고).
package com.coralstay.orchestrator.workspace;

import com.coralstay.orchestrator.backlog.BacklogClient;
import com.coralstay.orchestrator.backlog.BacklogClient.ProcessResult;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import java.util.regex.Pattern;

/**
 * 태스크별 git worktree를 만들고 지운다 (decision-3).
 *
 * <p>태스크 {@code AO-3}이면 저장소 {@code <parent>/<repo>} 옆에 {@code <parent>/<repo>-wt/AO-3} 디렉토리와
 * {@code task/AO-3} 브랜치를 만든다. 브랜치명은 git-logbook {@code Task-Id} 추출 규칙과 claude-code-agile-hooks 브랜치 확인을
 * 함께 만족한다.
 */
public final class WorktreeManager {

    /** git 명령이 실패했거나 전제(경로·브랜치 부재)가 깨졌을 때. */
    public static final class WorktreeException extends RuntimeException {
        public WorktreeException(String message) {
            super(message);
        }
    }

    /** 경로 조작을 막으려고 태스크 ID는 영숫자·하이픈·밑줄만 허용한다. */
    private static final Pattern TASK_ID = Pattern.compile("[A-Za-z0-9][A-Za-z0-9_-]*");  // ---- 1

    private final Path repoRoot;
    private final Function<List<String>, ProcessResult> executor;

    /**
     * @param repoRoot 메인 워킹트리 루트
     * @param executor repoRoot에서 명령을 실행하는 실행기 (운영은 {@link #forRepo(Path)})
     */
    public WorktreeManager(Path repoRoot, Function<List<String>, ProcessResult> executor) {
        this.repoRoot = repoRoot.toAbsolutePath().normalize();
        this.executor = Objects.requireNonNull(executor);
    }

    /** repoRoot에서 실제 git을 실행하는 관리자. */
    public static WorktreeManager forRepo(Path repoRoot) {
        return new WorktreeManager(repoRoot, BacklogClient.processExecutor(repoRoot));
    }

    /** {@code <parent>/<repo>-wt/<taskId>}. */
    public Path worktreePath(String taskId) {
        requireValid(taskId);
        return repoRoot.resolveSibling(repoRoot.getFileName() + "-wt").resolve(taskId);  // ---- 2
    }

    /** {@code task/<taskId>}. */
    public static String branchName(String taskId) {
        requireValid(taskId);
        return "task/" + taskId;  // ---- 3
    }

    /**
     * {@code git worktree add -b task/<id> <path>}를 실행하고 만든 경로를 돌려준다.
     *
     * <p>경로나 브랜치가 이미 있으면 아무것도 바꾸지 않고 {@link WorktreeException}을 던진다. git은 빈 디렉토리에는
     * 그대로 worktree를 만들어 버리므로 경로는 직접 확인한다.
     */
    public Path create(String taskId) {
        Path path = worktreePath(taskId);
        String branch = branchName(taskId);
        if (Files.exists(path, LinkOption.NOFOLLOW_LINKS)) {  // ---- 4
            throw new WorktreeException("worktree 경로가 이미 있습니다: " + path);
        }
        if (executor.apply(List.of("git", "rev-parse", "--verify", "--quiet", "refs/heads/" + branch))
                        .exitCode() == 0) {
            throw new WorktreeException("브랜치가 이미 있습니다: " + branch);
        }
        git("worktree", "add", "-b", branch, path.toString());
        return path;
    }

    /**
     * {@code git worktree remove <path>} 후 {@code git worktree prune}. 브랜치는 남긴다.
     *
     * <p>{@code --force}를 쓰지 않으므로 미커밋 변경이 있으면 {@link WorktreeException}으로 실패하고 worktree는 그대로
     * 남는다 — 부분 작업 상태는 사람이 판단한다(RFC 07절). 디렉토리가 이미 없으면 remove를 건너뛰고 prune만 한다.
     */
    public void remove(String taskId) {
        Path path = worktreePath(taskId);
        if (Files.exists(path, LinkOption.NOFOLLOW_LINKS)) {
            git("worktree", "remove", path.toString());  // ---- 5
        }
        git("worktree", "prune");
    }

    private ProcessResult git(String... args) {
        List<String> command = new ArrayList<>(List.of("git"));
        command.addAll(List.of(args));
        ProcessResult result = executor.apply(command);
        if (result.exitCode() != 0) {
            throw new WorktreeException(String.join(" ", command)
                    + " 실패(exit " + result.exitCode() + "): " + result.stderr().strip());
        }
        return result;
    }

    private static void requireValid(String taskId) {
        if (taskId == null || !TASK_ID.matcher(taskId).matches()) {
            throw new IllegalArgumentException("태스크 ID 형식이 아닙니다: " + taskId);
        }
    }
}

// ======== 노트 ========
// 1 태스크 ID 허용 문자
//   설명: 영숫자 · 하이픈 · 밑줄만 허용한다. ID가 경로와 브랜치 이름으로 쓰이므로 경로 조작(../ 등)을 여기서 막는다.
//   관련: decision-3
//   개념: 경로 조작 방어
// 2 worktree는 저장소 옆 -wt 디렉토리
//   설명: <parent>/<repo>-wt/<id>에 둔다. 저장소 안에 두지 않아 메인 작업 트리를 더럽히지 않는다.
//   관련: decision-3
// 3 브랜치 이름 task/<id>
//   설명: git-logbook의 Task-Id 추출 규칙과 claude-code-agile-hooks의 브랜치 확인을 함께 만족하는 이름이다. 오케스트레이터의 착수 판정도 이 이름의 브랜치 존재를 본다.
//   관련: BacklogClient.hasUnmergedTaskBranch, decision-14
// 4 이미 있으면 아무것도 바꾸지 않고 실패
//   설명: git은 빈 디렉토리에는 그대로 worktree를 만들어 버리므로 경로를 직접 확인한다. 브랜치도 확인해 둘 중 하나라도 있으면 WorktreeException이다.
//   관련: WorktreeManagerTest
// 5 --force를 쓰지 않는다
//   설명: 미커밋 변경이 있으면 remove가 실패하고 worktree가 그대로 남는다. 부분 작업 상태는 사람이 판단한다. 브랜치도 남겨 둔다.
//   관련: RFC 07절
//   개념: 안전한 회수
