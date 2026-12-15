package top.hcode.hoj.controller.group;

import top.hcode.hoj.common.result.ApiCall;
import top.hcode.hoj.manager.group.GroupRankManager;
import com.baomidou.mybatisplus.core.metadata.IPage;
import org.apache.shiro.authz.annotation.RequiresAuthentication;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import top.hcode.hoj.common.result.CommonResult;
import top.hcode.hoj.pojo.vo.OIRankVO;

/**
 * @Author Himit_ZH
 * @Date 2022/4/22
 */
@RestController
@RequestMapping("/api")
public class GroupRankController {

    @Autowired
    private GroupRankManager groupRankManager;

    @GetMapping("/get-group-rank-list")
    @RequiresAuthentication
    public CommonResult<IPage<OIRankVO>> getRankList(@RequestParam(value = "limit", required = false) Integer limit,
                                                     @RequestParam(value = "currentPage", required = false) Integer currentPage,
                                                     @RequestParam(value = "searchUser", required = false) String searchUser,
                                                     @RequestParam(value = "gid", required = true) Long gid,
                                                     @RequestParam(value = "type", required = true) Integer type) {
        return ApiCall.invoke(() -> CommonResult.successResponse(groupRankManager.getGroupRankList(limit, currentPage, searchUser, type, gid)));
    }
}
