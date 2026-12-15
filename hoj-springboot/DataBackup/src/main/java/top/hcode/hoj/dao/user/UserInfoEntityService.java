package top.hcode.hoj.dao.user;

import org.springframework.beans.factory.annotation.Autowired;
import top.hcode.hoj.pojo.dto.RegisterDTO;
import top.hcode.hoj.pojo.entity.user.UserInfo;
import top.hcode.hoj.mapper.UserInfoMapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;
import top.hcode.hoj.utils.Constants;
import top.hcode.hoj.utils.RedisUtils;

import java.util.List;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author Himit_ZH
 * @since 2020-10-23
 */
@Service
public class UserInfoEntityService extends ServiceImpl<UserInfoMapper, UserInfo> {


    @Autowired
    private RedisUtils redisUtils;

    public Boolean addUser(RegisterDTO registerDto) {
        return baseMapper.addUser(registerDto) == 1;
    }

    public List<String> getSuperAdminUidList() {

        String cacheKey = Constants.Account.SUPER_ADMIN_UID_LIST_CACHE.getCode();
        List<String> superAdminUidList = (List<String>) redisUtils.get(cacheKey);
        if (superAdminUidList == null) {
            superAdminUidList = baseMapper.getSuperAdminUidList();
            redisUtils.set(cacheKey, superAdminUidList, 12 * 3600);
        }
        return superAdminUidList;
    }

    public List<String> getProblemAdminUidList() {
        return baseMapper.getProblemAdminUidList();
    }

}
