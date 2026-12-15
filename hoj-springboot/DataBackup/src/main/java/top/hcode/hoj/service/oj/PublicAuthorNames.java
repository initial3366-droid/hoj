package top.hcode.hoj.service.oj;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import top.hcode.hoj.mapper.UserInfoMapper;
import top.hcode.hoj.pojo.entity.user.UserInfo;

import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class PublicAuthorNames {

    private final UserInfoMapper users;

    public String byUid(String uid) {
        return byUids(Collections.singleton(uid)).get(uid);
    }

    public Map<String, String> byUids(Collection<String> uids) {
        Collection<String> present = uids.stream().filter(StringUtils::hasText).collect(Collectors.toSet());
        if (present.isEmpty()) {
            return Collections.emptyMap();
        }
        return users.selectList(Wrappers.<UserInfo>lambdaQuery()
                .select(UserInfo::getUuid, UserInfo::getRealname)
                .in(UserInfo::getUuid, present)).stream()
                .filter(user -> StringUtils.hasText(user.getRealname()))
                .collect(Collectors.toMap(UserInfo::getUuid, UserInfo::getRealname));
    }

    public String byUsername(String username) {
        if (!StringUtils.hasText(username)) {
            return null;
        }
        UserInfo user = users.selectOne(Wrappers.<UserInfo>lambdaQuery()
                .select(UserInfo::getRealname).eq(UserInfo::getUsername, username));
        return user == null ? null : user.getRealname();
    }
}
