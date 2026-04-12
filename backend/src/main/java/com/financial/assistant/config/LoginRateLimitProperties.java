package com.financial.assistant.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "security.login-rate-limit")
public class LoginRateLimitProperties {

  private int maxFailCount = 5;
  private long windowSeconds = 60L;
}
