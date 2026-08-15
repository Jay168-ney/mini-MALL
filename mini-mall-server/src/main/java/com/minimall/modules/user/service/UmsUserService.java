package com.minimall.modules.user.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.minimall.common.ErrorCode;
import com.minimall.common.exception.BusinessException;
import com.minimall.modules.user.dto.LoginDTO;
import com.minimall.modules.user.dto.LoginVO;
import com.minimall.modules.user.dto.RegisterDTO;
import com.minimall.modules.user.entity.UmsUser;
import com.minimall.modules.user.mapper.UmsUserMapper;
import com.minimall.security.JwtTokenProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class UmsUserService extends ServiceImpl<UmsUserMapper, UmsUser> {

    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;

    /**
     * In-memory brute-force guard keyed by username: [failureCount, lockUntilEpochMs].
     * The dev captcha (8888) bypasses the real captcha check, so without this any
     * attacker could guess passwords indefinitely.
     */
    private final Map<String, long[]> loginAttempts = new ConcurrentHashMap<>();
    private static final int MAX_LOGIN_FAILURES = 5;
    private static final long LOCKOUT_MS = 15 * 60_000L;

    @Autowired(required = false)
    private RedisTemplate<String, Object> redisTemplate;

    @Value("${app.dev-captcha:}")
    private String devCaptcha;

    public UmsUserService(PasswordEncoder passwordEncoder, JwtTokenProvider jwtTokenProvider) {
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenProvider = jwtTokenProvider;
    }

    private void verifyCaptcha(String captchaKey, String userInput) {
        // Dev mode bypass
        if (devCaptcha != null && !devCaptcha.isEmpty() && devCaptcha.equals(userInput)) {
            return;
        }
        // Redis required for captcha in non-dev mode
        if (redisTemplate == null) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR);
        }
        String captcha = (String) redisTemplate.opsForValue().get(captchaKey);
        if (captcha == null || !captcha.equalsIgnoreCase(userInput)) {
            throw new BusinessException(ErrorCode.CAPTCHA_ERROR);
        }
        redisTemplate.delete(captchaKey);
    }

    public void register(RegisterDTO dto) {
        verifyCaptcha("captcha:" + dto.getCaptchaKey(), dto.getCaptcha());

        long count = count(new LambdaQueryWrapper<UmsUser>().eq(UmsUser::getUsername, dto.getUsername()));
        if (count > 0) {
            throw new BusinessException(ErrorCode.USERNAME_EXISTS);
        }

        UmsUser user = new UmsUser();
        user.setUsername(dto.getUsername());
        user.setPassword(passwordEncoder.encode(dto.getPassword()));
        user.setPhone(StringUtils.hasText(dto.getPhone()) ? dto.getPhone() : null);
        user.setNickname(dto.getNickname());
        user.setRole("USER");
        user.setStatus(1);
        save(user);
    }

    private void assertNotLocked(String username) {
        long[] state = loginAttempts.get(username);
        if (state != null && state[1] > System.currentTimeMillis()) {
            throw new BusinessException(ErrorCode.PASSWORD_ERROR.getCode(), "登录失败次数过多，请15分钟后再试");
        }
    }

    private void recordLoginFailure(String username) {
        long[] state = loginAttempts.computeIfAbsent(username, k -> new long[2]);
        long now = System.currentTimeMillis();
        if (state[1] != 0 && now > state[1]) {
            // Previous lock expired -> start a fresh failure window
            state[0] = 0;
            state[1] = 0;
        }
        state[0]++;
        if (state[0] >= MAX_LOGIN_FAILURES) {
            state[1] = now + LOCKOUT_MS;
            state[0] = 0;
        }
    }

    private void clearLoginFailures(String username) {
        loginAttempts.remove(username);
    }

    public LoginVO login(LoginDTO dto) {
        verifyCaptcha("captcha:" + dto.getCaptchaKey(), dto.getCaptcha());
        assertNotLocked(dto.getUsername());

        UmsUser user = getOne(new LambdaQueryWrapper<UmsUser>().eq(UmsUser::getUsername, dto.getUsername()));
        if (user == null) {
            recordLoginFailure(dto.getUsername());
            throw new BusinessException(ErrorCode.USER_NOT_FOUND);
        }
        if (user.getStatus() == 0) {
            throw new BusinessException(ErrorCode.ACCOUNT_DISABLED);
        }
        if (!passwordEncoder.matches(dto.getPassword(), user.getPassword())) {
            recordLoginFailure(dto.getUsername());
            throw new BusinessException(ErrorCode.PASSWORD_ERROR);
        }
        clearLoginFailures(dto.getUsername());

        user.setLastLoginTime(LocalDateTime.now());
        updateById(user);

        String accessToken = jwtTokenProvider.generateAccessToken(user.getId(), user.getUsername(), user.getRole());
        String refreshToken = jwtTokenProvider.generateRefreshToken(user.getId());

        LoginVO vo = new LoginVO();
        vo.setAccessToken(accessToken);
        vo.setRefreshToken(refreshToken);
        vo.setUserId(user.getId());
        vo.setUsername(user.getUsername());
        vo.setNickname(user.getNickname());
        vo.setPhone(user.getPhone());
        vo.setRole(user.getRole());
        return vo;
    }

    public LoginVO refreshToken(String refreshToken, Long userId) {
        if (!jwtTokenProvider.validateRefreshToken(userId, refreshToken)) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }
        UmsUser user = getById(userId);
        if (user == null || user.getStatus() == 0) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }

        String newAccessToken = jwtTokenProvider.generateAccessToken(user.getId(), user.getUsername(), user.getRole());
        String newRefreshToken = jwtTokenProvider.generateRefreshToken(user.getId());

        LoginVO vo = new LoginVO();
        vo.setAccessToken(newAccessToken);
        vo.setRefreshToken(newRefreshToken);
        vo.setUserId(user.getId());
        vo.setUsername(user.getUsername());
        vo.setNickname(user.getNickname());
        vo.setPhone(user.getPhone());
        vo.setRole(user.getRole());
        return vo;
    }
}
