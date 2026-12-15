package top.hcode.hoj.service.award;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;
import lombok.Value;
import org.springframework.stereotype.Service;
import top.hcode.hoj.common.result.CommonResult;
import top.hcode.hoj.mapper.TeamAwardMapper;
import top.hcode.hoj.mapper.UserInfoMapper;
import top.hcode.hoj.pojo.award.TeamAward;
import top.hcode.hoj.pojo.entity.user.UserInfo;

import java.time.LocalDate;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class TeamAwardService {

    private static final Pattern MEDAL_NAME = Pattern.compile(
            "^[金银銀铜銅]$|[金银銀铜銅](?:奖|獎|牌)|\\b(gold|silver|bronze)\\b", Pattern.CASE_INSENSITIVE);
    private static final int MAX_MEMBERS = 3;
    private static final int MAX_MEMBER_NAME_LENGTH = 50;

    private final TeamAwardMapper awardMapper;
    private final UserInfoMapper userMapper;

    public IPage<AwardView<String>> listPublic(int currentPage, int limit) {
        return findAwards(currentPage, limit).convert(award -> new AwardView<>(
                award.getId(), award.getCompetitionName(), award.getAwardName(), award.getAwardDate(),
                medal(award.getAwardName()), readMembers(award).stream().map(Member::getName).collect(Collectors.toList())));
    }

    public IPage<AwardView<Member>> listAdmin(int currentPage, int limit) {
        return findAwards(currentPage, limit).convert(award -> new AwardView<>(
                award.getId(), award.getCompetitionName(), award.getAwardName(), award.getAwardDate(),
                medal(award.getAwardName()), readMembers(award)));
    }

    public CommonResult<Long> save(Long id, AwardForm form) {
        if (form == null || StrUtil.isBlank(form.getCompetitionName()) || StrUtil.isBlank(form.getAwardName())
                || form.getAwardDate() == null) {
            return CommonResult.errorResponse("请填写比赛名称、奖项名称和获奖日期");
        }
        String competitionName = form.getCompetitionName().trim();
        String awardName = form.getAwardName().trim();
        if (competitionName.length() > 200 || awardName.length() > 100) {
            return CommonResult.errorResponse("比赛名称最多 200 字，奖项名称最多 100 字");
        }
        if (form.getAwardDate().getYear() < 1000 || form.getAwardDate().getYear() > 9999) {
            return CommonResult.errorResponse("请选择有效的获奖日期");
        }

        List<String> membersInput = form.getMemberNames() == null ? form.getMemberIds() : form.getMemberNames();
        if (membersInput == null || membersInput.isEmpty() || membersInput.size() > MAX_MEMBERS) {
            return CommonResult.errorResponse("参赛队员人数须为 1 至 3 人");
        }
        TeamAward award = id == null ? new TeamAward() : awardMapper.selectById(id);
        if (award == null) {
            return CommonResult.errorResponse("获奖记录不存在");
        }

        List<Member> members;
        if (form.getMemberNames() != null) {
            List<String> names = membersInput.stream().map(StrUtil::trim).collect(Collectors.toList());
            if (names.stream().anyMatch(name -> StrUtil.isBlank(name) || name.length() > MAX_MEMBER_NAME_LENGTH)) {
                return CommonResult.errorResponse("请输入参赛队员姓名，每个姓名最多 50 字");
            }
            members = names.stream().map(name -> new Member(null, name)).collect(Collectors.toList());
        } else {
            Set<String> memberIds = new LinkedHashSet<>(membersInput);
            if (memberIds.size() != membersInput.size()
                    || memberIds.stream().anyMatch(uid -> StrUtil.isBlank(uid) || uid.length() > 32)) {
                return CommonResult.errorResponse("请选择有效且不重复的参赛队员");
            }
            members = resolveLegacyMembers(award, memberIds);
            if (members.stream().anyMatch(Objects::isNull)) {
                return CommonResult.errorResponse("有参赛队员不存在，请重新选择");
            }
        }

        award.setCompetitionName(competitionName);
        award.setAwardName(awardName);
        award.setAwardDate(form.getAwardDate());
        award.setMembers(JSONUtil.toJsonStr(members));
        int saved = id == null ? awardMapper.insert(award) : awardMapper.updateById(award);
        return saved == 1 ? CommonResult.successResponse(award.getId()) : CommonResult.errorResponse("获奖记录不存在");
    }

    public CommonResult<Void> delete(Long id) {
        return awardMapper.deleteById(id) == 1
                ? CommonResult.successResponse() : CommonResult.errorResponse("获奖记录不存在");
    }

    private IPage<TeamAward> findAwards(int currentPage, int limit) {
        return awardMapper.selectPage(new Page<>(Math.max(1, currentPage), Math.max(1, Math.min(50, limit))),
                Wrappers.<TeamAward>lambdaQuery().orderByDesc(TeamAward::getAwardDate, TeamAward::getId));
    }

    private List<Member> readMembers(TeamAward award) {
        return award.getMembers() == null ? Collections.emptyList()
                : JSONUtil.toList(JSONUtil.parseArray(award.getMembers()), Member.class);
    }

    private List<Member> resolveLegacyMembers(TeamAward award, Set<String> memberIds) {
        // Keep the recorded name of a previously selected user if the account has been removed.
        Map<String, Member> members = readMembers(award).stream().filter(member -> member.getUserId() != null)
                .collect(Collectors.toMap(Member::getUserId, Function.identity()));
        for (UserInfo user : userMapper.selectList(Wrappers.<UserInfo>lambdaQuery()
                .select(UserInfo::getUuid, UserInfo::getRealname, UserInfo::getUsername)
                .in(UserInfo::getUuid, memberIds))) {
            String name = StrUtil.isBlank(user.getRealname()) ? user.getUsername() : user.getRealname().trim();
            members.put(user.getUuid(), new Member(user.getUuid(), name));
        }
        return memberIds.stream().map(members::get).collect(Collectors.toList());
    }

    private String medal(String name) {
        Matcher match = MEDAL_NAME.matcher(name);
        if (!match.find()) {
            return "other";
        }
        switch (match.group().toLowerCase(Locale.ROOT).charAt(0)) {
            case '金':
            case 'g':
                return "gold";
            case '银':
            case '銀':
            case 's':
                return "silver";
            default:
                return "bronze";
        }
    }

    @Data
    public static class AwardForm {
        private String competitionName;
        private String awardName;
        private LocalDate awardDate;
        private List<String> memberNames;
        private List<String> memberIds;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Member {
        private String userId;
        private String name;
    }

    @Value
    public static class AwardView<T> {
        Long id;
        String competitionName;
        String awardName;
        LocalDate awardDate;
        String medal;
        List<T> members;
    }
}
