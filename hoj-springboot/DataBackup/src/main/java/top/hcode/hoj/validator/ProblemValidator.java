package top.hcode.hoj.validator;

import cn.hutool.core.util.StrUtil;
import org.springframework.stereotype.Component;
import top.hcode.hoj.common.exception.StatusFailException;
import top.hcode.hoj.dao.problem.ProblemEntityService;
import top.hcode.hoj.pojo.dto.ProblemDTO;
import top.hcode.hoj.pojo.entity.problem.Problem;
import top.hcode.hoj.pojo.entity.problem.ProblemCase;
import top.hcode.hoj.utils.Constants;

import jakarta.annotation.Resource;
import java.util.stream.Collectors;

/**
 * @Author Himit_ZH
 * @Date 2022/11/4
 */
@Component
public class ProblemValidator {

    @Resource
    private CommonValidator commonValidator;

    public void validateProblem(Problem problem) throws StatusFailException {
        if (problem == null) {
            throw new StatusFailException("题目的配置项不能为空！");
        }

        if (StrUtil.isBlank(problem.getProblemId())) {
            throw new StatusFailException("题目的展示ID不能为空！");
        }

        defaultValidate(problem);

        if (problem.getTimeLimit() <= 0) {
            throw new StatusFailException("题目的时间限制不能小于等于0！");
        }
        if (problem.getMemoryLimit() <= 0) {
            throw new StatusFailException("题目的内存限制不能小于等于0！");
        }
        if (problem.getStackLimit() <= 0) {
            throw new StatusFailException("题目的栈限制不能小于等于0！");
        }
    }

    private void defaultValidate(Problem problem) throws StatusFailException {
        Constants.ProblemType type = Constants.ProblemType.getProblemType(problem.getType());
        if (type == null) {
            throw new StatusFailException("题目的类型必须为ACM(0), OI(1)！");
        }

        Constants.ProblemAuth auth = Constants.ProblemAuth.getProblemAuth(problem.getAuth());
        if (auth == null) {
            throw new StatusFailException("题目的权限必须为公开题目(1), 隐藏题目(2), 比赛题目(3)！");
        }

        Constants.JudgeMode judgeMode = Constants.JudgeMode.getJudgeMode(problem.getJudgeMode());
        if (judgeMode == null) {
            throw new StatusFailException("题目的判题模式必须为普通判题(default), 特殊判题(spj), 交互判题(interactive)！");
        }

        Constants.JudgeCaseMode judgeCaseMode = Constants.JudgeCaseMode.getJudgeCaseMode(problem.getJudgeCaseMode());
        if (judgeCaseMode == null) {
            throw new StatusFailException("题目的用例模式不正确！");
        }
        if (type == Constants.ProblemType.ACM) {
            if (judgeCaseMode != Constants.JudgeCaseMode.DEFAULT
                    && judgeCaseMode != Constants.JudgeCaseMode.ERGODIC_WITHOUT_ERROR) {
                throw new StatusFailException("题目的用例模式错误，ACM类型的题目只能为默认模式(default)、遇错止评(ergodic_without_error)！");
            }
        } else {
            if (judgeCaseMode != Constants.JudgeCaseMode.DEFAULT
                    && judgeCaseMode != Constants.JudgeCaseMode.SUBTASK_AVERAGE
                    && judgeCaseMode != Constants.JudgeCaseMode.SUBTASK_LOWEST) {
                throw new StatusFailException("题目的用例模式错误，OI类型的题目只能为默认模式(default)、" +
                        "子任务（最低得分）(subtask_lowest)、 子任务（平均得分）(subtask_average)！");
            }
        }
    }

    public static void requireContestProblem(Problem problem) throws StatusFailException {
        if (problem == null || Boolean.TRUE.equals(problem.getIsHeuristic())) {
            throw new StatusFailException("题目不存在或为启发式评测题目，无法加入比赛！");
        }
    }

    public void validateHeuristic(ProblemDTO dto) throws StatusFailException {
        Problem problem = dto.getProblem();
        if (!Boolean.TRUE.equals(problem.getIsHeuristic())) return;
        if (Integer.valueOf(3).equals(problem.getAuth()) || Constants.ProblemType.getProblemType(problem.getType()) != Constants.ProblemType.OI
                || Constants.JudgeMode.DEFAULT.getMode().equals(problem.getJudgeMode())
                || Boolean.TRUE.equals(problem.getIsRemote()) || Boolean.TRUE.equals(problem.getIsGroup())) {
            throw new StatusFailException("启发式评测仅支持本地 OI 特判或交互题！");
        }
        if (!problem.getJudgeMode().equals(dto.getJudgeMode())
                || StrUtil.isBlank(problem.getSpjCode()) || StrUtil.isBlank(problem.getSpjLanguage())) {
            throw new StatusFailException("请检查启发式评测的判题模式、评分程序和语言！");
        }
        if (StrUtil.isBlank(problem.getTitle()) || StrUtil.isBlank(problem.getDescription())) {
            throw new StatusFailException("请填写启发式评测的标题和题目描述！");
        }
        if (StrUtil.isBlank(problem.getHeuristicIntro())) {
            throw new StatusFailException("请填写启发式评测的题目介绍！");
        }
        if (problem.getHeuristicStartTime() == null || problem.getHeuristicEndTime() == null
                || !problem.getHeuristicStartTime().before(problem.getHeuristicEndTime())) {
            throw new StatusFailException("请设置开始和结束时间，结束时间必须晚于开始时间！");
        }
        if (dto.getSamples() == null || dto.getSamples().isEmpty()) {
            throw new StatusFailException("请提供启发式评测的测试数据！");
        }
        long total = 0;
        for (ProblemCase sample : dto.getSamples()) {
            if (sample == null || sample.getScore() == null || sample.getScore() < 0) {
                throw new StatusFailException("每个测试点都需要设置非负分数！");
            }
            if (!"default".equals(problem.getJudgeCaseMode()) && sample.getGroupNum() == null) {
                throw new StatusFailException("请为每个测试点设置子任务编号！");
            }
            total += sample.getScore();
        }
        if (total == 0 || total > Integer.MAX_VALUE) {
            throw new StatusFailException("测试点分数之和必须为正且不能超过 2147483647！");
        }
        if (Constants.JudgeCaseMode.SUBTASK_AVERAGE.getMode().equals(problem.getJudgeCaseMode())) {
            var groups = dto.getSamples().stream().collect(Collectors.groupingBy(ProblemCase::getGroupNum,
                    Collectors.summarizingInt(ProblemCase::getScore)));
            if (groups.values().stream().anyMatch(group -> group.getSum() % group.getCount() != 0)) {
                throw new StatusFailException("启发式子任务的平均满分必须为整数，请调整组内测试点分数！");
            }
        }
        int score = ProblemEntityService.calProblemTotalScore(problem.getJudgeCaseMode(), dto.getSamples());
        if (problem.getIoScore() == null || problem.getIoScore() <= 0) {
            throw new StatusFailException("请设置大于零的总分！");
        }
        if (!"default".equals(problem.getJudgeCaseMode()) && score != problem.getIoScore()) {
            throw new StatusFailException("总分必须为正整数，且与测试数据按当前计分模式计算的总分一致（" + score + "）！");
        }
    }

    public void validateProblemUpdate(Problem problem) throws StatusFailException {
        if (problem == null) {
            throw new StatusFailException("题目的配置项不能为空！");
        }
        if (problem.getId() == null) {
            throw new StatusFailException("题目的id不能为空！");
        }
        validateProblem(problem);
    }

    public void validateGroupProblem(Problem problem) throws StatusFailException {

        if (problem == null) {
            throw new StatusFailException("题目的配置项不能为空！");
        }

        if (StrUtil.isBlank(problem.getProblemId())) {
            throw new StatusFailException("题目的展示ID不能为空！");
        }

        defaultValidate(problem);

        commonValidator.validateContent(problem.getProblemId(), "题目的展示ID", 50);
        if (problem.getTimeLimit() == null
                || problem.getTimeLimit() <= 0
                || problem.getTimeLimit() > 1000 * 30) {
            throw new StatusFailException("题目的时间限制范围请合理填写！(1~30000ms)");
        }

        if (problem.getMemoryLimit() == null
                || problem.getMemoryLimit() <= 0
                || problem.getMemoryLimit() > 1024) {
            throw new StatusFailException("题目的内存限制范围请合理填写！(1~1024mb)");
        }

        if (problem.getStackLimit() == null
                || problem.getStackLimit() <= 0
                || problem.getStackLimit() > 1024) {
            throw new StatusFailException("题目的栈限制范围请合理填写！(1~1024mb)");
        }

        commonValidator.validateContent(problem.getTitle(), "题目标题", 255);
        commonValidator.validateContentLength(problem.getDescription(), "题目描述", 65535);
        commonValidator.validateContentLength(problem.getInput(), "输入描述", 65535);
        commonValidator.validateContentLength(problem.getOutput(), "输出描述", 65535);
        commonValidator.validateContentLength(problem.getHint(), "题目提示", 65535);
    }

    public void validateGroupProblemUpdate(Problem problem) throws StatusFailException {

        if (problem == null) {
            throw new StatusFailException("题目的配置项不能为空！");
        }

        if (problem.getId() == null) {
            throw new StatusFailException("题目的id不能为空！");
        }
        validateGroupProblem(problem);
    }
}
