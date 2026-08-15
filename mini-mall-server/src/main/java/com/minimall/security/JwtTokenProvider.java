package com.minimall.security;

import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.concurrent.TimeUnit;

@Slf4j
@Component
public class JwtTokenProvider {

    private final SecretKey key;
    private final long accessExpiration;
    private final long refreshExpiration;

    @Autowired(required = false)
    private RedisTemplate<String, Object> redisTemplate;

    public JwtTokenProvider(
            @Value("${jwt.secret}") String secret,
            @Value("${jwt.access-token-expiration}") long accessExpiration,
            @Value("${jwt.refresh-token-expiration}") long refreshExpiration) {
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.accessExpiration = accessExpiration;
        this.refreshExpiration = refreshExpiration;
    }

    public String generateAccessToken(Long userId, String username, String role) {
        return Jwts.builder()
                .subject(String.valueOf(userId))
                .claim("username", username)
                .claim("role", role)
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + accessExpiration))
                .signWith(key)
                .compact();
    }

    public String generateRefreshToken(Long userId) {
        String token = Jwts.builder()
                .subject(String.valueOf(userId))
                .claim("type", "refresh")
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + refreshExpiration))
                .signWith(key)
                .compact();
        // Store in Redis (skip if unavailable)
        try {
            if (redisTemplate != null) {
                redisTemplate.opsForValue().set("refresh:" + userId, token, refreshExpiration, TimeUnit.MILLISECONDS);
            }
        } catch (Exception e) {
            log.debug("Redis unavailable, skipping refresh token storage");
        }
        return token;
    }

    public Claims parseToken(String token) {
        return Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public boolean validateToken(String token) {
        try {
            parseToken(token);
            // Check blacklist (skip if Redis unavailable)
            try {
                if (redisTemplate != null) {
                    Boolean isBlacklisted = redisTemplate.hasKey("blacklist:" + token);
                    return !Boolean.TRUE.equals(isBlacklisted);
                }
            } catch (Exception ignored) {}
            return true;
        } catch (JwtException | IllegalArgumentException e) {
            log.warn("Invalid JWT token: {}", e.getMessage());
            return false;
        }
    }

    public void addToBlacklist(String token) {
        try {
            if (redisTemplate == null) return;
            Claims claims = parseToken(token);
            long remaining = claims.getExpiration().getTime() - System.currentTimeMillis();
            if (remaining > 0) {
                redisTemplate.opsForValue().set("blacklist:" + token, "1", remaining, TimeUnit.MILLISECONDS);
            }
        } catch (Exception e) {
            log.debug("Redis unavailable, skipping token blacklist");
        }
    }

    public void removeRefreshToken(Long userId) {
        try {
            if (redisTemplate != null) {
                redisTemplate.delete("refresh:" + userId);
            }
        } catch (Exception ignored) {}
    }

    public boolean validateRefreshToken(Long userId, String refreshToken) {
        // Redis path: strongest validation — token must match the stored one (supports revocation).
        try {
            if (redisTemplate != null) {
                String stored = (String) redisTemplate.opsForValue().get("refresh:" + userId);
                return stored != null && stored.equals(refreshToken);
            }
        } catch (Exception e) {
            log.error("Refresh token validation error", e);
            return false;
        }
        // No Redis (dev fallback): validate by signature + expiry + token type.
        try {
            Claims claims = parseToken(refreshToken);
            return "refresh".equals(claims.get("type", String.class))
                    && String.valueOf(userId).equals(claims.getSubject())
                    && claims.getExpiration().after(new Date());
        } catch (JwtException | IllegalArgumentException e) {
            log.warn("Invalid refresh token: {}", e.getMessage());
            return false;
        }
    }
}
