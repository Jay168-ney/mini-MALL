package com.minimall.config;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.minimall.modules.user.entity.UmsUser;
import com.minimall.modules.user.service.UmsUserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final UmsUserService userService;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        // Create admin if not exists (never overwrite existing passwords)
        UmsUser admin = userService.getOne(new LambdaQueryWrapper<UmsUser>().eq(UmsUser::getUsername, "admin"));
        if (admin == null) {
            admin = new UmsUser();
            admin.setUsername("admin");
            admin.setPassword(passwordEncoder.encode("admin123"));
            admin.setRole("ADMIN");
            admin.setStatus(1);
            admin.setPhone("13800000000");
            admin.setEmail("admin@minimall.com");
            admin.setNickname("Admin");
            userService.save(admin);
            log.info("Admin user created: admin / admin123");
        } else {
            log.debug("Admin user already exists, skipping");
        }

        // Create test user if not exists
        UmsUser user = userService.getOne(new LambdaQueryWrapper<UmsUser>().eq(UmsUser::getUsername, "testuser"));
        if (user == null) {
            user = new UmsUser();
            user.setUsername("testuser");
            user.setPassword(passwordEncoder.encode("user123"));
            user.setRole("USER");
            user.setStatus(1);
            user.setPhone("13900000001");
            user.setEmail("test@minimall.com");
            user.setNickname("TestUser");
            userService.save(user);
            log.info("Test user created: testuser / user123");
        } else {
            log.debug("Test user already exists, skipping");
        }
    }
}
