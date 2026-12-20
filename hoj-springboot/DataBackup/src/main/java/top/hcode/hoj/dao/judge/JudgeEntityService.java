package top.hcode.hoj.dao.judge;

import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import top.hcode.hoj.dao.contest.ContestRecordEntityService;
import top.hcode.hoj.mapper.JudgeMapper;
import top.hcode.hoj.utils.InFlightRead;
import top.hcode.hoj.pojo.entity.contest.ContestRecord;
import top.hcode.hoj.pojo.entity.judge.Judge;
import top.hcode.hoj.pojo.vo.ContestScrollBoardSubmissionVO;
import top.hcode.hoj.pojo.vo.JudgeVO;
import top.hcode.hoj.pojo.vo.ProblemCountVO;
import top.hcode.hoj.utils.Constants;

import java.util.Date;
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
@Slf4j(topic = "hoj")
public class JudgeEntityService extends ServiceImpl<JudgeMapper, Judge> {


    @Autowired
    private ContestRecordEntityService contestRecordEntityService;

    private final InFlightRead<Integer, IPage<JudgeVO>> publicFirstPages = new InFlightRead<>();

    public IPage<JudgeVO> getCommonJudgeList(Integer limit,
                                             Integer currentPage,
                                             String searchPid,
                                             Integer status,
                                             String username,
                                             String uid,
                                             Boolean completeProblemID,
                                             Long gid, boolean heuristicMine) {
        Page<JudgeVO> page = new Page<>(currentPage, limit);
        page.setCountId("countCommonJudges");
        if (currentPage == 1 && searchPid == null && status == null && username == null && uid == null && gid == null) {
            return publicFirstPages.run(limit, () -> baseMapper.getCommonJudgeList(page, null, null, null, null, completeProblemID, null, false));
        }
        return baseMapper.getCommonJudgeList(page, searchPid, status, username, uid, completeProblemID, gid, heuristicMine);
    }

    public IPage<JudgeVO> getContestJudgeList(Integer limit,
                                              Integer currentPage,
                                              String displayId,
                                              Long cid,
                                              Integer status,
                                              String username,
                                              String uid,
                                              Boolean beforeContestSubmit,
                                              String rule,
                                              Date startTime,
                                              Date sealRankTime,
                                              String sealTimeUid,
                                              Boolean completeProblemID) {
        //新建分页
        Page<JudgeVO> page = new Page<>(currentPage, limit);

        return baseMapper.getContestJudgeList(page, displayId, cid, status, username, uid, beforeContestSubmit,
                rule, startTime, sealRankTime, sealTimeUid, completeProblemID);
    }


    public void failToUseRedisPublishJudge(Long submitId, Long pid, Boolean isContest) {
        UpdateWrapper<Judge> judgeUpdateWrapper = new UpdateWrapper<>();
        judgeUpdateWrapper.eq("submit_id", submitId)
                .set("error_message", "The something has gone wrong with the data Backup server. Please report this to administrator.")
                .set("status", Constants.Judge.STATUS_SYSTEM_ERROR.getStatus());
        baseMapper.update(null, judgeUpdateWrapper);
        // 更新contest_record表
        if (isContest) {
            UpdateWrapper<ContestRecord> updateWrapper = new UpdateWrapper<>();
            updateWrapper.eq("submit_id", submitId) // submit_id一定只有一个
                    .set("first_blood", false)
                    .set("status", Constants.Contest.RECORD_NOT_AC_NOT_PENALTY.getCode());
            contestRecordEntityService.update(updateWrapper);
        }
    }

    public ProblemCountVO getContestProblemCount(Long pid, Long cpid, Long cid, Date startTime, Date sealRankTime, List<String> adminList) {
        return baseMapper.getContestProblemCount(pid, cpid, cid, startTime, sealRankTime, adminList);
    }

    public ProblemCountVO getProblemCount(Long pid, Long gid) {
        return baseMapper.getProblemCount(pid, gid);
    }

    public int getTodayJudgeNum() {
        return baseMapper.getTodayJudgeNum();
    }

    public List<ProblemCountVO> getProblemListCount(List<Long> pidList) {
        return baseMapper.getProblemListCount(pidList);
    }


    public List<ContestScrollBoardSubmissionVO> getContestScrollBoardSubmission(Long cid, List<String> removeUidList) {
        return baseMapper.getContestScrollBoardSubmission(cid, removeUidList);
    }

}
