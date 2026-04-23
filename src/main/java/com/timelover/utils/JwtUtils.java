package com.timelover.utils;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import javax.crypto.SecretKey;
import javax.servlet.http.HttpServletRequest;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@Component
public class JwtUtils {

    @Value("${jwt.secret:time_lover_secret_key_2024_default}")
    private String secret;

    @Value("${jwt.expiration:604800000}")
    private Long expiration;

    /**
     * 获取签名密钥（兼容0.11.5版本）
     */
    private SecretKey getSigningKey() {
        return Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * 生成JWT Token - 0.11.5版本方式
     */
    public String generateToken(String openid) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("openid", openid);
        claims.put("type", "access");
        claims.put("created", new Date());

        SecretKey key = getSigningKey();

        return Jwts.builder()
                .setClaims(claims)
                .setSubject(openid)
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + expiration))
                .signWith(key, SignatureAlgorithm.HS256)  // 修改这里
                .compact();
    }

    /**
     * 从Token中获取Claims - 0.11.5版本方式
     */
    public Claims getClaimsFromToken(String token) {
        try {
            SecretKey key = getSigningKey();
            return Jwts.parserBuilder()  // 修改这里：parser() 改为 parserBuilder()
                    .setSigningKey(key)   // 修改这里：setSigningKey 参数改为 SecretKey
                    .build()
                    .parseClaimsJws(token)
                    .getBody();
        } catch (ExpiredJwtException e) {
            log.warn("Token已过期: {}", e.getMessage());
            return e.getClaims();
        } catch (Exception e) {
            log.error("解析Token失败: {}", e.getMessage());
            return null;
        }
    }

    /**
     * 从Token中获取openid
     */
    public String getOpenidFromToken(String token) {
        Claims claims = getClaimsFromToken(token);
        if (claims != null) {
            return claims.get("openid", String.class);
        }
        return null;
    }

    /**
     * 验证Token是否有效
     */
    public boolean validateToken(String token) {
        try {
            Claims claims = getClaimsFromToken(token);
            if (claims == null) {
                return false;
            }

            Date expiration = claims.getExpiration();
            if (expiration != null && expiration.before(new Date())) {
                log.warn("Token已过期");
                return false;
            }

            String openid = claims.get("openid", String.class);
            return StringUtils.hasText(openid);

        } catch (Exception e) {
            log.error("验证Token失败: {}", e.getMessage());
            return false;
        }
    }

    /**
     * 从请求中获取Token
     */
    public String getTokenFromRequest(HttpServletRequest request) {
        String bearerToken = request.getHeader("Authorization");
        if (StringUtils.hasText(bearerToken) && bearerToken.startsWith("Bearer ")) {
            return bearerToken.substring(7);
        }

        String token = request.getParameter("token");
        if (StringUtils.hasText(token)) {
            return token;
        }

        return null;
    }

    /**
     * 从请求中获取openid
     */
    public String getOpenidFromRequest(HttpServletRequest request) {
        String token = getTokenFromRequest(request);
        if (StringUtils.hasText(token) && validateToken(token)) {
            return getOpenidFromToken(token);
        }
        return null;
    }
    public String refreshToken(String openid) {
        if (StringUtils.hasText(openid)) {
            return generateToken(openid);
        }
        return null;
    }
    /**
     * 刷新Token
     */
    public String refreshToken1(String token) {
        String openid = getOpenidFromToken(token);
        if (StringUtils.hasText(openid)) {
            return generateToken(openid);
        }
        return null;
    }

    /**
     * 检查是否需要刷新Token
     */
    public boolean needRefresh(String token) {
        try {
            Claims claims = getClaimsFromToken(token);
            if (claims == null) {
                return true;
            }

            Date expiration = claims.getExpiration();
            if (expiration == null) {
                return true;
            }

            long remainTime = expiration.getTime() - System.currentTimeMillis();
            return remainTime < 86400000;  // 少于1天

        } catch (Exception e) {
            return true;
        }
    }

    /**
     * 验证并返回openid
     */
    public String validateAndGetOpenid(String token) {
        if (validateToken(token)) {
            return getOpenidFromToken(token);
        }
        return null;
    }
}