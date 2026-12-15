package top.hcode.hoj.controller.oj;

import org.springframework.beans.factory.annotation.Autowired;
import top.hcode.hoj.common.result.ApiCall;
import top.hcode.hoj.manager.oj.ContestScrollBoardManager;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import top.hcode.hoj.annotation.AnonApi;
import top.hcode.hoj.common.result.CommonResult;
import top.hcode.hoj.pojo.vo.ContestScrollBoardInfoVO;
import top.hcode.hoj.pojo.vo.ContestScrollBoardSubmissionVO;

import java.util.List;

/**
 * @Author Himit_ZH
 * @Date 2022/10/3
 */
@RestController
@RequestMapping("/api")
@AnonApi
public class ContestScrollBoardController {

    @Autowired
    private ContestScrollBoardManager contestScrollBoardManager;

    @GetMapping("/get-contest-scroll-board-info")
    public CommonResult<ContestScrollBoardInfoVO> getContestScrollBoardInfo(@RequestParam(value = "cid") Long cid) {
        return ApiCall.invoke(() -> CommonResult.successResponse(contestScrollBoardManager.getContestScrollBoardInfo(cid)));
    }


    @GetMapping("/get-contest-scroll-board-submission")
    public CommonResult<List<ContestScrollBoardSubmissionVO>> getContestScrollBoardSubmission(
            @RequestParam(value = "cid", required = true) Long cid,
            @RequestParam(value = "removeStar", defaultValue = "false") Boolean removeStar) {
        return ApiCall.invoke(() -> CommonResult.successResponse(contestScrollBoardManager.getContestScrollBoardSubmission(cid, removeStar)));
    }


}
