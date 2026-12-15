package top.hcode.hoj.controller.file;


import top.hcode.hoj.common.result.ApiCall;
import top.hcode.hoj.manager.file.ImportHydroProblemManager;
import org.apache.shiro.authz.annotation.RequiresAuthentication;
import org.apache.shiro.authz.annotation.RequiresRoles;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.multipart.MultipartFile;
import top.hcode.hoj.common.result.CommonResult;

/**
 * @Author: Himit_ZH
 * @Date: 2022/10/16 00:19
 * @Description:
 */

@Controller
@RequestMapping("/api/file")
public class ImportHydroProblemController {

    @Autowired
    private ImportHydroProblemManager importHydroProblemManager;

    /**
     * @param file
     * @MethodName importQDOJProblem
     * @Description zip文件导入题目 仅超级管理员可操作
     * @Return
     * @Since 2022/10/16
     */
    @RequiresRoles("root")
    @RequiresAuthentication
    @ResponseBody
    @PostMapping("/import-hydro-problem")
    public CommonResult<Void> importHydroProblem(@RequestParam("file") MultipartFile file) {
        return ApiCall.execute(() -> importHydroProblemManager.importHydroProblem(file));
    }


}