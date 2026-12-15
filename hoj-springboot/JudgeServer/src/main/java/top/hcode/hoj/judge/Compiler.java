package top.hcode.hoj.judge;

import cn.hutool.extra.spring.SpringUtil;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import org.springframework.util.StringUtils;
import top.hcode.hoj.common.exception.CompileError;
import top.hcode.hoj.common.exception.SubmitError;
import top.hcode.hoj.common.exception.SystemError;
import top.hcode.hoj.judge.entity.LanguageConfig;
import top.hcode.hoj.util.Constants;
import top.hcode.hoj.util.JudgeUtils;

import java.nio.file.Paths;
import java.util.HashMap;
import java.util.List;

/**
 * @Author: Himit_ZH
 * @Date: 2021/4/16 12:14
 * @Description: 判题流程解耦重构2.0，该类只负责编译
 */
public class Compiler {
    private static final java.util.regex.Pattern FIRST_HEADER = java.util.regex.Pattern.compile(
            "\\A\\s*#include[ \\t]*<bits/stdc[+][+][.]h>[ \\t]*(?:\\R|$)");

    public static String compile(LanguageConfig languageConfig, String code,
                                 String language, HashMap<String, String> extraFiles) throws SystemError, CompileError, SubmitError {

        if (languageConfig == null) {
            throw new RuntimeException("Unsupported language " + language);
        }

        List<String> command = parseCompileCommand(languageConfig.getCompileCommand());
        // Each standard and optimization level needs a matching GCC precompiled header.
        boolean allCpp = Boolean.parseBoolean(System.getenv("HOJ_CPP_PCH"));
        boolean legacy = "C++ 17".equals(language) && Boolean.parseBoolean(System.getenv("HOJ_CPP17_PCH"));
        if ((allCpp || legacy) && "main.cpp".equals(languageConfig.getSrcName())
                && (extraFiles == null || extraFiles.isEmpty()) && FIRST_HEADER.matcher(code).find()) {
            String variant = command.contains("-std=c++14") ? "cpp14"
                    : command.contains("-std=c++17") ? "cpp17"
                    : command.contains("-std=c++2a") ? "cpp20"
                    : command.contains("-std=c++23") ? "cpp23" : null;
            if (variant != null) {
                command.add(1, "-isystem");
                command.add(2, "/usr/local/hoj-pch/" + variant + (command.contains("-O2") ? "-o2" : ""));
            }
        }
        JSONArray result = SandboxRun.compile(languageConfig.getMaxCpuTime(),
                languageConfig.getMaxRealTime(),
                languageConfig.getMaxMemory(),
                256 * 1024 * 1024L,
                languageConfig.getSrcName(),
                languageConfig.getExeName(),
                command,
                languageConfig.getCompileEnvs(),
                code,
                extraFiles,
                true
        );
        JSONObject compileResult = (JSONObject) result.get(0);
        if (compileResult.getInt("status").intValue() != Constants.Judge.STATUS_ACCEPTED.getStatus()) {
            throw new CompileError("Compile Error.", ((JSONObject) compileResult.get("files")).getStr("stdout"),
                    ((JSONObject) compileResult.get("files")).getStr("stderr"));
        }

        String fileId = ((JSONObject) compileResult.get("fileIds")).getStr(languageConfig.getExeName());
        if (StringUtils.isEmpty(fileId)) {
            throw new SubmitError("Executable file not found.", ((JSONObject) compileResult.get("files")).getStr("stdout"),
                    ((JSONObject) compileResult.get("files")).getStr("stderr"));
        }
        return fileId;
    }

    public static Boolean compileSpj(String code, Long pid, String language, HashMap<String, String> extraFiles) throws SystemError {

        LanguageConfigLoader languageConfigLoader = SpringUtil.getBean(LanguageConfigLoader.class);
        LanguageConfig languageConfig = languageConfigLoader.getLanguageConfigByName("SPJ-" + language);

        if (languageConfig == null) {
            throw new RuntimeException("Unsupported SPJ language:" + language);
        }

        compileJudgeProgram(languageConfig, code, extraFiles, pid, Constants.JudgeDir.SPJ_WORKPLACE_DIR,
                "Special Judge Code Compile Error.");
        return true;
    }


    public static Boolean compileInteractive(String code, Long pid, String language, HashMap<String, String> extraFiles) throws SystemError {

        LanguageConfigLoader languageConfigLoader = SpringUtil.getBean(LanguageConfigLoader.class);
        LanguageConfig languageConfig = languageConfigLoader.getLanguageConfigByName("INTERACTIVE-" + language);

        if (languageConfig == null) {
            throw new RuntimeException("Unsupported interactive language:" + language);
        }

        compileJudgeProgram(languageConfig, code, extraFiles, pid, Constants.JudgeDir.INTERACTIVE_WORKPLACE_DIR,
                "Interactive Judge Code Compile Error.");
        return true;
    }

    private static void compileJudgeProgram(LanguageConfig languageConfig, String code,
                                            HashMap<String, String> extraFiles, Long pid,
                                            Constants.JudgeDir workplace, String errorMessage) throws SystemError {
        JSONArray res = SandboxRun.compile(languageConfig.getMaxCpuTime(),
                languageConfig.getMaxRealTime(),
                languageConfig.getMaxMemory(),
                256 * 1024 * 1024L,
                languageConfig.getSrcName(),
                languageConfig.getExeName(),
                parseCompileCommand(languageConfig.getCompileCommand()),
                languageConfig.getCompileEnvs(),
                code,
                extraFiles,
                pid != null
        );
        JSONObject compileResult = (JSONObject) res.get(0);
        JSONObject fileIds = compileResult.getJSONObject("fileIds");
        String fileId = fileIds == null ? null : fileIds.getStr(languageConfig.getExeName());
        try {
            if (compileResult.getInt("status").intValue() != Constants.Judge.STATUS_ACCEPTED.getStatus()) {
                JSONObject files = compileResult.getJSONObject("files");
                String stdout = files == null ? null : files.getStr("stdout");
                String stderr = files == null ? null : files.getStr("stderr");
                throw new SystemError(errorMessage, stdout,
                        StringUtils.isEmpty(stderr) ? compileResult.getStr("error", errorMessage) : stderr);
            }
            if (pid != null) {
                if (StringUtils.isEmpty(fileId)) {
                    throw new SystemError(errorMessage, null, "Compiled judge executable was not found.");
                }
                SandboxRun.saveExecutable(fileId, Paths.get(workplace.getContent(), pid.toString(), languageConfig.getExeName()));
            }
        } finally {
            if (!StringUtils.isEmpty(fileId)) {
                SandboxRun.delFile(fileId);
            }
        }
    }

    private static List<String> parseCompileCommand(String command) {
        return JudgeUtils.translateCommandline(command);
    }
}