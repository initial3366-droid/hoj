package top.hcode.hoj.manager.oj;

import cn.hutool.core.map.MapUtil;
import cn.hutool.core.text.UnicodeUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import org.apache.shiro.SecurityUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;
import top.hcode.hoj.config.NacosSwitchConfig;
import top.hcode.hoj.config.SwitchConfig;
import top.hcode.hoj.config.WebConfig;
import top.hcode.hoj.dao.common.AnnouncementEntityService;
import top.hcode.hoj.dao.common.FileEntityService;
import top.hcode.hoj.dao.contest.ContestEntityService;
import top.hcode.hoj.dao.problem.ProblemEntityService;
import top.hcode.hoj.dao.user.UserRecordEntityService;
import top.hcode.hoj.pojo.entity.common.File;
import top.hcode.hoj.pojo.entity.problem.Problem;
import top.hcode.hoj.pojo.vo.*;
import top.hcode.hoj.utils.Constants;
import top.hcode.hoj.utils.RedisUtils;

import org.springframework.jdbc.core.JdbcTemplate;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import top.hcode.hoj.utils.InFlightRead;
import java.util.*;
import java.util.stream.Collectors;

/**
 * @Author: Himit_ZH
 * @Date: 2022/3/10 21:00
 * @Description:
 */
@Component
public class HomeManager {

    @Autowired
    private ContestEntityService contestEntityService;

    @Autowired
    private ConfigVO configVo;

    @Autowired
    private AnnouncementEntityService announcementEntityService;

    @Autowired
    private UserRecordEntityService userRecordEntityService;

    @Autowired
    private RedisUtils redisUtils;

    @Autowired
    private FileEntityService fileEntityService;

    @Autowired
    private ProblemEntityService problemEntityService;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private NacosSwitchConfig nacosSwitchConfig;

    private final InFlightRead<LocalDate, List<ACMRankVO>> weekly = new InFlightRead<>();
    private final static String SUBMISSION_STATISTICS_KEY = "home_submission_statistics";

    /**
     * @MethodName getRecentContest
     * @Params
     * @Description 获取最近14天的比赛信息列表
     * @Return CommonResult
     * @Since 2020/12/29
     */
    public List<ContestVO> getRecentContest() {
        return contestEntityService.getWithinNext14DaysContests();
    }


    /**
     * @MethodName getHomeCarousel
     * @Params
     * @Description 获取主页轮播图
     * @Return
     * @Since 2021/9/4
     */
    public List<HashMap<String, Object>> getHomeCarousel() {
        List<File> fileList = fileEntityService.queryCarouselFileList();
        List<HashMap<String, Object>> apiList = fileList.stream().map(f -> {
            HashMap<String, Object> param = new HashMap<>(2);
            param.put("id", f.getId());
            param.put("url", Constants.File.IMG_API.getPath() + f.getName());
            return param;
        }).collect(Collectors.toList());
        return apiList;
    }


    /**
     * @MethodName getRecentSevenACRank
     * @Params
     * @Description 获取最近7天用户做题榜单
     * @Return
     * @Since 2021/1/15
     */
    public List<ACMRankVO> getRecentSevenACRank() {
        return weekly.run(LocalDate.now(), userRecordEntityService::getRecent7ACRank);
    }


    /**
     * @MethodName getRecentOtherContest
     * @Params
     * @Description 获取最近其他OJ的比赛信息列表
     * @Return CommonResult
     * @Since 2020/1/15
     */
    @Deprecated
    public List<HashMap<String, Object>> getRecentOtherContest() {
        String redisKey = Constants.Schedule.RECENT_OTHER_CONTEST.getCode();
        // 从redis获取比赛列表
        return (ArrayList<HashMap<String, Object>>) redisUtils.get(redisKey);
    }


    /**
     * @MethodName getCommonAnnouncement
     * @Params
     * @Description 获取主页公告列表
     * @Return CommonResult
     * @Since 2020/12/29
     */
    public IPage<AnnouncementVO> getCommonAnnouncement(Integer limit, Integer currentPage) {
        if (currentPage == null || currentPage < 1) currentPage = 1;
        if (limit == null || limit < 1) limit = 10;
        return announcementEntityService.getAnnouncementList(limit, currentPage, true);
    }

    /**
     * @MethodName getWebConfig
     * @Params
     * @Description 获取网站的基础配置。例如名字，缩写名字等等。
     * @Return
     * @Since 2020/12/29
     */
    public Map<Object, Object> getWebConfig() {
        SwitchConfig switchConfig = nacosSwitchConfig.getSwitchConfig();
        WebConfig webConfig = nacosSwitchConfig.getWebConfig();
        return MapUtil.builder().put("baseUrl", UnicodeUtil.toString(webConfig.getBaseUrl()))
                .put("name", UnicodeUtil.toString(webConfig.getName()))
                .put("shortName", UnicodeUtil.toString(webConfig.getShortName()))
                .put("register", webConfig.getRegister())
                .put("recordName", UnicodeUtil.toString(webConfig.getRecordName()))
                .put("recordUrl", UnicodeUtil.toString(webConfig.getRecordUrl()))
                .put("description", UnicodeUtil.toString(webConfig.getDescription()))
                .put("email", UnicodeUtil.toString(webConfig.getEmailUsername()))
                .put("projectName", UnicodeUtil.toString(webConfig.getProjectName()))
                .put("projectUrl", UnicodeUtil.toString(webConfig.getProjectUrl()))
                .put("openPublicDiscussion", switchConfig.getOpenPublicDiscussion())
                .put("openGroupDiscussion", switchConfig.getOpenGroupDiscussion())
                .put("openContestComment", switchConfig.getOpenContestComment())
                .map();
    }

    /**
     * @MethodName getRecentUpdatedProblemList
     * @Params
     * @Description 获取最近前十更新的题目（不包括比赛题目、私有题目）
     * @Return List<Problem>
     * @Since 2022/10/15
     */
    public List<RecentUpdatedProblemVO> getRecentUpdatedProblemList() {
        QueryWrapper<Problem> problemQueryWrapper = new QueryWrapper<>();
        problemQueryWrapper.select("id", "problem_id", "title", "type", "gmt_modified", "gmt_create");
        problemQueryWrapper.eq("auth", 1);
        problemQueryWrapper.eq("is_group", false);
        problemQueryWrapper.orderByDesc("gmt_create");
        problemQueryWrapper.last("limit 10");
        List<Problem> problemList = problemEntityService.list(problemQueryWrapper);
        if (!CollectionUtils.isEmpty(problemList)){
            return problemList.stream()
                    .map(this::convertUpdatedProblemVO)
                    .collect(Collectors.toList());
        }
        return new ArrayList<>();
    }

    private RecentUpdatedProblemVO convertUpdatedProblemVO(Problem problem) {
        return RecentUpdatedProblemVO.builder()
                .problemId(problem.getProblemId())
                .id(problem.getId())
                .title(problem.getTitle())
                .gmtCreate(problem.getGmtCreate())
                .gmtModified(problem.getGmtModified())
                .type(problem.getType())
                .build();
    }

    /**
     * 获取网站最近一周的提交状态（ac总量、提交总量）
     * @param forceRefresh
     * @return
     */
    public SubmissionStatisticsVO getLastWeekSubmissionStatistics(Boolean forceRefresh) {
        LocalDate today = LocalDate.now();
        String key = SUBMISSION_STATISTICS_KEY + ":" + today;
        if (!Boolean.TRUE.equals(forceRefresh) || !SecurityUtils.getSubject().hasRole("root")) {
            SubmissionStatisticsVO cached = (SubmissionStatisticsVO) redisUtils.get(key);
            if (cached != null) return cached;
        }
        LocalDate start = today.minusDays(6);
        DateTimeFormatter format = DateTimeFormatter.ofPattern("MM-dd");
        List<String> dates = new ArrayList<>(7);
        for (int i = 0; i < 7; i++) dates.add(start.plusDays(i).format(format));
        List<Long> accepted = new ArrayList<>(7);
        List<Long> total = new ArrayList<>(7);
        // One covering-index range per day. Aggregate even empty days without a temporary GROUP BY.
        String day = "SELECT ? AS day_num, COUNT(*) AS total, COUNT(CASE WHEN status=0 THEN 1 END) AS ac "
                + "FROM judge WHERE gmt_create >= ? AND gmt_create < ?";
        List<Object> bounds = new ArrayList<>(21);
        for (int i = 0; i < 7; i++) {
            bounds.add(i);
            bounds.add(start.plusDays(i));
            bounds.add(start.plusDays(i + 1));
        }
        jdbc.query(String.join(" UNION ALL ", Collections.nCopies(7, day)) + " ORDER BY day_num", row -> {
            total.add(row.getLong("total"));
            accepted.add(row.getLong("ac"));
        }, bounds.toArray());
        SubmissionStatisticsVO result = new SubmissionStatisticsVO();
        result.setDateStrList(dates);
        result.setAcCountList(accepted);
        result.setTotalCountList(total);
        redisUtils.set(key, result, 60 * 30);
        return result;
    }
}
