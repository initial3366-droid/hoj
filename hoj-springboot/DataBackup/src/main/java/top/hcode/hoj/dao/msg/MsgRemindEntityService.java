package top.hcode.hoj.dao.msg;


import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;
import top.hcode.hoj.mapper.MsgRemindMapper;
import top.hcode.hoj.pojo.entity.msg.MsgRemind;
import top.hcode.hoj.pojo.vo.UserMsgVO;
import top.hcode.hoj.pojo.vo.UserUnreadMsgCountVO;



/**
 * @Author: Himit_ZH
 * @Date: 2021/10/1 20:36
 * @Description:
 */
@Service
public class MsgRemindEntityService extends ServiceImpl<MsgRemindMapper, MsgRemind> {

    public UserUnreadMsgCountVO getUserUnreadMsgCount(String uid) {
        return baseMapper.getUserUnreadMsgCount(uid);
    }

    public IPage<UserMsgVO> getUserMsg(Page<UserMsgVO> page, String uid, String action) {
        return baseMapper.getUserMsg(page, uid, action);
    }

}