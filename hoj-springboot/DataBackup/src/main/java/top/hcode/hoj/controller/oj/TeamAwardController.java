package top.hcode.hoj.controller.oj;

import com.baomidou.mybatisplus.core.metadata.IPage;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import top.hcode.hoj.annotation.AnonApi;
import top.hcode.hoj.common.result.CommonResult;
import top.hcode.hoj.service.award.TeamAwardService;
import top.hcode.hoj.service.award.TeamAwardService.AwardView;

@RestController
@RequiredArgsConstructor
public class TeamAwardController {

    private final TeamAwardService service;

    @AnonApi
    @GetMapping("/api/team-awards")
    public CommonResult<IPage<AwardView<String>>> list(@RequestParam(defaultValue = "1") int currentPage,
                                                      @RequestParam(defaultValue = "10") int limit) {
        return CommonResult.successResponse(service.listPublic(currentPage, limit));
    }
}
