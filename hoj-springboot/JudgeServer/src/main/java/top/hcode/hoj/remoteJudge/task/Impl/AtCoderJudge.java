package top.hcode.hoj.remoteJudge.task.Impl;

import cn.hutool.core.map.MapUtil;
import cn.hutool.core.util.ReUtil;
import cn.hutool.http.HtmlUtil;
import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import cn.hutool.http.HttpUtil;
import lombok.extern.slf4j.Slf4j;
import top.hcode.hoj.remoteJudge.entity.RemoteJudgeDTO;
import top.hcode.hoj.remoteJudge.entity.RemoteJudgeRes;
import top.hcode.hoj.remoteJudge.task.RemoteJudgeStrategy;
import top.hcode.hoj.util.Constants;

import java.net.HttpCookie;
import java.util.HashMap;
import top.hcode.hoj.pojo.bo.AtCoderLanguages;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * @Author: Himit_ZH
 * @Date: 2022/1/28 23:20
 * @Description:
 */
@Slf4j(topic = "hoj")
public class AtCoderJudge extends RemoteJudgeStrategy {

    public static final String HOST = "https://atcoder.jp";
    public static final String LOGIN_URL = "/login";
    public static final String SUBMIT_URL = "/contests/%s/submit";
    public static final String SUBMISSION_RESULT_URL = "/contests/%s/submissions/%s";

    public static Map<String, String> headers = MapUtil
            .builder(new HashMap<String, String>())
            .put("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/89.0.4389.90 Safari/537.36")
            .map();

    private static final Map<String, Constants.Judge> statusMap = new HashMap<String, Constants.Judge>() {{
        put("CE", Constants.Judge.STATUS_COMPILE_ERROR);
        put("RE", Constants.Judge.STATUS_RUNTIME_ERROR);
        put("QLE", Constants.Judge.STATUS_RUNTIME_ERROR);
        put("OLE", Constants.Judge.STATUS_RUNTIME_ERROR);
        put("IE", Constants.Judge.STATUS_RUNTIME_ERROR);
        put("WA", Constants.Judge.STATUS_WRONG_ANSWER);
        put("AC", Constants.Judge.STATUS_ACCEPTED);
        put("TLE", Constants.Judge.STATUS_TIME_LIMIT_EXCEEDED);
        put("MLE", Constants.Judge.STATUS_MEMORY_LIMIT_EXCEEDED);
        put("WJ", Constants.Judge.STATUS_PENDING);
        put("WR", Constants.Judge.STATUS_PENDING); // Waiting Rejudge
        put("Judging", Constants.Judge.STATUS_JUDGING); // Waiting Rejudge
    }};


    @Override
    public void submit() {
        login();
        RemoteJudgeDTO remoteJudgeDTO = getRemoteJudgeDTO();
        if (remoteJudgeDTO.getLoginStatus() != 302) {
            log.error("Login to AtCoder failed, the response status:{}",
                    remoteJudgeDTO.getLoginStatus());
            throw new RuntimeException("[AtCoder] Failed to Login, the response status:" + remoteJudgeDTO.getLoginStatus());
        }

        HttpResponse response = trySubmit();

        if (response.getStatus() == 200) { // 说明被限制提交频率了，
            String timeStr = ReUtil.get("Wait for (\\d+) second to submit again.", response.body(), 1);
            if (timeStr != null) {
                int time = Integer.parseInt(timeStr);
                try {
                    TimeUnit.SECONDS.sleep(time + 1);
                } catch (InterruptedException e) {
                    e.printStackTrace();
                }
                response = trySubmit();
            }
        }

        if (response.getStatus() != 302) {
            log.error("Submit to AtCoder failed, the response status:{}, It may be that the frequency of submission operation is too fast. Please try later", response.getStatus());
            throw new RuntimeException("[AtCoder] Failed to Submit, the response status:" + response.getStatus());
        }

        // 停留3秒钟后再获取id，之后归还账号，避免提交频率过快
        try {
            TimeUnit.SECONDS.sleep(3);
        } catch (InterruptedException e) {
            e.printStackTrace();
        }

        Long maxRunId = getMaxRunId(remoteJudgeDTO.getUsername(), remoteJudgeDTO.getContestId(), remoteJudgeDTO.getCompleteProblemId());

        remoteJudgeDTO.setCookies(remoteJudgeDTO.getCookies())
                .setSubmitId(maxRunId);

    }

    private HttpResponse trySubmit() {
        RemoteJudgeDTO remoteJudgeDTO = getRemoteJudgeDTO();
        List<HttpCookie> cookies = remoteJudgeDTO.getCookies();
        String csrfToken = remoteJudgeDTO.getCsrfToken();

        String submitUrl = HOST + String.format(SUBMIT_URL, remoteJudgeDTO.getContestId());
        HttpRequest request = HttpUtil.createPost(submitUrl);
        HttpRequest httpRequest = request.form(MapUtil.builder(new HashMap<String, Object>())
                .put("data.TaskScreenName", remoteJudgeDTO.getCompleteProblemId())
                .put("data.LanguageId", getLanguage(remoteJudgeDTO.getLanguage()))
                .put("sourceCode", remoteJudgeDTO.getUserCode())
                .put("csrf_token", csrfToken).map());
        httpRequest.cookie(cookies);
        HttpResponse response = httpRequest.execute();
        remoteJudgeDTO.setSubmitStatus(response.getStatus());
        return response;
    }

    @Override
    public RemoteJudgeRes result() {

        RemoteJudgeDTO remoteJudgeDTO = getRemoteJudgeDTO();

        String url = HOST + String.format(SUBMISSION_RESULT_URL, remoteJudgeDTO.getContestId(), remoteJudgeDTO.getSubmitId());
        String body = HttpUtil.get(url);
        String status = ReUtil.get("<th>Status</th>[\\s\\S]*?<td id=\"judge-status\" class=\"[\\s\\S]*?\"><span [\\s\\S]*?>([\\s\\S]*?)</span></td>", body, 1);
        Constants.Judge judgeStatus = statusMap.get(status);
        if (judgeStatus == Constants.Judge.STATUS_JUDGING || judgeStatus == Constants.Judge.STATUS_PENDING) {
            return RemoteJudgeRes.builder()
                    .status(judgeStatus.getStatus())
                    .build();
        }

        String time = ReUtil.get("<th>Exec Time</th>[\\s\\S]*?<td [\\s\\S]*?>([\\s\\S]*?) ms</td>", body, 1);
        String memory = ReUtil.get("<th>Memory</th>[\\s\\S]*?<td [\\s\\S]*?>([\\s\\S]*?) KB</td>", body, 1);

        RemoteJudgeRes remoteJudgeRes = RemoteJudgeRes.builder()
                .status(judgeStatus.getStatus())
                .time(time == null ? null : Integer.parseInt(time))
                .memory(memory == null ? null : Integer.parseInt(memory))
                .build();
        if (judgeStatus == Constants.Judge.STATUS_COMPILE_ERROR) {
            String CEInfo = ReUtil.get("<h4>Compile Error</h4>[\\s\\S]*?<pre>([\\s\\S]*?)</pre>", body, 1);
            remoteJudgeRes.setErrorInfo(HtmlUtil.unescape(CEInfo));
        }
        return remoteJudgeRes;
    }

    @Override
    public void login() {
        // 清除当前线程的cookies缓存
        HttpRequest.getCookieManager().getCookieStore().removeAll();

        RemoteJudgeDTO remoteJudgeDTO = getRemoteJudgeDTO();

        String csrfToken = getCsrfToken(HOST + LOGIN_URL);
        HttpRequest request = HttpUtil.createPost(HOST + LOGIN_URL);
        request.addHeaders(headers);
        HttpResponse response = request.form(MapUtil.builder(new HashMap<String, Object>())
                .put("username", remoteJudgeDTO.getUsername())
                .put("password", remoteJudgeDTO.getPassword())
                .put("csrf_token", csrfToken).map()).execute();

        remoteJudgeDTO.setLoginStatus(response.getStatus())
                .setCookies(response.getCookies())
                .setCsrfToken(csrfToken);
    }

    @Override
    public String getLanguage(String language) {
        var entry = AtCoderLanguages.ALL.get(language);
        return entry == null ? null : entry.id();
    }

    private Long getMaxRunId(String username, String contestId, String problemId) {
        // 清除当前线程的cookies缓存
        HttpRequest.getCookieManager().getCookieStore().removeAll();
        RemoteJudgeDTO remoteJudgeDTO = getRemoteJudgeDTO();
        String url = HOST + String.format("/contests/%s/submissions?f.Task=%s&f.User=%s", contestId, problemId, username);
        HttpRequest httpRequest = HttpUtil.createGet(url);
        httpRequest.cookie(remoteJudgeDTO.getCookies());
        httpRequest.addHeaders(headers);
        String body = httpRequest.execute().body();
        String maxRunId = ReUtil.get("<a href=\"/contests/" + contestId + "/submissions/(\\d+)\".*?>Detail</a>", body, 1);
        return maxRunId != null ? Long.parseLong(maxRunId) : -1L;
    }

    private String getCsrfToken(String url) {
        HttpRequest request = HttpUtil.createGet(url);
        request.addHeaders(headers);
        HttpResponse response = request.execute();
        String body = response.body();
        return ReUtil.get("var csrfToken = \"([\\s\\S]*?)\"", body, 1);
    }
}
