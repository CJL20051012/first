package com.financial.assistant.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "app.ai")
public class AppAiProperties {

  private String provider = "template";

  private String endpoint = "";

  private String apiKey = "";

  private String model = "";

  private int timeoutMillis = 15000;

  public boolean isExternalEnabled() {
    return "external".equalsIgnoreCase(provider) && endpoint != null && !endpoint.isBlank();
  }
}
