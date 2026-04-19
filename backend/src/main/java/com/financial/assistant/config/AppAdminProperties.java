package com.financial.assistant.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "app.admin")
public class AppAdminProperties {

  private boolean enabled = false;

  private String username = "admin";

  private String password = "";

  private String nickname = "系统管理员";
}
