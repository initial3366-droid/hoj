package top.hcode.hoj.dao.group;

import top.hcode.hoj.mapper.GroupContestMapper;
import top.hcode.hoj.pojo.entity.contest.Contest;
import top.hcode.hoj.pojo.vo.ContestVO;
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
public class GroupContestEntityService extends ServiceImpl<GroupContestMapper, Contest> {


    public IPage<ContestVO> getContestList(int limit, int currentPage, Long gid) {
        IPage<ContestVO> iPage = new Page<>(currentPage, limit);

        List<ContestVO> contestList = baseMapper.getContestList(iPage, gid);

        return iPage.setRecords(contestList);
    }

    public IPage<Contest> getAdminContestList(int limit, int currentPage, Long gid) {
        IPage<Contest> iPage = new Page<>(currentPage, limit);

        List<Contest> contestList = baseMapper.getAdminContestList(iPage, gid);

        return iPage.setRecords(contestList);
    }
}
