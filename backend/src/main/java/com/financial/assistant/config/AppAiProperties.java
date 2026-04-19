package com.financial.assistant.config;

import java.util.Locale;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "app.ai")
public class AppAiProperties {

  private String provider = "template";

  private String baseUrl = "";

  private String apiKey = "";

  private String model = "deepseek-chat";

  private int timeoutMillis = 15000;

  private double temperature = 0.2D;

  public boolean isDeepSeekEnabled() {
    return "deepseek".equalsIgnoreCase(provider)
        && baseUrl != null
        && !baseUrl.isBlank()
        && apiKey != null
        && !apiKey.isBlank();
  }

  public String resolveChatCompletionsUrl() {
    String normalized = baseUrl == null ? "" : baseUrl.trim();
    if (normalized.endsWith("/")) {
      normalized = normalized.substring(0, normalized.length() - 1);
    }
    if (normalized.toLowerCase(Locale.ROOT).endsWith("/chat/completions")) {
      return normalized;
    }
    return normalized + "/chat/completions";
  }
}
