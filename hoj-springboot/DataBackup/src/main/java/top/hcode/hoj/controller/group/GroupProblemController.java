package top.hcode.hoj.controller.group;

import top.hcode.hoj.common.result.ApiCall;
import top.hcode.hoj.manager.group.problem.GroupProblemManager;
import com.baomidou.mybatisplus.core.metadata.IPage;
import org.apache.shiro.authz.annotation.RequiresAuthentication;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import top.hcode.hoj.common.result.CommonResult;
import top.hcode.hoj.pojo.dto.ProblemDTO;
import top.hcode.hoj.pojo.dto.CompileDTO;
import top.hcode.hoj.pojo.entity.problem.Problem;
import top.hcode.hoj.pojo.entity.problem.ProblemCase;
import top.hcode.hoj.pojo.entity.problem.Tag;
import top.hcode.hoj.pojo.vo.ProblemVO;

import java.util.List;

/**
 * @Author: LengYun
 * @Date: 2022/3/11 13:36
 * @Description:
 */
@RestController
@RequiresAuthentication
@RequestMapping("/api/group")
public class GroupProblemController {

    @Autowired
    private GroupProblemManager groupProblemManager;

    @GetMapping("/get-problem-list")
    public CommonResult<IPage<ProblemVO>> getProblemList(@RequestParam(value = "limit", required = false) Integer limit,
                                                         @RequestParam(value = "currentPage", required = false) Integer currentPage,
                                                         @RequestParam(value = "gid", required = true) Long gid) {
        return ApiCall.invoke(() -> CommonResult.successResponse(groupProblemManager.getProblemList(limit, currentPage, gid)));
    }

    @GetMapping("/get-admin-problem-list")
    public CommonResult<IPage<Problem>> getAdminProblemList(@RequestParam(value = "limit", required = false) Integer limit,
                                                            @RequestParam(value = "currentPage", required = false) Integer currentPage,
                                                            @RequestParam(value = "gid", required = true) Long gid) {
        return ApiCall.invoke(() -> CommonResult.successResponse(groupProblemManager.getAdminProblemList(limit, currentPage, gid)));
    }

    @GetMapping("/problem")
    public CommonResult<Problem> getProblem(@RequestParam("pid") Long pid) {
        return ApiCall.invoke(() -> CommonResult.successResponse(groupProblemManager.getProblem(pid)));
    }

    @PostMapping("/problem")
    public CommonResult<Void> addProblem(@RequestBody ProblemDTO problemDto) {
        return ApiCall.execute(() -> groupProblemManager.addProblem(problemDto));
    }

    @PutMapping("/problem")
    public CommonResult<Void> updateProblem(@RequestBody ProblemDTO problemDto) {
        return ApiCall.execute(() -> groupProblemManager.updateProblem(problemDto));
    }

    @DeleteMapping("/problem")
    public CommonResult<Void> deleteProblem(@RequestParam(value = "pid", required = true) Long pid) {
        return ApiCall.execute(() -> groupProblemManager.deleteProblem(pid));
    }

    @GetMapping("/get-problem-cases")
    public CommonResult<List<ProblemCase>> getProblemCases(@RequestParam("pid") Long pid,
                                                           @RequestParam(value = "isUpload", defaultValue = "true") Boolean isUpload) {
        return ApiCall.invoke(() -> CommonResult.successResponse(groupProblemManager.getProblemCases(pid, isUpload)));
    }

    @GetMapping("/get-all-problem-tags")
    public CommonResult<List<Tag>> getAllProblemTagsList(@RequestParam("gid") Long gid) {
        return ApiCall.invoke(() -> CommonResult.successResponse(groupProblemManager.getAllProblemTagsList(gid)));
    }

    @PostMapping("/compile-spj")
    public CommonResult<Void> compileSpj(@RequestBody CompileDTO compileDTO,
                                         @RequestParam("gid") Long gid) {
        return ApiCall.execute(() -> groupProblemManager.compileSpj(compileDTO, gid));
    }

    @PostMapping("/compile-interactive")
    public CommonResult<Void> compileInteractive(@RequestBody CompileDTO compileDTO,
                                                 @RequestParam("gid") Long gid) {
        return ApiCall.execute(() -> groupProblemManager.compileInteractive(compileDTO, gid));
    }

    @PutMapping("/change-problem-auth")
    public CommonResult<Void> changeProblemAuth(@RequestParam(value = "pid", required = true) Long pid,
                                                @RequestParam(value = "auth", required = true) Integer auth) {
        return ApiCall.execute(() -> groupProblemManager.changeProblemAuth(pid, auth));
    }


    @PutMapping("/apply-public")
    public CommonResult<Void> applyPublic(@RequestParam(value = "pid", required = true) Long pid,
                                          @RequestParam(value = "isApplied", required = true) Boolean isApplied) {
        return ApiCall.execute(() -> groupProblemManager.applyPublic(pid, isApplied));
    }
}
