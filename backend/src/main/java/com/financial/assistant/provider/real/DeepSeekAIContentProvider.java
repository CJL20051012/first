package com.financial.assistant.provider.real;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.financial.assistant.config.AppAiProperties;
import com.financial.assistant.entity.FinancialReport;
import com.financial.assistant.entity.StockBasic;
import com.financial.assistant.provider.AIContentProvider;
import com.financial.assistant.provider.AIContentResult;
import java.io.IOException;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

@Slf4j
@Primary
@Component
@ConditionalOnProperty(name = "app.ai.provider", havingValue = "deepseek")
public class DeepSeekAIContentProvider implements AIContentProvider {

  private static final MediaType JSON = MediaType.get("application/json; charset=utf-8");

  private final AppAiProperties properties;
  private final TemplateAIContentProvider fallbackProvider;
  private final ObjectMapper objectMapper;
  private final com.financial.assistant.mapper.StockBasicMapper stockBasicMapper;
  private final com.financial.assistant.mapper.FinancialReportMapper financialReportMapper;
  private final OkHttpClient client;
  private final Clock clock;

  @Autowired
  public DeepSeekAIContentProvider(
      AppAiProperties properties,
      TemplateAIContentProvider fallbackProvider,
      ObjectMapper objectMapper,
      com.financial.assistant.mapper.StockBasicMapper stockBasicMapper,
      com.financial.assistant.mapper.FinancialReportMapper financialReportMapper) {
    this(
        properties,
        fallbackProvider,
        objectMapper,
        stockBasicMapper,
        financialReportMapper,
        buildHttpClient(properties),
        Clock.systemDefaultZone());
  }

  public DeepSeekAIContentProvider(
      AppAiProperties properties,
      TemplateAIContentProvider fallbackProvider,
      ObjectMapper objectMapper,
      com.financial.assistant.mapper.StockBasicMapper stockBasicMapper,
      com.financial.assistant.mapper.FinancialReportMapper financialReportMapper,
      OkHttpClient client,
      Clock clock) {
    this.properties = properties;
    this.fallbackProvider = fallbackProvider;
    this.objectMapper = objectMapper;
    this.stockBasicMapper = stockBasicMapper;
    this.financialReportMapper = financialReportMapper;
    this.client = client;
    this.clock = clock;
  }

  public static OkHttpClient buildHttpClient(AppAiProperties properties) {
    Duration timeout = Duration.ofMillis(Math.max(properties.getTimeoutMillis(), 1000));
    return new OkHttpClient.Builder()
        .connectTimeout(timeout)
        .writeTimeout(timeout)
        .readTimeout(timeout)
        .callTimeout(timeout)
        .build();
  }

  @Override
  public String getInterpretation(String stockCode, Integer year) {
    return getInterpretationResult(stockCode, year).getContent();
  }

  public AIContentResult getInterpretationResult(String stockCode, Integer year) {
    StockBasic stock = requireStock(stockCode);
    AIContentResult fallback = templateResult(fallbackProvider.getInterpretation(stockCode, year));
    if (stock == null) {
      return markAsFallback(fallback);
    }

    FinancialReport selectedReport = findPreferredReport(stockCode, year);
    List<FinancialReport> trend = findTrend(stockCode, 4);
    return callDeepSeek(
        buildSystemPrompt(),
        buildSinglePrompt(stock, selectedReport, trend, year),
        fallback);
  }

  @Override
  public String getCompareAnalysis(String codeA, String codeB, Integer year) {
    return getCompareAnalysisResult(codeA, codeB, year).getContent();
  }

  public AIContentResult getCompareAnalysisResult(String codeA, String codeB, Integer year) {
    StockBasic stockA = requireStock(codeA);
    StockBasic stockB = requireStock(codeB);
    AIContentResult fallback =
        templateResult(fallbackProvider.getCompareAnalysis(codeA, codeB, year));
    if (stockA == null || stockB == null) {
      return markAsFallback(fallback);
    }

    FinancialReport reportA = findPreferredReport(codeA, year);
    FinancialReport reportB = findPreferredReport(codeB, year);
    return callDeepSeek(
        buildSystemPrompt(),
        buildComparePrompt(stockA, stockB, reportA, reportB, year),
        fallback);
  }

  public AIContentResult getDetailedCompareReportResult(String codeA, String codeB, Integer year) {
    StockBasic stockA = requireStock(codeA);
    StockBasic stockB = requireStock(codeB);
    if (stockA == null || stockB == null) {
      return markAsFallback(
          templateResult("## 一、执行摘要\n暂无可用于生成详细对比报告的公司基础信息。"));
    }

    FinancialReport reportA = findPreferredReport(codeA, year);
    FinancialReport reportB = findPreferredReport(codeB, year);
    List<FinancialReport> trendA = findTrend(codeA, 3);
    List<FinancialReport> trendB = findTrend(codeB, 3);
    AIContentResult fallback =
        templateResult(
            buildDetailedCompareFallback(stockA, stockB, reportA, reportB, trendA, trendB, year));

    return callDeepSeek(
        buildDetailedCompareSystemPrompt(),
        buildDetailedComparePrompt(stockA, stockB, reportA, reportB, trendA, trendB, year),
        fallback);
  }

  private AIContentResult callDeepSeek(
      String systemPrompt, String userPrompt, AIContentResult fallback) {
    if (!properties.isDeepSeekEnabled()) {
      return markAsFallback(fallback);
    }

    try {
      Request request = buildRequest(systemPrompt, userPrompt);
      try (Response response = client.newCall(request).execute()) {
        if (!response.isSuccessful() || response.body() == null) {
          log.warn("DeepSeek returned status={}. Falling back to template.", response.code());
          return markAsFallback(fallback);
        }

        String raw = response.body().string();
        String content = extractContent(raw);
        if (content.isBlank()) {
          log.warn("DeepSeek returned empty content. Falling back to template.");
          return markAsFallback(fallback);
        }

        return new AIContentResult(
            content.trim(), "deepseek", "deepseek", false, LocalDateTime.now(clock));
      }
    } catch (Exception exception) {
      log.warn("DeepSeek provider failed. Falling back to template.", exception);
      return markAsFallback(fallback);
    }
  }

  private Request buildRequest(String systemPrompt, String userPrompt) throws IOException {
    Map<String, Object> payload = new LinkedHashMap<>();
    payload.put("model", properties.getModel());
    payload.put(
        "messages",
        List.of(
            Map.of("role", "system", "content", systemPrompt),
            Map.of("role", "user", "content", userPrompt)));
    payload.put("stream", false);
    payload.put("temperature", properties.getTemperature());

    return new Request.Builder()
        .url(properties.resolveChatCompletionsUrl())
        .header("Authorization", "Bearer " + properties.getApiKey())
        .header("Content-Type", "application/json")
        .post(RequestBody.create(objectMapper.writeValueAsString(payload), JSON))
        .build();
  }

  private String extractContent(String raw) throws IOException {
    JsonNode root = objectMapper.readTree(raw);
    JsonNode choices = root.get("choices");
    if (choices != null && choices.isArray() && !choices.isEmpty()) {
      JsonNode contentNode = choices.get(0).path("message").path("content");
      if (contentNode.isTextual()) {
        return contentNode.asText();
      }
    }
    return "";
  }

  private String buildSystemPrompt() {
    return """
        你是一名 A 股投研助手。
        只允许基于我提供的数据进行分析，不允许编造任何数字、事件、财务指标或结论。
        如果某项数据缺失，请直接写“暂无数据”或“待验证”，不要自行补全。
        不提供买卖建议，不给出目标价，不使用夸张措辞。
        输出必须使用以下五段标题：
        摘要：
        亮点：
        风险：
        待验证问题：
        关键指标解释：
        """;
  }

  private String buildSinglePrompt(
      StockBasic stock,
      FinancialReport selectedReport,
      List<FinancialReport> trend,
      Integer requestedYear) {
    String targetYear = requestedYear == null ? "最新可用年度" : requestedYear + " 年";
    return String.format(
        Locale.ROOT,
        """
        请基于以下真实数据，为单只 A 股生成中文研究辅助解读。

        股票基础信息：
        - 代码：%s
        - 名称：%s
        - 行业：%s
        - 上市日期：%s
        - 市场：%s

        本次解读目标年度：%s
        目标年度财报：
        %s

        最近财务趋势（最多 4 年）：
        %s

        要求：
        1. 明确指出数据缺口。
        2. 解释营收、净利润、ROE、毛利率、经营现金流等指标的含义。
        3. 结论保持克制，不要超出数据本身。
        """,
        stock.getCode(),
        blank(stock.getName()),
        blank(stock.getIndustry()),
        blank(stock.getListingDate()),
        blank(stock.getMarket()),
        targetYear,
        formatReport(selectedReport),
        formatTrend(trend));
  }

  private String buildComparePrompt(
      StockBasic stockA,
      StockBasic stockB,
      FinancialReport reportA,
      FinancialReport reportB,
      Integer year) {
    String yearLabel = year == null ? "最新可用年度" : year + " 年";
    return String.format(
        Locale.ROOT,
        """
        请基于以下真实数据，输出两只 A 股的中文对比解读。
        对比年度：%s

        公司 A：
        - 代码：%s
        - 名称：%s
        - 行业：%s
        - 财报：%s

        公司 B：
        - 代码：%s
        - 名称：%s
        - 行业：%s
        - 财报：%s

        要求：
        1. 只比较已给出的指标。
        2. 如果任一公司缺少数据，要明确说明。
        3. 继续使用固定五段标题输出。
        """,
        yearLabel,
        stockA.getCode(),
        blank(stockA.getName()),
        blank(stockA.getIndustry()),
        formatReport(reportA),
        stockB.getCode(),
        blank(stockB.getName()),
        blank(stockB.getIndustry()),
        formatReport(reportB));
  }

  private String buildDetailedCompareSystemPrompt() {
    return """
        你是一名 A 股投研分析师，负责撰写双股票的详细对比研究草稿。
        只能基于我提供的真实数据展开，不允许编造任何数字、事件、管理层言论或行业事实。
        如遇缺失数据，请直接写“暂无数据”或“待验证”，不要自行推断。
        不提供买卖建议，不提供目标价，不使用夸张或营销化表述。
        输出必须使用以下六个二级标题，且标题顺序不能改变：
        ## 一、执行摘要
        ## 二、对比范围与公司画像
        ## 三、核心财务指标逐项对照
        ## 四、增长、盈利与现金流拆解
        ## 五、风险与待验证问题
        ## 六、适用场景与后续跟踪
        每个结论尽量引用给出的具体指标或年份。
        """;
  }

  private String buildDetailedComparePrompt(
      StockBasic stockA,
      StockBasic stockB,
      FinancialReport reportA,
      FinancialReport reportB,
      List<FinancialReport> trendA,
      List<FinancialReport> trendB,
      Integer year) {
    String yearLabel = year == null ? "最新可用年度" : year + " 年";
    return String.format(
        Locale.ROOT,
        """
        请基于以下真实数据，输出一份中文 Markdown 详细对比报告。
        目标：在页面基础对比结果之上，对收入规模、利润质量、ROE、杠杆、增长、现金流做更细的阐述。
        对比年度：%s

        公司 A：
        - 代码：%s
        - 名称：%s
        - 行业：%s
        - 上市日期：%s
        - 目标年度财报：%s
        - 最近 3 年趋势：
        %s

        公司 B：
        - 代码：%s
        - 名称：%s
        - 行业：%s
        - 上市日期：%s
        - 目标年度财报：%s
        - 最近 3 年趋势：
        %s

        输出要求：
        1. 报告要比“短摘要”更详细，可直接保存到个人研究草稿中。
        2. 明确指出谁在收入规模、盈利质量、增长弹性、资产负债率、现金流覆盖上更占优。
        3. 如果两家公司行业相同，请补充说明同一行业横向比较的意义；如果行业不同，要提醒口径差异。
        4. 风险与待验证问题必须单独列出，不可省略。
        5. 不要输出 JSON，也不要省略固定标题。
        """,
        yearLabel,
        stockA.getCode(),
        blank(stockA.getName()),
        blank(stockA.getIndustry()),
        blank(stockA.getListingDate()),
        formatReport(reportA),
        formatTrend(trendA),
        stockB.getCode(),
        blank(stockB.getName()),
        blank(stockB.getIndustry()),
        blank(stockB.getListingDate()),
        formatReport(reportB),
        formatTrend(trendB));
  }

  private String buildDetailedCompareFallback(
      StockBasic stockA,
      StockBasic stockB,
      FinancialReport reportA,
      FinancialReport reportB,
      List<FinancialReport> trendA,
      List<FinancialReport> trendB,
      Integer year) {
    String yearLabel = year == null ? "最新可用年度" : year + " 年";
    boolean sameIndustry =
        blank(stockA.getIndustry()).equals(blank(stockB.getIndustry()))
            && !"暂无数据".equals(blank(stockA.getIndustry()));

    return String.join(
        "\n",
        "## 一、执行摘要",
        String.format(
            Locale.ROOT,
            "%s 对比 %s 的详细报告当前以模板方式生成。现阶段可先围绕收入规模、净利润、ROE、资产负债率和现金流质量建立第一版研究判断。",
            blank(stockA.getName()),
            blank(stockB.getName())),
        "",
        "## 二、对比范围与公司画像",
        String.format(Locale.ROOT, "- 对比年度：%s", yearLabel),
        String.format(
            Locale.ROOT,
            "- 公司 A：%s（%s），行业：%s，目标年度财报：%s",
            blank(stockA.getName()),
            blank(stockA.getCode()),
            blank(stockA.getIndustry()),
            formatReport(reportA)),
        String.format(
            Locale.ROOT,
            "- 公司 B：%s（%s），行业：%s，目标年度财报：%s",
            blank(stockB.getName()),
            blank(stockB.getCode()),
            blank(stockB.getIndustry()),
            formatReport(reportB)),
        sameIndustry
            ? "- 两家公司处于同一行业，适合做经营质量与盈利效率的横向对照。"
            : "- 两家公司所属行业不同，比较时需要额外注意业务结构和口径差异。",
        "",
        "## 三、核心财务指标逐项对照",
        String.format(Locale.ROOT, "- 公司 A 财报摘要：%s", formatReport(reportA)),
        String.format(Locale.ROOT, "- 公司 B 财报摘要：%s", formatReport(reportB)),
        "",
        "## 四、增长、盈利与现金流拆解",
        String.format(Locale.ROOT, "- 公司 A 最近趋势：%s", formatTrend(trendA)),
        String.format(Locale.ROOT, "- 公司 B 最近趋势：%s", formatTrend(trendB)),
        "- 建议优先比较营收同比与净利润同比，确认增长是否同步兑现到利润端。",
        "- 建议进一步比较 ROE、毛利率和经营现金流，判断盈利质量与利润含金量。",
        "",
        "## 五、风险与待验证问题",
        "- 如果任一公司缺少最新财报或趋势数据，当前结论需要在数据补齐后重新验证。",
        "- 如果行业景气度或商业模式差异较大，横向对比时应补充细分业务结构说明。",
        "",
        "## 六、适用场景与后续跟踪",
        "- 可作为个人中心详细对比草稿的首版，用于沉淀当前页对比结果。",
        "- 建议后续继续跟踪最新年报、经营现金流、ROE 稳定性与资产负债率变化。");
  }

  private StockBasic requireStock(String code) {
    return stockBasicMapper.selectOne(
        new LambdaQueryWrapper<StockBasic>().eq(StockBasic::getCode, code).last("LIMIT 1"));
  }

  private FinancialReport findPreferredReport(String code, Integer year) {
    if (year != null) {
      FinancialReport byYear =
          financialReportMapper.selectOne(
              new LambdaQueryWrapper<FinancialReport>()
                  .eq(FinancialReport::getCode, code)
                  .eq(FinancialReport::getYear, year)
                  .last("LIMIT 1"));
      if (byYear != null) {
        return byYear;
      }
    }

    return financialReportMapper.selectOne(
        new LambdaQueryWrapper<FinancialReport>()
            .eq(FinancialReport::getCode, code)
            .orderByDesc(FinancialReport::getYear)
            .last("LIMIT 1"));
  }

  private List<FinancialReport> findTrend(String code, int limit) {
    return financialReportMapper.selectList(
        new LambdaQueryWrapper<FinancialReport>()
            .eq(FinancialReport::getCode, code)
            .orderByDesc(FinancialReport::getYear)
            .last("LIMIT " + Math.max(limit, 1)));
  }

  private String formatReport(FinancialReport report) {
    if (report == null) {
      return "暂无可用财报数据";
    }

    return String.format(
        Locale.ROOT,
        "年份=%s，营收=%s，净利润=%s，毛利率=%s，ROE=%s，资产负债率=%s，经营现金流=%s，营收同比=%s，净利润同比=%s",
        blank(report.getYear()),
        formatMoneyMetric(report.getRevenue()),
        formatMoneyMetric(report.getNetProfit()),
        formatPercentMetric(report.getGrossMargin()),
        formatPercentMetric(report.getRoe()),
        formatPercentMetric(report.getDebtRatio()),
        formatMoneyMetric(report.getOperatingCashFlow()),
        formatPercentMetric(report.getYoyRevenue()),
        formatPercentMetric(report.getYoyNetProfit()));
  }

  private String formatTrend(List<FinancialReport> trend) {
    if (trend == null || trend.isEmpty()) {
      return "暂无可用趋势数据";
    }

    return trend.stream()
        .map(
            report ->
                String.format(
                    Locale.ROOT,
                    "- %s：营收=%s，净利润=%s，ROE=%s，经营现金流=%s",
                    blank(report.getYear()),
                    formatMoneyMetric(report.getRevenue()),
                    formatMoneyMetric(report.getNetProfit()),
                    formatPercentMetric(report.getRoe()),
                    formatMoneyMetric(report.getOperatingCashFlow())))
        .reduce((left, right) -> left + "\n" + right)
        .orElse("暂无可用趋势数据");
  }

  private String formatMoneyMetric(Double value) {
    if (value == null) {
      return "暂无数据";
    }
    return String.format(Locale.ROOT, "%.2f 亿元", value);
  }

  private String formatPercentMetric(Double value) {
    if (value == null) {
      return "暂无数据";
    }
    double normalized = Math.abs(value) > 1D ? value : value * 100D;
    return String.format(Locale.ROOT, "%.2f%%", normalized);
  }

  private AIContentResult markAsFallback(AIContentResult fallback) {
    return new AIContentResult(
        fallback.getContent(),
        fallback.getProvider(),
        "template-fallback",
        true,
        LocalDateTime.now(clock));
  }

  private AIContentResult templateResult(String content) {
    return new AIContentResult(content, "template", "template", false, LocalDateTime.now(clock));
  }

  private String blank(Object value) {
    if (value == null) {
      return "暂无数据";
    }
    String text = String.valueOf(value).trim();
    return text.isEmpty() ? "暂无数据" : text;
  }
}
