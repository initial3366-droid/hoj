package top.hcode.hoj.controller.group;

import top.hcode.hoj.common.result.ApiCall;
import top.hcode.hoj.manager.group.training.GroupTrainingManager;
import top.hcode.hoj.manager.group.training.GroupTrainingProblemManager;
import top.hcode.hoj.common.result.CommonResult;
import top.hcode.hoj.pojo.dto.TrainingDTO;
import top.hcode.hoj.pojo.dto.TrainingProblemDTO;
import top.hcode.hoj.pojo.entity.training.Training;
import top.hcode.hoj.pojo.entity.training.TrainingProblem;
import top.hcode.hoj.pojo.vo.TrainingVO;
import com.baomidou.mybatisplus.core.metadata.IPage;
import org.apache.shiro.authz.annotation.RequiresAuthentication;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;

/**
 * @Author: LengYun
 * @Date: 2022/3/11 13:36
 * @Description:
 */
@RestController
@RequiresAuthentication
@RequestMapping("/api/group")
public class GroupTrainingController {

    @Autowired
    private GroupTrainingManager groupTrainingManager;

    @Autowired
    private GroupTrainingProblemManager groupTrainingProblemManager;

    @GetMapping("/get-training-list")
    public CommonResult<IPage<TrainingVO>> getTrainingList(@RequestParam(value = "limit", required = false) Integer limit,
                                                           @RequestParam(value = "currentPage", required = false) Integer currentPage,
                                                           @RequestParam(value = "gid", required = true) Long gid) {
        return ApiCall.invoke(() -> CommonResult.successResponse(groupTrainingManager.getTrainingList(limit, currentPage, gid)));
    }

    @GetMapping("/get-admin-training-list")
    public CommonResult<IPage<Training>> getAdminTrainingList(@RequestParam(value = "limit", required = false) Integer limit,
                                                              @RequestParam(value = "currentPage", required = false) Integer currentPage,
                                                              @RequestParam(value = "gid", required = true) Long gid) {
        return ApiCall.invoke(() -> CommonResult.successResponse(groupTrainingManager.getAdminTrainingList(limit, currentPage, gid)));
    }

    @GetMapping("/training")
    public CommonResult<TrainingDTO> getTraining(@RequestParam("tid") Long tid) {
        return ApiCall.invoke(() -> CommonResult.successResponse(groupTrainingManager.getTraining(tid)));
    }

    @PostMapping("/training")
    public CommonResult<Void> addTraining(@RequestBody TrainingDTO trainingDto) {
        return ApiCall.execute(() -> groupTrainingManager.addTraining(trainingDto));
    }

    @PutMapping("/training")
    public CommonResult<Void> updateTraining(@RequestBody TrainingDTO trainingDto) {
        return ApiCall.execute(() -> groupTrainingManager.updateTraining(trainingDto));
    }

    @DeleteMapping("/training")
    public CommonResult<Void> deleteTraining(@RequestParam(value = "tid", required = true) Long tid) {
        return ApiCall.execute(() -> groupTrainingManager.deleteTraining(tid));
    }

    @PutMapping("/change-training-status")
    public CommonResult<Void> changeTrainingStatus(@RequestParam(value = "tid", required = true) Long tid,
                                                   @RequestParam(value = "status", required = true) Boolean status) {
        return ApiCall.execute(() -> groupTrainingManager.changeTrainingStatus(tid, status));
    }

    @GetMapping("/get-training-problem-list")
    public CommonResult<HashMap<String, Object>> getTrainingProblemList(@RequestParam(value = "limit", required = false) Integer limit,
                                                                        @RequestParam(value = "currentPage", required = false) Integer currentPage,
                                                                        @RequestParam(value = "keyword", required = false) String keyword,
                                                                        @RequestParam(value = "queryExisted", required = false, defaultValue = "true") Boolean queryExisted,
                                                                        @RequestParam(value = "tid", required = true) Long tid) {
        return ApiCall.invoke(() -> CommonResult.successResponse(groupTrainingProblemManager.getTrainingProblemList(limit, currentPage, keyword, queryExisted, tid)));
    }

    @PutMapping("/training-problem")
    public CommonResult<Void> updateTrainingProblem(@RequestBody TrainingProblem trainingProblem) {
        return ApiCall.execute(() -> groupTrainingProblemManager.updateTrainingProblem(trainingProblem));
    }

    @DeleteMapping("/training-problem")
    public CommonResult<Void> deleteTrainingProblem(@RequestParam(value = "pid", required = true) Long pid,
                                                    @RequestParam(value = "tid", required = true) Long tid) {
        return ApiCall.execute(() -> groupTrainingProblemManager.deleteTrainingProblem(pid, tid));
    }

    @PostMapping("/add-training-problem-from-public")
    public CommonResult<Void> addProblemFromPublic(@RequestBody TrainingProblemDTO trainingProblemDto) {
        return ApiCall.execute(() -> groupTrainingProblemManager.addProblemFromPublic(trainingProblemDto));
    }

    @PostMapping("/add-training-problem-from-group")
    public CommonResult<Void> addProblemFromGroup(@RequestParam(value = "problemId", required = true) String problemId,
                                                  @RequestParam(value = "tid", required = true) Long tid) {
        return ApiCall.execute(() -> groupTrainingProblemManager.addProblemFromGroup(problemId, tid));
    }
}
