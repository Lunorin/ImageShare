package com.lunorin.service;

import com.lunorin.pojo.LoginRequest;
import com.lunorin.pojo.RegisterRequest;
import com.lunorin.pojo.User;

import java.util.Map;

//认证业务
public interface AuthService {

    //登录并签发 Token
    Map<String, Object> login(LoginRequest request);

    //获取当前登录用户信息
    Map<String, Object> getCurrentUser(User user);

    //退出登录，将 Token 加入黑名单
    void logout(String token);

    //注册分享者
    Map<String, Object> register(RegisterRequest request);
}