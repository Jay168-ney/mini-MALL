package com.minimall.modules.user.controller;

import cn.hutool.captcha.CaptchaUtil;
import cn.hutool.captcha.LineCaptcha;
import com.minimall.common.Result;
import com.minimall.modules.user.dto.LoginDTO;
import com.minimall.modules.user.dto.LoginVO;
import com.minimall.modules.user.dto.RegisterDTO;
import com.minimall.modules.user.service.UmsUserService;
import com.minimall.security.JwtTokenProvider;
import com.minimall.security.UserPrincipal;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final UmsUserService userService;
    private final JwtTokenProvider jwtTokenProvider;

    @Autowired(required = false)
    private RedisTemplate<String, Object> redisTemplate;

    @Value("${app.dev-captcha:}")
    private String devCaptcha;

    @GetMapping("/captcha")
    public Result<Map<String, String>> captcha() {
        String key = UUID.randomUUID().toString().replace("-", "");
        String code;
        String image;

        LineCaptcha captcha = CaptchaUtil.createLineCaptcha(120, 40, 4, 20);
        code = captcha.getCode();
        image = captcha.getImageBase64Data();

        // Store in Redis if available
        try {
            if (redisTemplate != null) {
                redisTemplate.opsForValue().set("captcha:" + key, code, 5, TimeUnit.MINUTES);
            }
        } catch (Exception ignored) {}

        return Result.ok(Map.of("key", key, "image", image));
    }

    @PostMapping("/register")
    public Result<?> register(@Valid @RequestBody RegisterDTO dto) {
        userService.register(dto);
        return Result.ok();
    }

    @PostMapping("/login")
    public Result<LoginVO> login(@Valid @RequestBody LoginDTO dto) {
        return Result.ok(userService.login(dto));
    }

    @PostMapping("/refresh")
    public Result<LoginVO> refresh(@RequestParam String refreshToken,
                                   @RequestParam Long userId) {
        return Result.ok(userService.refreshToken(refreshToken, userId));
    }

    @PostMapping("/logout")
    public Result<?> logout(@RequestHeader("Authorization") String authHeader) {
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            String token = authHeader.substring(7);
            try {
                Long userId = Long.parseLong(jwtTokenProvider.parseToken(token).getSubject());
                jwtTokenProvider.removeRefreshToken(userId);
            } catch (Exception ignored) {}
            jwtTokenProvider.addToBlacklist(token);
        }
        return Result.ok();
    }
}
