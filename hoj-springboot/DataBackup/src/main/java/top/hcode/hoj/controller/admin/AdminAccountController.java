package top.hcode.hoj.controller.admin;

import top.hcode.hoj.common.result.ApiCall;
import top.hcode.hoj.manager.oj.PassportManager;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.apache.shiro.authz.annotation.Logical;
import org.apache.shiro.authz.annotation.RequiresAuthentication;
import org.apache.shiro.authz.annotation.RequiresRoles;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import top.hcode.hoj.common.result.CommonResult;

import top.hcode.hoj.pojo.dto.LoginDTO;

import top.hcode.hoj.pojo.vo.UserInfoVO;



/**
 * @Author: Himit_ZH
 * @Date: 2020/12/2 21:23
 * @Description:
 */
@RestController
@RequestMapping("/api/admin")
public class AdminAccountController {

    @Autowired
    private PassportManager passportManager;

    @PostMapping("/login")
    public CommonResult<UserInfoVO> login(@Validated @RequestBody LoginDTO loginDto,
                                         HttpServletResponse response, HttpServletRequest request) {
        return ApiCall.invoke(() -> CommonResult.successResponse(passportManager.login(loginDto, response, request, true)));
    }

    @GetMapping("/logout")
    @RequiresAuthentication
    @RequiresRoles(value = {"root","admin","problem_admin"},logical = Logical.OR)
    public CommonResult<Void> logout() {
        passportManager.logout();
        return CommonResult.successResponse("退出登录成功！");
    }

}