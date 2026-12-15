package top.hcode.hoj.dao;

import cn.hutool.core.map.MapUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.info.BuildProperties;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.stereotype.Service;
import top.hcode.hoj.judge.SandboxRun;
import top.hcode.hoj.mapper.JudgeServerMapper;
import top.hcode.hoj.pojo.entity.judge.JudgeServer;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.List;

/**
 * @Author: Himit_ZH
 * @Date: 2021/4/15 11:27
 * @Description:
 */
@Service
@Slf4j(topic = "hoj")
@RefreshScope
public class JudgeServerEntityService extends ServiceImpl<JudgeServerMapper, JudgeServer> {


    @Autowired(required = false)
    private BuildProperties build;

    @Value("${hoj-judge-server.max-task-num}")
    private Integer maxTaskNum;

    @Value("${hoj-judge-server.remote-judge.open}")
    private Boolean isOpenRemoteJudge;

    @Value("${hoj-judge-server.remote-judge.max-task-num}")
    private Integer RemoteJudgeMaxTaskNum;

    @Value("${hoj-judge-server.name}")
    private String name;

    @Value("${hoj.sandbox.languages:}")
    private String sandboxLanguages;

    public HashMap<String, Object> getJudgeServerInfo() {

        HashMap<String, Object> res = new HashMap<>();

        res.put("version", build == null ? "development" : build.getVersion());
        if (build != null && build.getTime() != null) res.put("builtAt", build.getTime().toString());
        res.put("currentTime", new Date());
        res.put("judgeServerName", name);
        res.put("cpu", Runtime.getRuntime().availableProcessors());
        List<String> languages = new ArrayList<>(Arrays.asList("G++ 9.4.0", "GCC 9.4.0", "Python 3.7.5",
                "Python 2.7.17", "OpenJDK 1.8", "Golang 1.19", "C# Mono 4.6.2",
                "PHP 7.2.24","JavaScript Node 14.19.0","JavaScript V8 8.4.109",
                "PyPy 2.7.18 (7.3.9)","PyPy 3.9.17 (7.3.12)", "Ruby 2.5.1", "Rust 1.65.0"));
        if (Files.isExecutable(Paths.get("/usr/local/hoj-gcc14/bin/hoj-g++"))) {
            languages.add("G++ 14.4.0 (C++23)");
        }
        res.put("languages", sandboxLanguages.isBlank() ? languages : Arrays.asList(sandboxLanguages.split(",")));

        if (maxTaskNum == -1) {
            res.put("maxTaskNum", Runtime.getRuntime().availableProcessors() + 1);
        } else {
            res.put("maxTaskNum", maxTaskNum);
        }
        if (isOpenRemoteJudge) {
            res.put("isOpenRemoteJudge", true);
            if (RemoteJudgeMaxTaskNum == -1) {
                res.put("remoteJudgeMaxTaskNum", Runtime.getRuntime().availableProcessors() * 2 + 1);
            } else {
                res.put("remoteJudgeMaxTaskNum", RemoteJudgeMaxTaskNum);
            }
        }

        String versionResp = "";

        try {
            versionResp = SandboxRun.getRestTemplate().getForObject(SandboxRun.getSandboxBaseUrl() + "/version", String.class);
        } catch (Exception e) {
            res.put("SandBoxMsg", MapUtil.builder().put("error", e.getMessage()).map());
            return res;
        }

        res.put("SandBoxMsg", JSONUtil.parseObj(versionResp));
        return res;
    }
}