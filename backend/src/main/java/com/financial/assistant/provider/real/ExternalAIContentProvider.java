package com.financial.assistant.provider.real;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.financial.assistant.config.AppAiProperties;
import com.financial.assistant.provider.AIContentProvider;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

@Slf4j
@Primary
@Component
@ConditionalOnProperty(name = "app.ai.provider", havingValue = "external")
public class ExternalAIContentProvider implements AIContentProvider {

  private static final MediaType JSON = MediaType.get("application/json; charset=utf-8");

  private final AppAiProperties properties;
  private final TemplateAIContentProvider fallbackProvider;
  private final ObjectMapper objectMapper;
  private final OkHttpClient client;

  public ExternalAIContentProvider(
      AppAiProperties properties,
      TemplateAIContentProvider fallbackProvider,
      ObjectMapper objectMapper) {
    this.properties = properties;
    this.fallbackProvider = fallbackProvider;
    this.objectMapper = objectMapper;
    this.client =
        new OkHttpClient.Builder()
            .callTimeout(Duration.ofMillis(Math.max(properties.getTimeoutMillis(), 1000)))
            .build();
  }

  @Override
  public String getInterpretation(String stockCode, Integer year) {
    String fallback = fallbackProvider.getInterpretation(stockCode, year);
    return callExternal(
        "single-stock-interpretation",
        Map.of("stockCode", stockCode, "year", year == null ? "" : year),
        fallback);
  }

  @Override
  public String getCompareAnalysis(String codeA, String codeB, Integer year) {
    String fallback = fallbackProvider.getCompareAnalysis(codeA, codeB, year);
    Map<String, Object> input = new LinkedHashMap<>();
    input.put("codeA", codeA);
    input.put("codeB", codeB);
    input.put("year", year == null ? "" : year);
    return callExternal("stock-compare-analysis", input, fallback);
  }

  private String callExternal(String task, Map<String, Object> input, String fallback) {
    if (!properties.isDeepSeekEnabled()) {
      return fallback;
    }

    try {
      Map<String, Object> payload = new LinkedHashMap<>();
      payload.put("task", task);
      payload.put("model", properties.getModel());
      payload.put("input", input);
      payload.put("outputContract", "Return concise Chinese research text. Do not provide trading advice.");

      Request.Builder requestBuilder =
          new Request.Builder()
              .url(properties.resolveChatCompletionsUrl())
              .post(RequestBody.create(objectMapper.writeValueAsString(payload), JSON));
      if (properties.getApiKey() != null && !properties.getApiKey().isBlank()) {
        requestBuilder.header("Authorization", "Bearer " + properties.getApiKey());
      }

      try (Response response = client.newCall(requestBuilder.build()).execute()) {
        if (!response.isSuccessful() || response.body() == null) {
          log.warn("External AI provider returned status={}. Falling back to template.", response.code());
          return fallback;
        }
        String raw = response.body().string();
        String content = extractContent(raw);
        return content.isBlank() ? fallback : content;
      }
    } catch (Exception exception) {
      log.warn("External AI provider failed. Falling back to template.", exception);
      return fallback;
    }
  }

  private String extractContent(String raw) throws java.io.IOException {
    JsonNode root = objectMapper.readTree(raw);
    for (String field : new String[] {"content", "text", "message", "output"}) {
      JsonNode value = root.get(field);
      if (value != null && value.isTextual()) {
        return value.asText();
      }
    }
    JsonNode choices = root.get("choices");
    if (choices != null && choices.isArray() && !choices.isEmpty()) {
      JsonNode messageContent = choices.get(0).at("/message/content");
      if (messageContent.isTextual()) {
        return messageContent.asText();
      }
    }
    return "";
  }
}
