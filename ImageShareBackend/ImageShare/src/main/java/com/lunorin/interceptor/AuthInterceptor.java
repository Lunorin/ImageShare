package com.lunorin.interceptor;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lunorin.annotation.RequireRole;
import com.lunorin.mapper.UserMapper;
import com.lunorin.pojo.Result;
import com.lunorin.pojo.User;
import com.lunorin.utils.JwtUtil;
import com.lunorin.utils.TokenBlacklist;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Map;

//登录状态与角色权限校验
@Component
public class AuthInterceptor implements HandlerInterceptor {
    public static final String ATTR_CURRENT_USER = "currentUser";
    public static final String ATTR_CURRENT_TOKEN = "currentToken";

    @Autowired
    private UserMapper userMapper;
    @Autowired
    private TokenBlacklist tokenBlacklist;
    @Autowired
    private ObjectMapper objectMapper;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        String token = JwtUtil.extractToken(request.getHeader("Authorization"));
        if (token == null || tokenBlacklist.contains(token)) {
            writeError(response, 401, 40101, "未登录或 Token 无效");
            return false;
        }
        User user;
        try {
            Map<String, Object> claims = JwtUtil.parseToken(token);
            Object id = claims.get("id");
            if (id == null) {
                writeError(response, 401, 40101, "未登录或 Token 无效");
                return false;
            }
            user = userMapper.selectById(((Number) id).longValue());
        } catch (Exception e) {
            writeError(response, 401, 40101, "未登录或 Token 无效");
            return false;
        }
        if (user == null) {
            writeError(response, 401, 40101, "未登录或 Token 无效");
            return false;
        }
        //标注者被管理员停用后立即失去接口访问权限
        if ("annotator".equals(user.getRole()) && Boolean.FALSE.equals(user.getAuthorized())) {
            writeError(response, 403, 40301, "账号未授权");
            return false;
        }
        RequireRole requireRole = findRequireRole(handler);
        if (requireRole != null && Arrays.stream(requireRole.value()).noneMatch(role -> role.equals(user.getRole()))) {
            writeError(response, 403, 40301, "无权限访问");
            return false;
        }
        request.setAttribute(ATTR_CURRENT_USER, user);
        request.setAttribute(ATTR_CURRENT_TOKEN, token);
        return true;
    }

    //读取方法或控制器上的角色要求
    private RequireRole findRequireRole(Object handler) {
        if (!(handler instanceof HandlerMethod)) {
            return null;
        }
        HandlerMethod handlerMethod = (HandlerMethod) handler;
        RequireRole requireRole = handlerMethod.getMethodAnnotation(RequireRole.class);
        if (requireRole == null) {
            requireRole = handlerMethod.getBeanType().getAnnotation(RequireRole.class);
        }
        return requireRole;
    }

    private void writeError(HttpServletResponse response, int status, int code, String message) throws Exception {
        response.setStatus(status);
        response.setContentType("application/json");
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getWriter().write(objectMapper.writeValueAsString(Result.error(code, message)));
    }

    //获取当前登录用户
    public static User currentUser(HttpServletRequest request) {
        return (User) request.getAttribute(ATTR_CURRENT_USER);
    }

    //获取当前请求携带的 Token
    public static String currentToken(HttpServletRequest request) {
        return (String) request.getAttribute(ATTR_CURRENT_TOKEN);
    }
}