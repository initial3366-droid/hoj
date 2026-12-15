package top.hcode.hoj.dao.msg;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;
import top.hcode.hoj.mapper.UserSysNoticeMapper;
import top.hcode.hoj.pojo.entity.msg.UserSysNotice;
import top.hcode.hoj.pojo.vo.SysMsgVO;

/**
 * @Author: Himit_ZH
 * @Date: 2021/10/1 20:35
 * @Description:
 */
@Service
public class UserSysNoticeEntityService extends ServiceImpl<UserSysNoticeMapper, UserSysNotice> {


    public IPage<SysMsgVO> getSysNotice(int limit, int currentPage, String uid) {
        Page<SysMsgVO> page = new Page<>(currentPage, limit);
        return baseMapper.getSysOrMineNotice(page, uid, "Sys");
    }

    public IPage<SysMsgVO> getMineNotice(int limit, int currentPage, String uid) {
        Page<SysMsgVO> page = new Page<>(currentPage, limit);
        return baseMapper.getSysOrMineNotice(page, uid, "Mine");
    }

}