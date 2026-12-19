package com.lunorin.service.impl;

import com.lunorin.exception.BizException;
import com.lunorin.mapper.UserMapper;
import com.lunorin.pojo.LoginRequest;
import com.lunorin.pojo.RegisterRequest;
import com.lunorin.pojo.User;
import com.lunorin.service.AuthService;
import com.lunorin.utils.JwtUtil;
import com.lunorin.utils.TokenBlacklist;
import com.lunorin.utils.ValidateUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

//认证业务实现
@Service
public class AuthServiceImpl implements AuthService {
    @Autowired
    private UserMapper userMapper;
    @Autowired
    private TokenBlacklist tokenBlacklist;

    //校验用户名密码和角色后签发 Token
    @Override
    public Map<String, Object> login(LoginRequest request) {
        if (request == null || ValidateUtil.isBlank(request.getUsername())
                || ValidateUtil.isBlank(request.getPassword()) || ValidateUtil.isBlank(request.getRole())) {
            throw BizException.badRequest("用户名、密码和角色不能为空");
        }
        User user = userMapper.findByUsername(request.getUsername().trim());
        if (user == null || !user.getPassword().equals(request.getPassword())) {
            throw BizException.badRequest("用户名或密码错误");
        }
        //登录角色必须与用户实际角色一致，防止越权
        if (!user.getRole().equals(request.getRole().trim())) {
            throw BizException.forbidden("角色与用户实际角色不一致");
        }
        if ("annotator".equals(user.getRole()) && Boolean.FALSE.equals(user.getAuthorized())) {
            throw BizException.forbidden("账号未授权");
        }

        Map<String, Object> claims = new HashMap<>();
        claims.put("id", user.getId());
        claims.put("username", user.getUsername());
        claims.put("role", user.getRole());
        String token = JwtUtil.genToken(claims);

        Map<String, Object> userData = new LinkedHashMap<>();
        userData.put("id", user.getId());
        userData.put("username", user.getUsername());
        userData.put("displayName", user.getDisplayName());
        userData.put("role", user.getRole());

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("token", token);
        data.put("user", userData);
        return data;
    }

    //返回当前用户的详细信息
    @Override
    public Map<String, Object> getCurrentUser(User user) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", user.getId());
        data.put("username", user.getUsername());
        data.put("displayName", user.getDisplayName());
        data.put("role", user.getRole());
        data.put("email", user.getEmail());
        data.put("authorized", user.getAuthorized());
        return data;
    }

    //将退出的 Token 加入黑名单
    @Override
    public void logout(String token) {
        if (!ValidateUtil.isBlank(token)) {
            tokenBlacklist.add(token, System.currentTimeMillis() + JwtUtil.TOKEN_TTL_MS);
        }
    }

    //注册分享者账户
    @Override
    public Map<String, Object> register(RegisterRequest request) {
        if (request == null) {
            throw BizException.badRequest("请求参数错误");
        }
        ValidateUtil.validateAccount(request.getUsername(), request.getPassword(),
                request.getDisplayName(), request.getEmail());
        String username = request.getUsername().trim();
        if (userMapper.findByUsername(username) != null) {
            throw BizException.conflict("用户名已存在");
        }
        String email = ValidateUtil.trimToNull(request.getEmail());
        if (email != null && userMapper.findByEmail(email) != null) {
            throw BizException.conflict("邮箱已被使用");
        }

        User user = new User();
        user.setUsername(username);
        user.setPassword(request.getPassword());
        user.setDisplayName(request.getDisplayName().trim());
        user.setEmail(email);
        user.setRole("sharer");
        user.setAuthorized(true);
        user.setBio(ValidateUtil.trimToNull(request.getBio()));
        LocalDateTime now = LocalDateTime.now();
        user.setCreatedAt(now);
        user.setUpdatedAt(now);
        userMapper.insert(user);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", user.getId());
        data.put("username", user.getUsername());
        data.put("displayName", user.getDisplayName());
        data.put("email", user.getEmail());
        data.put("role", user.getRole());
        data.put("authorized", user.getAuthorized());
        data.put("bio", user.getBio());
        data.put("createdAt", user.getCreatedAt());
        return data;
    }
}