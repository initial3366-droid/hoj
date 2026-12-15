package top.hcode.hoj.controller.group;

import top.hcode.hoj.common.result.ApiCall;
import top.hcode.hoj.manager.group.announcement.GroupAnnouncementManager;
import top.hcode.hoj.common.result.CommonResult;
import top.hcode.hoj.pojo.entity.common.Announcement;
import top.hcode.hoj.pojo.vo.AnnouncementVO;
import com.baomidou.mybatisplus.core.metadata.IPage;
import org.apache.shiro.authz.annotation.RequiresAuthentication;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

/**
 * @Author: LengYun
 * @Date: 2022/3/11 13:36
 * @Description:
 */
@RestController
@RequiresAuthentication
@RequestMapping("/api/group")
public class GroupAnnouncementController {

    @Autowired
    private GroupAnnouncementManager groupAnnouncementManager;

    @GetMapping("/get-announcement-list")
    public CommonResult<IPage<AnnouncementVO>> getAnnouncementList(@RequestParam(value = "limit", required = false) Integer limit,
                                                                   @RequestParam(value = "currentPage", required = false) Integer currentPage,
                                                                   @RequestParam(value = "gid", required = true) Long gid) {
        return ApiCall.invoke(() -> CommonResult.successResponse(groupAnnouncementManager.getAnnouncementList(limit, currentPage, gid)));
    }

    @GetMapping("/get-admin-announcement-list")
    public CommonResult<IPage<AnnouncementVO>> getAdminAnnouncementList(@RequestParam(value = "limit", required = false) Integer limit,
                                                                        @RequestParam(value = "currentPage", required = false) Integer currentPage,
                                                                        @RequestParam(value = "gid", required = true) Long gid) {
        return ApiCall.invoke(() -> CommonResult.successResponse(groupAnnouncementManager.getAdminAnnouncementList(limit, currentPage, gid)));
    }

    @PostMapping("/announcement")
    public CommonResult<Void> addAnnouncement(@RequestBody Announcement announcement) {
        return ApiCall.execute(() -> groupAnnouncementManager.addAnnouncement(announcement));
    }

    @PutMapping("/announcement")
    public CommonResult<Void> updateAnnouncement(@RequestBody Announcement announcement) {
        return ApiCall.execute(() -> groupAnnouncementManager.updateAnnouncement(announcement));
    }

    @DeleteMapping("/announcement")
    public CommonResult<Void> deleteAnnouncement(@RequestParam(value = "aid", required = true) Long aid) {
        return ApiCall.execute(() -> groupAnnouncementManager.deleteAnnouncement(aid));
    }

}
