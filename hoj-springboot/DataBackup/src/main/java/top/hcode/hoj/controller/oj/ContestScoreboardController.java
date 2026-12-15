package top.hcode.hoj.controller.oj;

import org.springframework.beans.factory.annotation.Autowired;
import top.hcode.hoj.common.result.ApiCall;
import top.hcode.hoj.manager.oj.ContestScoreboardManager;
import com.baomidou.mybatisplus.core.metadata.IPage;
import org.springframework.web.bind.annotation.*;
import top.hcode.hoj.annotation.AnonApi;
import top.hcode.hoj.common.result.CommonResult;
import top.hcode.hoj.pojo.dto.ContestRankDTO;
import top.hcode.hoj.pojo.vo.ContestOutsideInfoVO;


/**
 * @Author: Himit_ZH
 * @Date: 2022/3/11 22:11
 * @Description: 处理比赛外榜的相关请求
 */

@RestController
@RequestMapping("/api")
@AnonApi
public class ContestScoreboardController {

    @Autowired
    private ContestScoreboardManager contestScoreboardManager;

    /**
     * @param cid 比赛id
     * @MethodName getContestOutsideInfo
     * @Description 提供比赛外榜所需的比赛信息和题目信息
     * @Return
     * @Since 2021/12/8
     */
    @GetMapping("/get-contest-outsize-info")
    public CommonResult<ContestOutsideInfoVO> getContestOutsideInfo(@RequestParam(value = "cid", required = true) Long cid) {
        return ApiCall.invoke(() -> CommonResult.successResponse(contestScoreboardManager.getContestOutsideInfo(cid)));
    }

    /**
     * @MethodName getContestScoreBoard
     * @Description 提供比赛外榜排名数据
     * @Return
     * @Since 2021/12/07
     */
    @PostMapping("/get-contest-outside-scoreboard")
    public CommonResult<IPage> getContestOutsideScoreboard(@RequestBody ContestRankDTO contestRankDto) {
        return ApiCall.invoke(() -> CommonResult.successResponse(contestScoreboardManager.getContestOutsideScoreboard(contestRankDto)));
    }
}