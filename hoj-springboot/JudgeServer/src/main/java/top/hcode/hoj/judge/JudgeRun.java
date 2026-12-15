package top.hcode.hoj.judge;

import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import top.hcode.hoj.common.exception.SystemError;
import top.hcode.hoj.judge.entity.JudgeDTO;
import top.hcode.hoj.judge.entity.JudgeGlobalDTO;
import top.hcode.hoj.judge.entity.LanguageConfig;
import top.hcode.hoj.judge.task.*;
import top.hcode.hoj.pojo.dto.TestJudgeReq;
import top.hcode.hoj.pojo.dto.TestJudgeRes;
import top.hcode.hoj.pojo.entity.problem.Problem;
import top.hcode.hoj.util.Constants;
import top.hcode.hoj.util.JudgeUtils;
import jakarta.annotation.PreDestroy;

import jakarta.annotation.Resource;
import java.io.File;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * @Author: Himit_ZH
 * @Date: 2021/4/16 12:15
 * @Description: 判题流程解耦重构3.0，该类负责输入数据进入程序进行测评
 */
@Component
public class JudgeRun {

    @Resource
    private DefaultJudge defaultJudge;

    @Resource
    private SpecialJudge specialJudge;

    @Resource
    private InteractiveJudge interactiveJudge;

    @Resource
    private TestJudge testJudge;

    @Resource
    private LanguageConfigLoader languageConfigLoader;

    public List<JSONObject> judgeAllCase(Long submitId,
                                         Problem problem,
                                         String judgeLanguage,
                                         String testCasesDir,
                                         JSONObject testCasesInfo,
                                         String userFileId,
                                         String userFileContent,
                                         Boolean getUserOutput,
                                         String judgeCaseMode)
            throws SystemError, ExecutionException, InterruptedException {

        if (testCasesInfo == null) {
            throw new SystemError("The evaluation data of the problem does not exist", null, null);
        }

        JSONArray testcaseList = (JSONArray) testCasesInfo.get("testCases");

        // 默认给题目限制时间+200ms用来测评
        Long testTime = (long) problem.getTimeLimit() + 200;

        Constants.JudgeMode judgeMode = Constants.JudgeMode.getJudgeMode(problem.getJudgeMode());

        if (judgeMode == null) {
            throw new RuntimeException("The judge mode of problem " + problem.getProblemId() + " error:" + problem.getJudgeMode());
        }

        // 用户输出的文件夹
        String runDir = Constants.JudgeDir.RUN_WORKPLACE_DIR.getContent() + File.separator + submitId;

        LanguageConfig runConfig = languageConfigLoader.getLanguageConfigByName(judgeLanguage);
        LanguageConfig spjConfig = languageConfigLoader.getLanguageConfigByName("SPJ-" + problem.getSpjLanguage());
        LanguageConfig interactiveConfig = languageConfigLoader.getLanguageConfigByName("INTERACTIVE-" + problem.getSpjLanguage());

        final AbstractJudge abstractJudge = getAbstractJudge(judgeMode);

        JudgeGlobalDTO judgeGlobalDTO = JudgeGlobalDTO.builder()
                .problemId(problem.getId())
                .judgeMode(judgeMode)
                .userFileId(userFileId)
                .userFileContent(userFileContent)
                .runDir(runDir)
                .testTime(testTime)
                .maxMemory((long) problem.getMemoryLimit())
                .maxTime((long) problem.getTimeLimit())
                .maxStack(problem.getStackLimit())
                .testCaseInfo(testCasesInfo)
                .judgeExtraFiles(JudgeUtils.getProblemExtraFileMap(problem, "judge"))
                .runConfig(runConfig)
                .spjRunConfig(spjConfig)
                .interactiveRunConfig(interactiveConfig)
                .needUserOutputFile(getUserOutput)
                .removeEOLBlank(problem.getIsRemoveEndBlank())
                .isFileIO(problem.getIsFileIO())
                .ioReadFileName(problem.getIoReadFileName())
                .ioWriteFileName(problem.getIoWriteFileName())
                .build();


        boolean grouped = Constants.Contest.TYPE_OI.getCode().equals(problem.getType())
                && Constants.JudgeCaseMode.SUBTASK_LOWEST.getMode().equals(judgeCaseMode);
        boolean stopEarly = Constants.JudgeCaseMode.ERGODIC_WITHOUT_ERROR.getMode().equals(judgeCaseMode);
        List<Case> cases = new ArrayList<>(testcaseList.size());
        for (int i = 0; i < testcaseList.size(); i++) {
            cases.add(new Case(testcaseList.getJSONObject(i), i + 1, testCasesDir));
        }
        if (stopEarly) {
            List<JSONObject> results = new ArrayList<>();
            for (Case c : cases) {
                JSONObject result = executeOne(c.task(abstractJudge, judgeGlobalDTO));
                results.add(result);
                if (!Constants.Judge.STATUS_ACCEPTED.getStatus().equals(result.getInt("status"))) break;
            }
            return results;
        }
        if (!grouped) {
            return parallel(cases, c -> c.task(abstractJudge, judgeGlobalDTO));
        }

        // A group is one lane. Only its own first failed test can skip its remaining tests.
        Map<Integer, List<Case>> groups = new LinkedHashMap<>();
        for (Case c : cases) groups.computeIfAbsent(c.group, ignored -> new ArrayList<>()).add(c);
        List<List<JSONObject>> lanes = parallel(new ArrayList<>(groups.values()), group -> () -> {
            List<JSONObject> results = new ArrayList<>(group.size());
            boolean skip = false;
            for (Case c : group) {
                JSONObject result = skip ? c.skipped() : c.describe(abstractJudge.judge(c.dto, judgeGlobalDTO));
                results.add(result);
                Integer status = result.getInt("status");
                skip = !Constants.Judge.STATUS_ACCEPTED.getStatus().equals(status)
                        && !(Constants.Judge.STATUS_PARTIAL_ACCEPTED.getStatus().equals(status)
                        && result.getDouble("percentage", 0.0) > 0);
            }
            return results;
        });
        List<JSONObject> results = new ArrayList<>(cases.size());
        lanes.forEach(results::addAll);
        return results;
    }

    private final int window;
    private final ExecutorService pool;

    public JudgeRun(@Value("${hoj-judge-server.max-task-num:-1}") int slots) {
        int cpu = Runtime.getRuntime().availableProcessors();
        int parallelism = slots < 1 ? cpu : Math.min(cpu, slots);
        // A second request can be transferring data while the sandbox finishes a case.
        int threads = Math.min(cpu, parallelism * 2);
        window = threads;
        pool = new ThreadPoolExecutor(threads, threads, 0, TimeUnit.SECONDS,
                new ArrayBlockingQueue<>(threads * 4), Thread.ofPlatform().name("judge-case-", 0).factory(),
                (job, executor) -> {
                    if (executor.isShutdown()) throw new RejectedExecutionException("Judge shutting down");
                    job.run();
                });
    }

    private <T> T executeOne(Callable<T> job) throws ExecutionException, InterruptedException {
        return parallel(List.of(job), task -> task).get(0);
    }

    // Only the request thread waits. Refill on any completion but publish in input order.
    private <I,T> List<T> parallel(List<I> inputs, java.util.function.Function<I,Callable<T>> factory)
            throws InterruptedException, ExecutionException {
        var done = new ExecutorCompletionService<Void>(pool);
        List<T> results = new ArrayList<>(Collections.nCopies(inputs.size(), null));
        AtomicInteger next = new AtomicInteger();
        int active = 0;
        try {
            while (next.get() < inputs.size() || active > 0) {
                while (active < window) {
                    int first = next.getAndIncrement();
                    if (first >= inputs.size()) break;
                    done.submit(() -> {
                        // Amortize a thread handoff over short tests. Slow cases yield immediately.
                        long start = System.nanoTime();
                        int index = first;
                        for (int batch = 0; index < inputs.size(); batch++) {
                            results.set(index, factory.apply(inputs.get(index)).call());
                            if (batch == 3 || System.nanoTime() - start >= 8_000_000L) break;
                            index = next.getAndIncrement();
                        }
                        return null;
                    });
                    active++;
                }
                if (active == 0) break;
                Future<Void> finished = done.take();
                active--;
                finished.get();
            }
            return results;
        } finally {
            // Do not unlink a sandbox executable while any already dispatched case is using it.
            boolean interrupted = false;
            while (active > 0) {
                try {
                    done.take();
                    active--;
                } catch (InterruptedException ex) {
                    interrupted = true;
                }
            }
            if (interrupted) Thread.currentThread().interrupt();
        }
    }

    @PreDestroy
    public void close() {
        pool.shutdown();
    }

    private record Case(int group, JudgeDTO dto) {
        Case(JSONObject data, int sequence, String dir) {
            this(data.getInt("groupNum", 1), JudgeDTO.builder()
                    .testCaseNum(sequence)
                    .problemCaseId(data.getLong("caseId"))
                    .testCaseInputFileName(data.getStr("inputName"))
                    .testCaseOutputFileName(data.getStr("outputName"))
                    .testCaseInputPath(dir + File.separator + data.getStr("inputName"))
                    .testCaseOutputPath(dir + File.separator + data.getStr("outputName"))
                    .maxOutputSize(Math.max(data.getLong("outputSize", 0L) * 2, 32 * 1024 * 1024L))
                    .score(data.getInt("score", 0)).build());
        }

        Callable<JSONObject> task(AbstractJudge judge, JudgeGlobalDTO context) {
            return () -> describe(judge.judge(dto, context));
        }

        JSONObject skipped() {
            return describe(new JSONObject().set("status", Constants.Judge.STATUS_CANCELLED.getStatus())
                    .set("memory", 0).set("time", 0).set("errMsg", "Cancelled: Skipped Judging"));
        }

        private JSONObject describe(JSONObject result) {
            return result.set("caseId", dto.getProblemCaseId()).set("score", dto.getScore())
                    .set("inputFileName", dto.getTestCaseInputFileName())
                    .set("outputFileName", dto.getTestCaseOutputFileName())
                    .set("groupNum", group).set("seq", dto.getTestCaseNum());
        }
    }

    /**
     * 运行自测评测单个测试点（由接口传入 输入与输出的数据）
     * @param userFileId
     * @param testJudgeReq
     * @return
     * @throws ExecutionException
     * @throws InterruptedException
     */
    public TestJudgeRes testJudgeCase(String userFileId, TestJudgeReq testJudgeReq) throws ExecutionException, InterruptedException {

        // 默认给限制时间+200ms用来测评
        Long testTime = testJudgeReq.getTimeLimit() + 200L;

        LanguageConfig runConfig = languageConfigLoader.getLanguageConfigByName(testJudgeReq.getLanguage());

        JudgeGlobalDTO judgeGlobalDTO = JudgeGlobalDTO.builder()
                .judgeMode(Constants.JudgeMode.TEST)
                .userFileId(userFileId)
                .userFileContent(testJudgeReq.getCode())
                .testTime(testTime)
                .maxMemory((long) testJudgeReq.getMemoryLimit())
                .maxTime((long) testJudgeReq.getTimeLimit())
                .maxStack(testJudgeReq.getStackLimit())
                .removeEOLBlank(testJudgeReq.getIsRemoveEndBlank())
                .isFileIO(testJudgeReq.getIsFileIO())
                .ioReadFileName(testJudgeReq.getIoReadFileName())
                .ioWriteFileName(testJudgeReq.getIoWriteFileName())
                .runConfig(runConfig)
                .build();

        Long maxOutputSize = Math.max(testJudgeReq.getTestCaseInput().length() * 2L, 32 * 1024 * 1024L);

        JudgeDTO judgeDTO = JudgeDTO.builder()
                .testCaseInputContent(testJudgeReq.getTestCaseInput() + "\n")
                .maxOutputSize(maxOutputSize)
                .testCaseOutputContent(testJudgeReq.getExpectedOutput())
                .build();

        JSONObject judgeRes = executeOne(() -> testJudge.judge(judgeDTO, judgeGlobalDTO));
        return TestJudgeRes.builder()
                .status(judgeRes.getInt("status"))
                .memory(judgeRes.getLong("memory"))
                .time(judgeRes.getLong("time"))
                .stdout(judgeRes.getStr("output"))
                .stderr(judgeRes.getStr("errMsg"))
                .build();
    }

    private AbstractJudge getAbstractJudge(Constants.JudgeMode judgeMode) {
        switch (judgeMode) {
            case DEFAULT:
                return defaultJudge;
            case SPJ:
                return specialJudge;
            case INTERACTIVE:
                return interactiveJudge;
            default:
                throw new RuntimeException("The problem judge mode is error:" + judgeMode);
        }
    }
}
