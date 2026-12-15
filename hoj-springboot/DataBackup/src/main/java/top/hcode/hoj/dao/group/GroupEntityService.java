package top.hcode.hoj.dao.group;

import top.hcode.hoj.mapper.GroupMapper;
import top.hcode.hoj.pojo.entity.group.Group;
import top.hcode.hoj.pojo.vo.GroupVO;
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
public class GroupEntityService extends ServiceImpl<GroupMapper, Group> {


    public IPage<GroupVO> getGroupList(int limit,
                                       int currentPage,
                                       String keyword,
                                       Integer auth,
                                       String uid,
                                       Boolean onlyMine,
                                       Boolean isRoot) {
        IPage<GroupVO> iPage = new Page<>(currentPage, limit);
        List<GroupVO> groupList = baseMapper.getGroupList(iPage, keyword, auth, uid, onlyMine,isRoot);

        return iPage.setRecords(groupList);
    }
}
