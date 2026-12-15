package top.hcode.hoj.dao.group;

import top.hcode.hoj.mapper.GroupAnnouncementMapper;
import top.hcode.hoj.pojo.entity.common.Announcement;
import top.hcode.hoj.pojo.vo.AnnouncementVO;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * @Author: LengYun
 * @Date: 2022/3/11 13:36
 * @Description:
 */
@Service
public class GroupAnnouncementEntityService extends ServiceImpl<GroupAnnouncementMapper, Announcement> {


    public IPage<AnnouncementVO> getAnnouncementList(int limit, int currentPage, Long gid) {
        IPage<AnnouncementVO> iPage = new Page<>(currentPage, limit);

        List<AnnouncementVO> announcementList = baseMapper.getAnnouncementList(iPage, gid);

        return iPage.setRecords(announcementList);
    }

    public IPage<AnnouncementVO> getAdminAnnouncementList(int limit, int currentPage, Long gid) {
        IPage<AnnouncementVO> iPage = new Page<>(currentPage, limit);

        List<AnnouncementVO> announcementList = baseMapper.getAdminAnnouncementList(iPage, gid);

        return iPage.setRecords(announcementList);
    }

}
