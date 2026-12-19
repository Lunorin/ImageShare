package com.lunorin.utils;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;

import java.util.Date;
import java.util.Map;
import java.util.UUID;

//JWT 令牌生成与校验
public class JwtUtil {
    private static final String KEY = "image-share-annotate";
    //Token 有效期 2 小时
    public static final long TOKEN_TTL_MS = 2 * 60 * 60 * 1000L;

    //接收业务数据,生成token并返回，jti 保证每次签发的令牌唯一
    public static String genToken(Map<String, Object> claims) {
        return JWT.create()
                .withJWTId(UUID.randomUUID().toString())
                .withClaim("claims", claims)
                .withExpiresAt(new Date(System.currentTimeMillis() + TOKEN_TTL_MS))
                .sign(Algorithm.HMAC256(KEY));
    }

    //接收token,验证token,并返回业务数据
    public static Map<String, Object> parseToken(String token) {
        return JWT.require(Algorithm.HMAC256(KEY))
                .build()
                .verify(token)
                .getClaim("claims")
                .asMap();
    }

    //取出请求头中的 token，兼容 "Bearer xxx" 和直接传 token 两种写法
    public static String extractToken(String authorization) {
        if (authorization == null || authorization.trim().isEmpty()) {
            return null;
        }
        String token = authorization.trim();
        if (token.regionMatches(true, 0, "Bearer ", 0, 7)) {
            token = token.substring(7).trim();
        }
        return token.isEmpty() ? null : token;
    }
}