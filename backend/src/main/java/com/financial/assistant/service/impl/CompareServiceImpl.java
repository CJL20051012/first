package com.financial.assistant.service.impl;

import com.financial.assistant.dto.CompareDataVO;
import com.financial.assistant.dto.CompanyFinancialMetrics;
import com.financial.assistant.dto.ContentResponse;
import com.financial.assistant.dto.RadarDataVO;
import com.financial.assistant.entity.StockBasic;
import com.financial.assistant.provider.AIContentProvider;
import com.financial.assistant.provider.AIContentResult;
import com.financial.assistant.provider.CompareDataProvider;
import com.financial.assistant.provider.mock.MockAIContentProvider;
import com.financial.assistant.provider.real.DeepSeekAIContentProvider;
import com.financial.assistant.service.CompareService;
import com.financial.assistant.service.StockService;
import java.time.LocalDateTime;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class CompareServiceImpl implements CompareService {

  private final CompareDataProvider compareDataProvider;
  private final AIContentProvider aiContentProvider;
  private final StockService stockService;

  @Override
  public CompareDataVO getCompareData(String codeA, String codeB, Integer year) {
    CompanyFinancialMetrics companyAData = compareDataProvider.getMetrics(codeA, year);
    CompanyFinancialMetrics companyBData = compareDataProvider.getMetrics(codeB, year);
    StockBasic companyA = stockService.getStockDetail(codeA);
    StockBasic companyB = stockService.getStockDetail(codeB);
    String industryA = companyA.getIndustry();
    String industryB = companyB.getIndustry();
    String benchmarkName =
        industryA != null && industryA.equals(industryB) && !industryA.isBlank()
            ? industryA + " Benchmark"
            : "Industry Benchmark";

    return new CompareDataVO(
        companyAData,
        companyBData,
        benchmarkName,
        buildBenchmarkMetrics(companyAData, companyBData));
  }

  @Override
  public RadarDataVO getRadarData(String codeA, String codeB, Integer year) {
    return new RadarDataVO(
        compareDataProvider.getRadarDimensions(),
        compareDataProvider.getRadarScores(codeA, year),
        compareDataProvider.getRadarScores(codeB, year));
  }

  @Override
  public ContentResponse getAICompareAnalysis(String codeA, String codeB, Integer year) {
    if (aiContentProvider instanceof DeepSeekAIContentProvider deepSeekProvider) {
      AIContentResult result = deepSeekProvider.getCompareAnalysisResult(codeA, codeB, year);
      return toContentResponse(result);
    }

    String content = aiContentProvider.getCompareAnalysis(codeA, codeB, year);
    boolean mockSource = aiContentProvider instanceof MockAIContentProvider;
    return new ContentResponse(
        content,
        mockSource ? "mock" : "template",
        mockSource ? "mock" : "template",
        false,
        LocalDateTime.now());
  }

  @Override
  public ContentResponse getDetailedCompareReport(String codeA, String codeB, Integer year) {
    if (aiContentProvider instanceof DeepSeekAIContentProvider deepSeekProvider) {
      AIContentResult result = deepSeekProvider.getDetailedCompareReportResult(codeA, codeB, year);
      return toContentResponse(result);
    }

    StockBasic stockA = stockService.getStockDetail(codeA);
    StockBasic stockB = stockService.getStockDetail(codeB);
    CompareDataVO compareData = getCompareData(codeA, codeB, year);
    ContentResponse summaryResponse = getAICompareAnalysis(codeA, codeB, year);
    boolean mockSource = aiContentProvider instanceof MockAIContentProvider;

    return new ContentResponse(
        buildTemplateDetailedReport(stockA, stockB, compareData, year, summaryResponse.getContent()),
        mockSource ? "mock" : "template",
        mockSource ? "mock" : "template",
        false,
        LocalDateTime.now());
  }

  public CompareDataVO getCompareData(String codeA, String codeB) {
    return getCompareData(codeA, codeB, null);
  }

  public RadarDataVO getRadarData(String codeA, String codeB) {
    return getRadarData(codeA, codeB, null);
  }

  public ContentResponse getAICompareAnalysis(String codeA, String codeB) {
    return getAICompareAnalysis(codeA, codeB, null);
  }

  private ContentResponse toContentResponse(AIContentResult result) {
    return new ContentResponse(
        result.getContent(),
        result.getProvider(),
        result.getSource(),
        result.isFallback(),
        result.getGeneratedAt());
  }

  private String buildTemplateDetailedReport(
      StockBasic stockA,
      StockBasic stockB,
      CompareDataVO compareData,
      Integer year,
      String quickSummary) {
    String yearLabel = year == null ? "最新可用年度" : year + " 年";
    String nameA = blank(stockA.getName());
    String nameB = blank(stockB.getName());
    CompanyFinancialMetrics companyAData = compareData.getCompanyAData();
    CompanyFinancialMetrics companyBData = compareData.getCompanyBData();
    CompanyFinancialMetrics benchmarkData = compareData.getBenchmarkData();

    String revenueLeader =
        winnerName(
            companyAData.getRevenue(), companyBData.getRevenue(), false, nameA, nameB);
    String growthLeader =
        winnerName(
            companyAData.getYoyRevenue(), companyBData.getYoyRevenue(), false, nameA, nameB);
    String profitabilityLeader =
        winnerName(companyAData.getRoe(), companyBData.getRoe(), false, nameA, nameB);
    String leverageLeader =
        winnerName(
            companyAData.getDebtRatio(), companyBData.getDebtRatio(), true, nameA, nameB);

    return String.join(
        "\n",
        "## 一、执行摘要",
        blank(quickSummary),
        "",
        "## 二、对比范围与公司画像",
        String.format(
            Locale.ROOT,
            "- 公司 A：%s（%s），所属行业：%s",
            nameA,
            blank(stockA.getCode()),
            blank(stockA.getIndustry())),
        String.format(
            Locale.ROOT,
            "- 公司 B：%s（%s），所属行业：%s",
            nameB,
            blank(stockB.getCode()),
            blank(stockB.getIndustry())),
        String.format(Locale.ROOT, "- 对比年度：%s", yearLabel),
        String.format(Locale.ROOT, "- 行业基准：%s", blank(compareData.getBenchmarkName())),
        "",
        "## 三、核心财务指标逐项对照",
        metricComparisonLine(
            "营业收入",
            companyAData.getRevenue(),
            companyBData.getRevenue(),
            benchmarkData.getRevenue(),
            false,
            false,
            nameA,
            nameB),
        metricComparisonLine(
            "净利润",
            companyAData.getNetProfit(),
            companyBData.getNetProfit(),
            benchmarkData.getNetProfit(),
            false,
            false,
            nameA,
            nameB),
        metricComparisonLine(
            "ROE",
            companyAData.getRoe(),
            companyBData.getRoe(),
            benchmarkData.getRoe(),
            false,
            true,
            nameA,
            nameB),
        metricComparisonLine(
            "资产负债率",
            companyAData.getDebtRatio(),
            companyBData.getDebtRatio(),
            benchmarkData.getDebtRatio(),
            true,
            true,
            nameA,
            nameB),
        metricComparisonLine(
            "营收同比",
            companyAData.getYoyRevenue(),
            companyBData.getYoyRevenue(),
            benchmarkData.getYoyRevenue(),
            false,
            true,
            nameA,
            nameB),
        metricComparisonLine(
            "净利润同比",
            companyAData.getYoyNetProfit(),
            companyBData.getYoyNetProfit(),
            benchmarkData.getYoyNetProfit(),
            false,
            true,
            nameA,
            nameB),
        "",
        "## 四、增长、盈利与现金流拆解",
        String.format(
            Locale.ROOT,
            "从收入规模看，%s 当前更占优；从营收增速看，%s 的弹性更强；从 ROE 看，%s 的股东回报效率更高。",
            revenueLeader,
            growthLeader,
            profitabilityLeader),
        String.format(
            Locale.ROOT,
            "从杠杆结构看，资产负债率更低的一方是 %s。建议继续结合 %s 的相对位置，复核利润兑现质量、现金流覆盖情况与行业周期。",
            leverageLeader,
            blank(compareData.getBenchmarkName())),
        "",
        "## 五、风险与待验证问题",
        "- 当前模板版详细报告基于页面已有对比指标生成，仍建议复核最新年报、现金流质量和行业景气度变化。",
        "- 如果两家公司不处于同一业务链条或利润口径差异较大，横向比较时应补充主营结构说明。",
        "- 如果切换公司组合或年度，建议重新生成详细报告，避免直接沿用旧结论。",
        "",
        "## 六、适用场景与后续跟踪",
        "- 适合作为个人中心研究草稿的第一版框架，用于快速沉淀页面对比结论。",
        "- 建议继续跟踪：收入增速变化、净利润兑现质量、ROE 稳定性、资产负债率趋势。",
        "- 若已接入真实大模型，可切换到实时 AI 长文版本，进一步补充经营逻辑与行业位置解释。");
  }

  private String metricComparisonLine(
      String label,
      double valueA,
      double valueB,
      double benchmark,
      boolean lowerIsBetter,
      boolean percentMetric,
      String nameA,
      String nameB) {
    String leader = winnerName(valueA, valueB, lowerIsBetter, nameA, nameB);
    return String.format(
        Locale.ROOT,
        "- %s：%s 为 %s，%s 为 %s，行业基准约为 %s；当前更占优的是 %s。",
        label,
        nameA,
        percentMetric ? formatPercent(valueA) : formatMoney(valueA),
        nameB,
        percentMetric ? formatPercent(valueB) : formatMoney(valueB),
        percentMetric ? formatPercent(benchmark) : formatMoney(benchmark),
        leader);
  }

  private String winnerName(
      double leftValue,
      double rightValue,
      boolean lowerIsBetter,
      String leftName,
      String rightName) {
    if (Double.compare(leftValue, rightValue) == 0) {
      return leftName + " 与 " + rightName;
    }

    boolean leftWins = lowerIsBetter ? leftValue < rightValue : leftValue > rightValue;
    return leftWins ? leftName : rightName;
  }

  private String formatMoney(double value) {
    return String.format(Locale.ROOT, "%.2f 亿元", value);
  }

  private String formatPercent(double value) {
    double normalized = Math.abs(value) > 1D ? value : value * 100D;
    return String.format(Locale.ROOT, "%.2f%%", normalized);
  }

  private String blank(String value) {
    return value == null || value.isBlank() ? "暂无数据" : value;
  }

  private CompanyFinancialMetrics buildBenchmarkMetrics(
      CompanyFinancialMetrics companyAData, CompanyFinancialMetrics companyBData) {
    return new CompanyFinancialMetrics(
        average(companyAData.getRevenue(), companyBData.getRevenue()),
        average(companyAData.getNetProfit(), companyBData.getNetProfit()),
        average(companyAData.getRoe(), companyBData.getRoe()),
        average(companyAData.getDebtRatio(), companyBData.getDebtRatio()),
        average(companyAData.getYoyRevenue(), companyBData.getYoyRevenue()),
        average(companyAData.getYoyNetProfit(), companyBData.getYoyNetProfit()));
  }

  private double average(double first, double second) {
    return Math.round(((first + second) / 2D) * 100D) / 100D;
  }
}
