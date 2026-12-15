package top.hcode.hoj.controller.admin;

import com.baomidou.mybatisplus.core.metadata.IPage;
import lombok.RequiredArgsConstructor;
import org.apache.shiro.authz.annotation.RequiresAuthentication;
import org.apache.shiro.authz.annotation.RequiresRoles;
import org.springframework.web.bind.annotation.*;
import top.hcode.hoj.common.result.CommonResult;
import top.hcode.hoj.service.award.TeamAwardService;
import top.hcode.hoj.service.award.TeamAwardService.AwardForm;
import top.hcode.hoj.service.award.TeamAwardService.AwardView;
import top.hcode.hoj.service.award.TeamAwardService.Member;

@RestController
@RequestMapping("/api/admin/team-awards")
@RequiredArgsConstructor
public class AdminTeamAwardController {

    private final TeamAwardService service;

    @GetMapping
    @RequiresAuthentication
    @RequiresRoles("root")
    public CommonResult<IPage<AwardView<Member>>> list(@RequestParam(defaultValue = "1") int currentPage,
                                                       @RequestParam(defaultValue = "10") int limit) {
        return CommonResult.successResponse(service.listAdmin(currentPage, limit));
    }

    @PostMapping
    @RequiresAuthentication
    @RequiresRoles("root")
    public CommonResult<Long> create(@RequestBody AwardForm form) {
        return service.save(null, form);
    }

    @PutMapping("/{id}")
    @RequiresAuthentication
    @RequiresRoles("root")
    public CommonResult<Long> update(@PathVariable Long id, @RequestBody AwardForm form) {
        return service.save(id, form);
    }

    @DeleteMapping("/{id}")
    @RequiresAuthentication
    @RequiresRoles("root")
    public CommonResult<Void> delete(@PathVariable Long id) {
        return service.delete(id);
    }
}
