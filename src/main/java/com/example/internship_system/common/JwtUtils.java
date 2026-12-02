package com.example.internship_system.common;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

/**
 * JWT 工具类：签发与解析 token
 */
@Component
public class JwtUtils {

    /** 密钥：生产环境请放到配置中心或环境变量 */
    @Value("${jwt.secret:internship-system-secret-key-2026-hkxy-please-change-in-production}")
    private String secret;

    /** 过期时间（毫秒），默认 12 小时 */
    @Value("${jwt.expire:43200000}")
    private long expire;

    private SecretKey key() {
        return Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * 生成 token
     *
     * @param role 角色：admin / teacher / student
     * @param no   账号（教师用户名或学生学号）
     * @param name 姓名
     */
    public String generate(String role, String no, String name) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("role", role);
        claims.put("no", no);
        claims.put("name", name);
        return Jwts.builder()
                .claims(claims)
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + expire))
                .signWith(key())
                .compact();
    }

    /**
     * 解析 token，返回 claims；无效或过期返回 null
     */
    public Claims parse(String token) {
        if (token == null || token.isBlank()) {
            return null;
        }
        // 兼容 “Bearer xxx” 形式
        String t = token.startsWith("Bearer ") ? token.substring(7) : token;
        try {
            return Jwts.parser().verifyWith(key()).build().parseSignedClaims(t).getPayload();
        } catch (Exception e) {
            return null;
        }
    }
}
