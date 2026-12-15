package top.hcode.hoj.controller.group;

import top.hcode.hoj.common.result.ApiCall;
import top.hcode.hoj.manager.group.contest.GroupContestAnnouncementManager;
import top.hcode.hoj.manager.group.contest.GroupContestManager;
import top.hcode.hoj.manager.group.contest.GroupContestProblemManager;
import top.hcode.hoj.common.result.CommonResult;
import top.hcode.hoj.pojo.dto.AnnouncementDTO;
import top.hcode.hoj.pojo.dto.ContestProblemDTO;
import top.hcode.hoj.pojo.dto.ProblemDTO;
import top.hcode.hoj.pojo.entity.contest.Contest;
import top.hcode.hoj.pojo.entity.contest.ContestProblem;
import top.hcode.hoj.pojo.vo.AdminContestVO;
import top.hcode.hoj.pojo.vo.AnnouncementVO;
import top.hcode.hoj.pojo.vo.ContestVO;
import com.baomidou.mybatisplus.core.metadata.IPage;
import org.apache.shiro.authz.annotation.RequiresAuthentication;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * @Author: LengYun
 * @Date: 2022/3/11 13:36
 * @Description:
 */
@RestController
@RequiresAuthentication
@RequestMapping("/api/group")
public class GroupContestController {

    @Autowired
    private GroupContestManager groupContestManager;

    @Autowired
    private GroupContestProblemManager groupContestProblemManager;

    @Autowired
    private GroupContestAnnouncementManager groupContestAnnouncementManager;

    @GetMapping("/get-contest-list")
    public CommonResult<IPage<ContestVO>> getContestList(@RequestParam(value = "limit", required = false) Integer limit,
                                                         @RequestParam(value = "currentPage", required = false) Integer currentPage,
                                                         @RequestParam(value = "gid", required = true) Long gid) {
        return ApiCall.invoke(() -> CommonResult.successResponse(groupContestManager.getContestList(limit, currentPage, gid)));
    }

    @GetMapping("/get-admin-contest-list")
    public CommonResult<IPage<Contest>> getAdminContestList(@RequestParam(value = "limit", required = false) Integer limit,
                                                            @RequestParam(value = "currentPage", required = false) Integer currentPage,
                                                            @RequestParam(value = "gid", required = true) Long gid) {
        return ApiCall.invoke(() -> CommonResult.successResponse(groupContestManager.getAdminContestList(limit, currentPage, gid)));
    }

    @GetMapping("/contest")
    public CommonResult<AdminContestVO> getContest(@RequestParam("cid") Long cid) {
        return ApiCall.invoke(() -> CommonResult.successResponse(groupContestManager.getContest(cid)));
    }

    @PostMapping("/contest")
    public CommonResult<Void> addContest(@RequestBody AdminContestVO adminContestVo) {
        return ApiCall.execute(() -> groupContestManager.addContest(adminContestVo));
    }

    @PutMapping("/contest")
    public CommonResult<Void> updateContest(@RequestBody AdminContestVO adminContestVo) {
        return ApiCall.execute(() -> groupContestManager.updateContest(adminContestVo));
    }

    @DeleteMapping("/contest")
    public CommonResult<Void> deleteContest(@RequestParam(value = "cid", required = true) Long cid) {
        return ApiCall.execute(() -> groupContestManager.deleteContest(cid));
    }

    @PutMapping("/change-contest-visible")
    public CommonResult<Void> changeContestVisible(@RequestParam(value = "cid", required = true) Long cid,
                                                   @RequestParam(value = "visible", required = true) Boolean visible) {
        return ApiCall.execute(() -> groupContestManager.changeContestVisible(cid, visible));
    }

    @GetMapping("/get-contest-problem-list")
    public CommonResult<HashMap<String, Object>> getContestProblemList(@RequestParam(value = "limit", required = false) Integer limit,
                                                                @RequestParam(value = "currentPage", required = false) Integer currentPage,
                                                                @RequestParam(value = "keyword", required = false) String keyword,
                                                                @RequestParam(value = "cid", required = true) Long cid,
                                                                @RequestParam(value = "problemType", required = false) Integer problemType,
                                                                @RequestParam(value = "oj", required = false) String oj) {
        return ApiCall.invoke(() -> CommonResult.successResponse(groupContestProblemManager.getContestProblemList(limit, currentPage, keyword, cid, problemType, oj)));
    }

    @PostMapping("/contest-problem")
    public CommonResult<Map<Object, Object>> addProblem(@RequestBody ProblemDTO problemDto) {
        return ApiCall.invoke(() -> CommonResult.successResponse(groupContestProblemManager.addProblem(problemDto)));
    }

    @GetMapping("/contest-problem")
    public CommonResult<ContestProblem> getContestProblem(@RequestParam(value = "pid", required = true) Long pid,
                                                          @RequestParam(value = "cid", required = true) Long cid) {
        return ApiCall.invoke(() -> CommonResult.successResponse(groupContestProblemManager.getContestProblem(pid, cid)));
    }

    @PutMapping("/contest-problem")
    public CommonResult<Void> updateContestProblem(@RequestBody ContestProblem contestProblem) {
        return ApiCall.execute(() -> groupContestProblemManager.updateContestProblem(contestProblem));
    }

    @DeleteMapping("/contest-problem")
    public CommonResult<Void> deleteContestProblem(@RequestParam(value = "pid", required = true) Long pid,
                                                   @RequestParam(value = "cid", required = true) Long cid) {
        return ApiCall.execute(() -> groupContestProblemManager.deleteContestProblem(pid, cid));
    }

    @PostMapping("/add-contest-problem-from-public")
    public CommonResult<Void> addProblemFromPublic(@RequestBody ContestProblemDTO contestProblemDto) {
        return ApiCall.execute(() -> groupContestProblemManager.addProblemFromPublic(contestProblemDto));
    }

    @PostMapping("/add-contest-problem-from-group")
    public CommonResult<Void> addProblemFromGroup(@RequestParam(value = "problemId", required = true) String problemId,
                                                  @RequestParam(value = "cid", required = true) Long cid,
                                                  @RequestParam(value = "displayId", required = true) String displayId) {
        return ApiCall.execute(() -> groupContestProblemManager.addProblemFromGroup(problemId, cid, displayId));
    }

    @GetMapping("/get-contest-announcement-list")
    public CommonResult<IPage<AnnouncementVO>> getContestAnnouncementList(@RequestParam(value = "limit", required = false) Integer limit,
                                                                          @RequestParam(value = "currentPage", required = false) Integer currentPage,
                                                                          @RequestParam(value = "cid", required = true) Long cid) {
        return ApiCall.invoke(() -> CommonResult.successResponse(groupContestAnnouncementManager.getContestAnnouncementList(limit, currentPage, cid)));
    }

    @PostMapping("/contest-announcement")
    public CommonResult<Void> addContestAnnouncement(@RequestBody AnnouncementDTO announcementDto) {
        return ApiCall.execute(() -> groupContestAnnouncementManager.addContestAnnouncement(announcementDto));
    }

    @PutMapping("/contest-announcement")
    public CommonResult<Void> updateContestAnnouncement(@RequestBody AnnouncementDTO announcementDto) {
        return ApiCall.execute(() -> groupContestAnnouncementManager.updateContestAnnouncement(announcementDto));
    }

    @DeleteMapping("/contest-announcement")
    public CommonResult<Void> deleteContestAnnouncement(@RequestParam(value = "aid", required = true) Long aid,
                                                        @RequestParam(value = "cid", required = true) Long cid) {
        return ApiCall.execute(() -> groupContestAnnouncementManager.deleteContestAnnouncement(aid, cid));
    }
}
