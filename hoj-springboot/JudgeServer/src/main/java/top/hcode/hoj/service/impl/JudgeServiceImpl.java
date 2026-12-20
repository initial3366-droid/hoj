package top.hcode.hoj.service.impl;

import top.hcode.hoj.contract.JudgeProtocol;
import top.hcode.hoj.pojo.entity.judge.JudgeCase;
import java.util.ArrayList;
import java.util.List;
import top.hcode.hoj.JudgeTrace;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.stereotype.Service;
import top.hcode.hoj.common.exception.SystemError;
import top.hcode.hoj.dao.JudgeEntityService;
import top.hcode.hoj.dao.ProblemEntityService;
import top.hcode.hoj.judge.JudgeContext;
import top.hcode.hoj.pojo.dto.TestJudgeReq;
import top.hcode.hoj.pojo.dto.TestJudgeRes;
import top.hcode.hoj.pojo.dto.ToJudgeDTO;
import top.hcode.hoj.pojo.entity.judge.Judge;
import top.hcode.hoj.pojo.entity.problem.Problem;
import top.hcode.hoj.remoteJudge.RemoteJudgeContext;
import top.hcode.hoj.service.JudgeService;
import top.hcode.hoj.util.Constants;

import jakarta.annotation.Resource;
import java.util.HashMap;
import java.util.Objects;

/**
 * @Author: Himit_ZH
 * @Date: 2022/3/12 15:54
 * @Description:
 */
@Service
@RefreshScope
public class JudgeServiceImpl implements JudgeService {

    @Value("${hoj-judge-server.name}")
    private String name;

    @Resource
    private JudgeEntityService judgeEntityService;

    @Resource
    private ProblemEntityService problemEntityService;

    @Resource
    private JudgeContext judgeContext;

    @Autowired
    private RemoteJudgeContext remoteJudgeContext;

    // Select the execution inputs only. Each evaluation adjusts its own mutable limits.
    private Problem evaluationProblem(Long pid) {
        return problemEntityService.getOne(new QueryWrapper<Problem>()
                .select("id", "type", "is_heuristic", "io_score", "difficulty", "judge_mode", "judge_case_mode",
                        "time_limit", "memory_limit", "stack_limit", "user_extra_file", "judge_extra_file",
                        "case_version", "spj_code", "spj_language", "problem_id", "is_remove_end_blank",
                        "is_file_io", "io_read_file_name", "io_write_file_name", "is_remote")
                .eq("id", pid));
    }

    // V2 only computes. The business service owns all writes and verifies the lease.
    @Override
    public JudgeProtocol.Result evaluate(JudgeProtocol.Request request) {
        Problem problem = evaluationProblem(request.problemId);
        if (problem == null || Boolean.TRUE.equals(problem.getIsRemote())) {
            throw new IllegalArgumentException("Unknown local problem");
        }
        Judge input = new Judge().setSubmitId(request.submitId).setPid(request.problemId)
                .setCode(request.code).setLanguage(request.language);
        List<JudgeCase> cases = new ArrayList<>();
        Judge result = judgeContext.evaluate(problem, input, cases, request.compilerScope);
        JudgeProtocol.Result response = new JudgeProtocol.Result();
        response.submitId = request.submitId;
        response.generation = request.generation;
        response.leaseId = request.leaseId;
        response.status = result.getStatus();
        response.score = result.getScore();
        response.heuristicScore = result.getHeuristicScore();
        response.oiRankScore = result.getOiRankScore();
        response.memory = result.getMemory();
        response.time = result.getTime();
        response.errorMessage = result.getErrorMessage();
        for (JudgeCase row : cases) {
            JudgeProtocol.Case item = new JudgeProtocol.Case();
            item.caseId = row.getCaseId();
            item.time = row.getTime();
            item.memory = row.getMemory();
            item.score = row.getScore();
            item.heuristicScore = row.getHeuristicScore();
            item.status = row.getStatus();
            item.inputData = row.getInputData();
            item.outputData = row.getOutputData();
            item.userOutput = row.getUserOutput();
            item.groupNum = row.getGroupNum();
            item.mode = row.getMode();
            item.seq = row.getSeq();
            response.cases.add(item);
        }
        return response;
    }

    @Override
    public void judge(Judge judge) {
        // 标志该判题过程进入编译阶段
        // 写入当前判题服务的名字
        UpdateWrapper<Judge> judgeUpdateWrapper = new UpdateWrapper<>();
        judgeUpdateWrapper.set("status", Constants.Judge.STATUS_COMPILING.getStatus())
                .set("judger", name)
                .eq("submit_id", judge.getSubmitId())
                .ne("status", Constants.Judge.STATUS_CANCELLED.getStatus());
        boolean isUpdatedOk = judgeEntityService.update(judgeUpdateWrapper);

        // 没更新成功，则可能表示该评测被取消 或者 judge记录被删除了，则结束评测
        if (!isUpdatedOk){
            judgeContext.updateOtherTable(judge.getSubmitId(),
                    Constants.Judge.STATUS_CANCELLED.getStatus(),
                    judge.getCid(),
                    judge.getUid(),
                    judge.getPid(),
                    judge.getGid(),
                    null,
                    null);
            return;
        }

        // 进行判题操作
        Problem problem = evaluationProblem(judge.getPid());
        Judge finalJudgeRes = judgeContext.Judge(problem, judge);

        // 更新该次提交
        long writeStart = System.nanoTime();
        boolean saved = judgeEntityService.updateById(finalJudgeRes);
        JudgeTrace.stage(judge.getSubmitId(), "write", writeStart, saved ? finalJudgeRes.getStatus() : "miss");

        if (!Objects.equals(finalJudgeRes.getStatus(), Constants.Judge.STATUS_SUBMITTED_FAILED.getStatus())) {
            // 更新其它表
            long statsStart = System.nanoTime();
            judgeContext.updateOtherTable(finalJudgeRes.getSubmitId(),
                    finalJudgeRes.getStatus(),
                    judge.getCid(),
                    judge.getUid(),
                    judge.getPid(),
                    judge.getGid(),
                    finalJudgeRes.getScore(),
                    finalJudgeRes.getTime());
            JudgeTrace.stage(judge.getSubmitId(), "stats", statsStart, "ok");
        }
    }

    @Override
    public TestJudgeRes testJudge(TestJudgeReq testJudgeReq) {
        return judgeContext.testJudge(testJudgeReq);
    }


    @Override
    public void remoteJudge(ToJudgeDTO toJudgeDTO) {
        Judge judge = toJudgeDTO.getJudge();
        UpdateWrapper<Judge> judgeUpdateWrapper = new UpdateWrapper<>();
        judgeUpdateWrapper.set("status", Constants.Judge.STATUS_PENDING.getStatus())
                .set("judger", name)
                .eq("submit_id", judge.getSubmitId())
                .ne("status", Constants.Judge.STATUS_CANCELLED.getStatus());
        boolean isUpdatedOk = judgeEntityService.update(judgeUpdateWrapper);
        // 没更新成功，则可能表示该评测被取消 或者 judge记录被删除了，则结束评测
        if (!isUpdatedOk){
            judgeContext.updateOtherTable(judge.getSubmitId(),
                    Constants.Judge.STATUS_CANCELLED.getStatus(),
                    judge.getCid(),
                    judge.getUid(),
                    judge.getPid(),
                    judge.getGid(),
                    null,
                    null);
            return;
        }
        remoteJudgeContext.judge(toJudgeDTO);
    }

    @Override
    public Boolean compileSpj(String code, Long pid, String spjLanguage, HashMap<String, String> extraFiles) throws SystemError {
        return judgeContext.compileSpj(code, pid, spjLanguage, extraFiles);
    }

    @Override
    public Boolean compileInteractive(String code, Long pid, String interactiveLanguage, HashMap<String, String> extraFiles) throws SystemError {
        return judgeContext.compileInteractive(code, pid, interactiveLanguage, extraFiles);
    }
}