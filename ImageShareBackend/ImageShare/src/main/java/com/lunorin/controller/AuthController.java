package com.lunorin.controller;

import com.lunorin.interceptor.AuthInterceptor;
import com.lunorin.pojo.LoginRequest;
import com.lunorin.pojo.RegisterRequest;
import com.lunorin.pojo.Result;
import com.lunorin.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

//认证接口
@RestController
@RequestMapping("/auth")
public class AuthController {
    @Autowired
    private AuthService authService;

    //登录并返回 Token 与用户信息
    @PostMapping("/login")
    public Result<Map<String, Object>> login(@RequestBody LoginRequest request) {
        return Result.success(authService.login(request));
    }

    //获取当前登录用户
    @GetMapping("/me")
    public Result<Map<String, Object>> me(HttpServletRequest request) {
        return Result.success(authService.getCurrentUser(AuthInterceptor.currentUser(request)));
    }

    //退出登录
    @PostMapping("/logout")
    public Result<Void> logout(HttpServletRequest request) {
        authService.logout(AuthInterceptor.currentToken(request));
        return Result.success();
    }

    //注册分享者账户
    @PostMapping("/register")
    public Result<Map<String, Object>> register(@RequestBody RegisterRequest request) {
        return Result.success(authService.register(request));
    }
}