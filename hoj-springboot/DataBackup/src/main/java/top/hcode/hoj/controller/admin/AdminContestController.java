package top.hcode.hoj.controller.admin;


import top.hcode.hoj.common.result.ApiCall;
import top.hcode.hoj.manager.admin.contest.AdminContestAnnouncementManager;
import top.hcode.hoj.manager.admin.contest.AdminContestManager;
import top.hcode.hoj.manager.admin.contest.AdminContestProblemManager;
import com.baomidou.mybatisplus.core.metadata.IPage;

import org.apache.shiro.authz.annotation.Logical;
import org.apache.shiro.authz.annotation.RequiresAuthentication;
import org.apache.shiro.authz.annotation.RequiresRoles;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import top.hcode.hoj.common.result.CommonResult;
import top.hcode.hoj.pojo.dto.AnnouncementDTO;
import top.hcode.hoj.pojo.dto.ContestProblemDTO;
import top.hcode.hoj.pojo.dto.ProblemDTO;
import top.hcode.hoj.pojo.entity.contest.Contest;
import top.hcode.hoj.pojo.entity.contest.ContestProblem;

import top.hcode.hoj.pojo.entity.problem.Problem;
import top.hcode.hoj.pojo.vo.AdminContestVO;
import top.hcode.hoj.pojo.vo.AnnouncementVO;
import top.hcode.hoj.pojo.vo.ContestRosterMemberVO;

import top.hcode.hoj.service.admin.contest.ContestRosterService;

import jakarta.servlet.http.HttpServletRequest;
import java.util.*;


/**
 * @Author: Himit_ZH
 * @Date: 2020/12/19 22:28
 * @Description:
 */
@RestController
@RequestMapping("/api/admin/contest")
public class AdminContestController {


    @Autowired
    private AdminContestManager adminContestManager;

    @Autowired
    private AdminContestProblemManager adminContestProblemManager;

    @Autowired
    private AdminContestAnnouncementManager adminContestAnnouncementManager;

    @Autowired
    private ContestRosterService contestRosterService;

    @PostMapping("/import-roster")
    @RequiresAuthentication
    @RequiresRoles(value = {"root", "admin", "problem_admin"}, logical = Logical.OR)
    public CommonResult<ContestRosterService.ImportResult> importRoster(
            @RequestParam("cid") Long cid,
            @RequestParam(value = "studentNumbers", required = false) String studentNumbers,
            @RequestParam(value = "file", required = false) MultipartFile file) {
        return contestRosterService.importRoster(cid, studentNumbers, file);
    }

    @GetMapping("/roster")
    @RequiresAuthentication
    @RequiresRoles(value = {"root", "admin", "problem_admin"}, logical = Logical.OR)
    public CommonResult<IPage<ContestRosterMemberVO>> listRoster(
            @RequestParam("cid") Long cid,
            @RequestParam(defaultValue = "1") int currentPage,
            @RequestParam(defaultValue = "10") int limit) {
        return contestRosterService.listRoster(cid, currentPage, limit);
    }

    @DeleteMapping("/roster/{registrationId}")
    @RequiresAuthentication
    @RequiresRoles(value = {"root", "admin", "problem_admin"}, logical = Logical.OR)
    public CommonResult<Void> removeRegistration(@RequestParam("cid") Long cid,
                                                  @PathVariable Long registrationId) {
        return contestRosterService.removeRegistration(cid, registrationId);
    }

    @GetMapping("/get-contest-list")
    @RequiresAuthentication
    @RequiresRoles(value = {"root", "admin", "problem_admin"}, logical = Logical.OR)
    public CommonResult<IPage<Contest>> getContestList(@RequestParam(value = "limit", required = false) Integer limit,
                                                       @RequestParam(value = "currentPage", required = false) Integer currentPage,
                                                       @RequestParam(value = "keyword", required = false) String keyword) {
        return CommonResult.successResponse(adminContestManager.getContestList(limit, currentPage, keyword));
    }

    @GetMapping("")
    @RequiresAuthentication
    @RequiresRoles(value = {"root", "admin", "problem_admin"}, logical = Logical.OR)
    public CommonResult<AdminContestVO> getContest(@RequestParam("cid") Long cid) {
        return ApiCall.invoke(() -> CommonResult.successResponse(adminContestManager.getContest(cid)));
    }

    @DeleteMapping("")
    @RequiresAuthentication
    @RequiresRoles(value = "root") // 只有超级管理员能删除比赛
    public CommonResult<Void> deleteContest(@RequestParam("cid") Long cid) {
        return ApiCall.execute(() -> adminContestManager.deleteContest(cid));
    }

    @PostMapping("")
    @RequiresAuthentication
    @RequiresRoles(value = {"root", "admin", "problem_admin"}, logical = Logical.OR)
    public CommonResult<Void> addContest(@RequestBody AdminContestVO adminContestVo) {
        return ApiCall.execute(() -> adminContestManager.addContest(adminContestVo));
    }

    @GetMapping("/clone")
    @RequiresAuthentication
    @RequiresRoles(value = {"root", "admin", "problem_admin"}, logical = Logical.OR)
    public CommonResult<Void> cloneContest(@RequestParam("cid") Long cid) {
        return ApiCall.execute(() -> adminContestManager.cloneContest(cid));
    }

    @PutMapping("")
    @RequiresAuthentication
    @RequiresRoles(value = {"root", "admin", "problem_admin"}, logical = Logical.OR)
    @Transactional(rollbackFor = Exception.class)
    public CommonResult<Void> updateContest(@RequestBody AdminContestVO adminContestVo) {
        return ApiCall.execute(() -> adminContestManager.updateContest(adminContestVo));
    }

    @PutMapping("/change-contest-visible")
    @RequiresAuthentication
    @RequiresRoles(value = {"root", "admin", "problem_admin"}, logical = Logical.OR)
    public CommonResult<Void> changeContestVisible(@RequestParam(value = "cid", required = true) Long cid,
                                                   @RequestParam(value = "uid", required = true) String uid,
                                                   @RequestParam(value = "visible", required = true) Boolean visible) {
        return ApiCall.execute(() -> adminContestManager.changeContestVisible(cid, uid, visible));
    }

    /**
     * 以下为比赛的题目的增删改查操作接口
     */

    @GetMapping("/get-problem-list")
    @RequiresAuthentication
    @RequiresRoles(value = {"root", "admin", "problem_admin"}, logical = Logical.OR)
    @Transactional(rollbackFor = Exception.class)
    public CommonResult<HashMap<String, Object>> getProblemList(@RequestParam(value = "limit", required = false) Integer limit,
                                                                @RequestParam(value = "currentPage", required = false) Integer currentPage,
                                                                @RequestParam(value = "keyword", required = false) String keyword,
                                                                @RequestParam(value = "cid", required = true) Long cid,
                                                                @RequestParam(value = "problemType", required = false) Integer problemType,
                                                                @RequestParam(value = "oj", required = false) String oj) {
        return CommonResult.successResponse(adminContestProblemManager.getProblemList(limit, currentPage, keyword, cid, problemType, oj));
    }

    @GetMapping("/problem")
    @RequiresAuthentication
    @RequiresRoles(value = {"root", "admin", "problem_admin"}, logical = Logical.OR)
    public CommonResult<Problem> getProblem(@RequestParam("pid") Long pid, HttpServletRequest request) {
        return ApiCall.invoke(() -> CommonResult.successResponse(adminContestProblemManager.getProblem(pid)));
    }

    @DeleteMapping("/problem")
    @RequiresAuthentication
    @RequiresRoles(value = {"root", "problem_admin"}, logical = Logical.OR)
    @Transactional(rollbackFor = Exception.class)
    public CommonResult<Void> deleteProblem(@RequestParam("pid") Long pid,
                                            @RequestParam(value = "cid", required = false) Long cid) {
        adminContestProblemManager.deleteProblem(pid, cid);
        return CommonResult.successResponse();
    }

    @PostMapping("/problem")
    @RequiresAuthentication
    @RequiresRoles(value = {"root", "admin", "problem_admin"}, logical = Logical.OR)
    @Transactional(rollbackFor = Exception.class)
    public CommonResult<Map<Object, Object>> addProblem(@RequestBody ProblemDTO problemDto) {
        return ApiCall.invoke(() -> CommonResult.successResponse(adminContestProblemManager.addProblem(problemDto)));
    }

    @PutMapping("/problem")
    @RequiresAuthentication
    @RequiresRoles(value = {"root", "admin", "problem_admin"}, logical = Logical.OR)
    @Transactional(rollbackFor = Exception.class)
    public CommonResult<Void> updateProblem(@RequestBody ProblemDTO problemDto) {
        return ApiCall.execute(() -> adminContestProblemManager.updateProblem(problemDto));
    }

    @GetMapping("/contest-problem")
    @RequiresAuthentication
    @RequiresRoles(value = {"root", "admin", "problem_admin"}, logical = Logical.OR)
    public CommonResult<ContestProblem> getContestProblem(@RequestParam(value = "cid", required = true) Long cid,
                                                          @RequestParam(value = "pid", required = true) Long pid) {
        return ApiCall.invoke(() -> CommonResult.successResponse(adminContestProblemManager.getContestProblem(cid, pid)));
    }

    @PutMapping("/contest-problem")
    @RequiresAuthentication
    @RequiresRoles(value = {"root", "admin", "problem_admin"}, logical = Logical.OR)
    public CommonResult<ContestProblem> setContestProblem(@RequestBody ContestProblem contestProblem) {
        return ApiCall.invoke(() -> CommonResult.successResponse(adminContestProblemManager.setContestProblem(contestProblem)));
    }

    @PostMapping("/add-problem-from-public")
    @RequiresAuthentication
    @RequiresRoles(value = {"root", "admin", "problem_admin"}, logical = Logical.OR)
    public CommonResult<Void> addProblemFromPublic(@RequestBody ContestProblemDTO contestProblemDto) {
        return ApiCall.execute(() -> adminContestProblemManager.addProblemFromPublic(contestProblemDto));
    }

    @GetMapping("/import-remote-oj-problem")
    @RequiresAuthentication
    @RequiresRoles(value = {"root", "admin", "problem_admin"}, logical = Logical.OR)
    @Transactional(rollbackFor = Exception.class)
    public CommonResult<Void> importContestRemoteOJProblem(@RequestParam("name") String name,
                                                           @RequestParam("problemId") String problemId,
                                                           @RequestParam("cid") Long cid,
                                                           @RequestParam("displayId") String displayId) {
        return ApiCall.execute(() -> adminContestProblemManager.importContestRemoteOJProblem(name, problemId, cid, displayId));
    }

    /**
     * 以下处理比赛公告的操作请求
     */

    @GetMapping("/announcement")
    @RequiresAuthentication
    @RequiresRoles(value = {"root", "admin", "problem_admin"}, logical = Logical.OR)
    public CommonResult<IPage<AnnouncementVO>> getAnnouncementList(@RequestParam(value = "limit", required = false) Integer limit,
                                                                   @RequestParam(value = "currentPage", required = false) Integer currentPage,
                                                                   @RequestParam(value = "cid", required = true) Long cid) {
        return CommonResult.successResponse(adminContestAnnouncementManager.getAnnouncementList(limit, currentPage, cid));
    }

    @DeleteMapping("/announcement")
    @RequiresAuthentication
    @RequiresRoles(value = {"root", "admin", "problem_admin"}, logical = Logical.OR)
    public CommonResult<Void> deleteAnnouncement(@RequestParam("aid") Long aid) {
        return ApiCall.execute(() -> adminContestAnnouncementManager.deleteAnnouncement(aid));
    }

    @PostMapping("/announcement")
    @RequiresAuthentication
    @RequiresRoles(value = {"root", "admin", "problem_admin"}, logical = Logical.OR)
    public CommonResult<Void> addAnnouncement(@RequestBody AnnouncementDTO announcementDto) {
        return ApiCall.execute(() -> adminContestAnnouncementManager.addAnnouncement(announcementDto));
    }

    @PutMapping("/announcement")
    @RequiresAuthentication
    @RequiresRoles(value = {"root", "admin", "problem_admin"}, logical = Logical.OR)
    public CommonResult<Void> updateAnnouncement(@RequestBody AnnouncementDTO announcementDto) {
        return ApiCall.execute(() -> adminContestAnnouncementManager.updateAnnouncement(announcementDto));
    }
}