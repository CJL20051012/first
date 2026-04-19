package com.financial.assistant.config;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.financial.assistant.entity.User;
import com.financial.assistant.mapper.UserMapper;
import java.time.LocalDateTime;
import java.util.Locale;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class AdminAccountInitializer implements ApplicationRunner {

  private final AppAdminProperties properties;
  private final UserMapper userMapper;
  private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

  public AdminAccountInitializer(AppAdminProperties properties, UserMapper userMapper) {
    this.properties = properties;
    this.userMapper = userMapper;
  }

  @Override
  public void run(ApplicationArguments args) {
    if (!properties.isEnabled()) {
      return;
    }

    validateConfiguration();

    User existing =
        userMapper.selectOne(
            new LambdaQueryWrapper<User>()
                .eq(User::getUsername, properties.getUsername())
                .last("LIMIT 1"));

    LocalDateTime now = LocalDateTime.now();
    User admin = existing == null ? new User() : existing;
    if (admin.getId() == null) {
      admin.setUsername(properties.getUsername());
      admin.setCreateTime(now);
    }

    admin.setPassword(passwordEncoder.encode(properties.getPassword()));
    admin.setNickname(blankFallback(properties.getNickname(), "系统管理员"));
    admin.setRole("ADMIN");
    admin.setUpdateTime(now);

    if (existing == null) {
      userMapper.insert(admin);
      log.info("Seeded admin account. username={}", properties.getUsername());
      return;
    }

    userMapper.updateById(admin);
    log.info("Refreshed admin account. username={}", properties.getUsername());
  }

  private void validateConfiguration() {
    String username = blankFallback(properties.getUsername(), "").trim();
    String password = blankFallback(properties.getPassword(), "").trim();

    if (username.isEmpty()) {
      throw new IllegalStateException(
          "APP_ADMIN_USERNAME must be configured when admin seed is enabled");
    }
    if (password.isEmpty() || looksLikePlaceholder(password)) {
      throw new IllegalStateException(
          "APP_ADMIN_PASSWORD must be set to a non-placeholder value when admin seed is enabled");
    }
  }

  private boolean looksLikePlaceholder(String value) {
    String normalized = value.toLowerCase(Locale.ROOT);
    return normalized.contains("change-me")
        || normalized.contains("replace-me")
        || normalized.contains("example")
        || normalized.contains("password-here");
  }

  private String blankFallback(String value, String fallback) {
    return value == null || value.isBlank() ? fallback : value;
  }
}
