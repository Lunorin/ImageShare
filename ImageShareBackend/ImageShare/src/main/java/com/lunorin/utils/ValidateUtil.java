package com.lunorin.utils;

import com.lunorin.exception.BizException;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;

//通用参数校验工具
public class ValidateUtil {
    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");

    public static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    public static String trimToNull(String value) {
        return isBlank(value) ? null : value.trim();
    }

    //校验账户基础信息
    public static void validateAccount(String username, String password, String displayName, String email) {
        if (isBlank(username) || !username.trim().matches("^[a-zA-Z0-9_]{3,20}$")) {
            throw BizException.badRequest("用户名需为3-20位字母、数字或下划线");
        }
        if (isBlank(password) || password.length() < 6) {
            throw BizException.badRequest("密码至少6位");
        }
        if (isBlank(displayName)) {
            throw BizException.badRequest("显示名称不能为空");
        }
        if (!isBlank(email) && !email.trim().matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
            throw BizException.badRequest("邮箱格式不正确");
        }
    }

    //校验分页参数
    public static void validatePage(int page, int size) {
        if (page < 1) {
            throw BizException.badRequest("页码必须大于0");
        }
        if (size < 1 || size > 100) {
            throw BizException.badRequest("每页数量需在1-100之间");
        }
    }

    //解析 ISO 8601 时间字符串，兼容带时区偏移和不带时区偏移两种格式
    public static LocalDateTime parseDateTime(String text) {
        if (isBlank(text)) {
            return null;
        }
        String value = text.trim();
        try {
            return OffsetDateTime.parse(value).atZoneSameInstant(ZONE).toLocalDateTime();
        } catch (DateTimeParseException e) {
            try {
                return LocalDateTime.parse(value);
            } catch (DateTimeParseException ex) {
                throw BizException.badRequest("时间格式错误");
            }
        }
    }
}