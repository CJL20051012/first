package com.financial.assistant.provider;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.financial.assistant.config.AppAiProperties;
import com.financial.assistant.entity.FinancialReport;
import com.financial.assistant.entity.StockBasic;
import com.financial.assistant.mapper.FinancialReportMapper;
import com.financial.assistant.mapper.StockBasicMapper;
import com.financial.assistant.provider.real.DeepSeekAIContentProvider;
import com.financial.assistant.provider.real.TemplateAIContentProvider;
import java.io.IOException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import okhttp3.Interceptor;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Protocol;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

class DeepSeekAIContentProviderTest {

  @Mock private TemplateAIContentProvider fallbackProvider;
  @Mock private StockBasicMapper stockBasicMapper;
  @Mock private FinancialReportMapper financialReportMapper;

  private AppAiProperties properties;
  private ObjectMapper objectMapper;
  private Clock fixedClock;

  @BeforeEach
  void setUp() {
    MockitoAnnotations.openMocks(this);
    properties = new AppAiProperties();
    properties.setProvider("deepseek");
    properties.setBaseUrl("https://api.deepseek.com");
    properties.setApiKey("test-api-key");
    properties.setModel("deepseek-chat");
    properties.setTemperature(0.2D);
    objectMapper = new ObjectMapper();
    fixedClock = Clock.fixed(Instant.parse("2026-04-13T13:30:00Z"), ZoneId.of("Asia/Shanghai"));

    StockBasic stock = new StockBasic();
    stock.setCode("600519");
    stock.setName("贵州茅台");
    stock.setIndustry("白酒");
    stock.setListingDate("2001-08-27");
    stock.setMarket("主板");
    when(stockBasicMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(stock);

    FinancialReport report = new FinancialReport();
    report.setCode("600519");
    report.setYear(2024);
    report.setRevenue(1200D);
    report.setNetProfit(600D);
    report.setRoe(0.3D);
    report.setGrossMargin(0.88D);
    report.setOperatingCashFlow(700D);
    report.setYoyRevenue(0.15D);
    report.setYoyNetProfit(0.12D);
    when(financialReportMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(report);
    when(financialReportMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(report));
  }

  @Test
  void returnsDeepSeekContentAndBuildsChatCompletionRequest() {
    AtomicReference<Request> capturedRequest = new AtomicReference<>();
    DeepSeekAIContentProvider provider =
        new DeepSeekAIContentProvider(
            properties,
            fallbackProvider,
            objectMapper,
            stockBasicMapper,
            financialReportMapper,
            clientWithResponse(
                chain -> {
                  capturedRequest.set(chain.request());
                  return jsonResponse(
                      chain.request(),
                      200,
                      "{\"choices\":[{\"message\":{\"content\":\"摘要：真实解读\"}}]}");
                }),
            fixedClock);

    AIContentResult result = provider.getInterpretationResult("600519", 2024);

    assertThat(result.getContent()).contains("真实解读");
    assertThat(result.getProvider()).isEqualTo("deepseek");
    assertThat(result.isFallback()).isFalse();
    assertThat(capturedRequest.get().url().toString())
        .isEqualTo("https://api.deepseek.com/chat/completions");
    assertThat(capturedRequest.get().header("Authorization")).isEqualTo("Bearer test-api-key");
  }

  @Test
  void fallsBackToTemplateWhenDeepSeekFails() {
    when(fallbackProvider.getInterpretation("600519", 2024)).thenReturn("模板分析");
    DeepSeekAIContentProvider provider =
        new DeepSeekAIContentProvider(
            properties,
            fallbackProvider,
            objectMapper,
            stockBasicMapper,
            financialReportMapper,
            clientWithResponse(chain -> jsonResponse(chain.request(), 401, "{\"error\":\"unauthorized\"}")),
            fixedClock);

    AIContentResult result = provider.getInterpretationResult("600519", 2024);

    assertThat(result.getContent()).isEqualTo("模板分析");
    assertThat(result.getProvider()).isEqualTo("template");
    assertThat(result.getSource()).isEqualTo("template-fallback");
    assertThat(result.isFallback()).isTrue();
  }

  @Test
  void buildsHttpClientUsingConfiguredTimeoutForReadAndCall() {
    properties.setTimeoutMillis(60000);

    OkHttpClient client = DeepSeekAIContentProvider.buildHttpClient(properties);

    assertThat(client.connectTimeoutMillis()).isEqualTo((int) Duration.ofSeconds(60).toMillis());
    assertThat(client.writeTimeoutMillis()).isEqualTo((int) Duration.ofSeconds(60).toMillis());
    assertThat(client.readTimeoutMillis()).isEqualTo((int) Duration.ofSeconds(60).toMillis());
    assertThat(client.callTimeoutMillis()).isEqualTo((int) Duration.ofSeconds(60).toMillis());
  }

  private OkHttpClient clientWithResponse(Interceptor interceptor) {
    return new OkHttpClient.Builder().addInterceptor(interceptor).build();
  }

  private Response jsonResponse(Request request, int code, String body) throws IOException {
    return new Response.Builder()
        .request(request)
        .protocol(Protocol.HTTP_1_1)
        .code(code)
        .message(code == 200 ? "OK" : "ERR")
        .body(ResponseBody.create(body, MediaType.get("application/json; charset=utf-8")))
        .build();
  }
}
