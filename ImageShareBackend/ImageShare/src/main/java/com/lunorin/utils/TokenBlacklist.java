package com.lunorin.utils;

import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

//已退出登录的 Token 黑名单，过期后自动清理
@Component
public class TokenBlacklist {
    private final Map<String, Long> blacklist = new ConcurrentHashMap<>();

    //记录已注销的 Token 及其过期时间
    public void add(String token, long expireAtMillis) {
        cleanup();
        blacklist.put(token, expireAtMillis);
    }

    //判断 Token 是否已被注销
    public boolean contains(String token) {
        cleanup();
        return blacklist.containsKey(token);
    }

    private void cleanup() {
        long now = System.currentTimeMillis();
        blacklist.entrySet().removeIf(entry -> entry.getValue() <= now);
    }
}