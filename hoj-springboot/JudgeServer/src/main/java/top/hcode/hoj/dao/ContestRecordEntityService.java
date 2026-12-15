package top.hcode.hoj.dao;


import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.context.ApplicationContext;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Service;
import top.hcode.hoj.mapper.ContestRecordMapper;
import top.hcode.hoj.pojo.entity.contest.ContestRecord;
import top.hcode.hoj.util.Constants;

import jakarta.annotation.Resource;
import java.util.Arrays;
import java.util.List;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author Himit_ZH
 * @since 2020-10-23
 */
@Service
public class ContestRecordEntityService extends ServiceImpl<ContestRecordMapper, ContestRecord> {

    @Resource
    private ApplicationContext applicationContext;

    private static List<Integer> penaltyStatus = Arrays.asList(
            Constants.Judge.STATUS_PRESENTATION_ERROR.getStatus(),
            Constants.Judge.STATUS_WRONG_ANSWER.getStatus(),
            Constants.Judge.STATUS_TIME_LIMIT_EXCEEDED.getStatus(),
            Constants.Judge.STATUS_MEMORY_LIMIT_EXCEEDED.getStatus(),
            Constants.Judge.STATUS_RUNTIME_ERROR.getStatus());


    @Retryable(value = Exception.class,
            maxAttempts = 5,
            backoff = @Backoff(delay = 500, multiplier = 1.4))
    public void updateContestRecordWithRetry(Integer score, Integer status, Long submitId, Integer useTime) {
        UpdateWrapper<ContestRecord> updateWrapper = new UpdateWrapper<>();
        // 如果是AC
        if (status.intValue() == Constants.Judge.STATUS_ACCEPTED.getStatus()) {
            updateWrapper.set("status", Constants.Contest.RECORD_AC.getCode());
            // 部分通过
        } else if (status.intValue() == Constants.Judge.STATUS_PARTIAL_ACCEPTED.getStatus()) {
            updateWrapper.set("status", Constants.Contest.RECORD_NOT_AC_NOT_PENALTY.getCode());
            // 需要被罚时的状态
        } else if (penaltyStatus.contains(status)) {
            updateWrapper.set("status", Constants.Contest.RECORD_NOT_AC_PENALTY.getCode());

        } else {
            updateWrapper.set("status", Constants.Contest.RECORD_NOT_AC_NOT_PENALTY.getCode());
        }

        if (score != null) {
            updateWrapper.set("score", score);
        }

        updateWrapper.set("use_time", useTime);

        updateWrapper.eq("submit_id", submitId); // submit_id一定只有一个
        boolean isOk = update(null, updateWrapper);
        if (!isOk) {
            String log = String.format("[contest_record] update contest record failed, submit_id:%s, status:%s, score:%s, useTime:%s",
                    submitId, status, score, useTime);
            throw new RuntimeException(log);
        }
    }

    public void updateContestRecord(Integer score, Integer status, Long submitId, Integer useTime) {
        ContestRecordEntityService service = applicationContext.getBean(ContestRecordEntityService.class);
        try {
            service.updateContestRecordWithRetry(score, status, submitId, useTime);
        } catch (Exception e) {
            log.error("", e);
        }
    }
}
