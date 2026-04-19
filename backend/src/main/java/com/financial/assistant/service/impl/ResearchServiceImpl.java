package com.financial.assistant.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.financial.assistant.common.BusinessException;
import com.financial.assistant.common.ErrorKeys;
import com.financial.assistant.dto.PageResult;
import com.financial.assistant.dto.ReportSnapshotDetailView;
import com.financial.assistant.dto.ReportSnapshotView;
import com.financial.assistant.dto.ResearchDraftRequest;
import com.financial.assistant.dto.ResearchDraftView;
import com.financial.assistant.dto.ResearchReport;
import com.financial.assistant.dto.StockFinancialDataResponse;
import com.financial.assistant.entity.ReportSnapshot;
import com.financial.assistant.entity.ResearchDraft;
import com.financial.assistant.entity.StockBasic;
import com.financial.assistant.mapper.ResearchDraftMapper;
import com.financial.assistant.mapper.ReportSnapshotMapper;
import com.financial.assistant.service.NotificationService;
import com.financial.assistant.service.ResearchService;
import com.financial.assistant.service.StockService;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ResearchServiceImpl implements ResearchService {

  private static final String DEFAULT_SORT = "created_desc";
  private static final String DEFAULT_DRAFT_SOURCE = "manual";
  private static final String DEFAULT_DRAFT_STATUS = "draft";

  private final StockService stockService;
  private final ReportSnapshotMapper reportSnapshotMapper;
  private final ResearchDraftMapper researchDraftMapper;
  private final NotificationService notificationService;

  @Override
  public ResearchReport getResearchReport(String stockCode, Integer year) {
    StockBasic stock = stockService.getStockDetail(stockCode);
    StockFinancialDataResponse financial = stockService.getFinancialData(stockCode, year);

    String summary =
        String.format(
            "%s %d 年报显示营收 %.2f 亿元、净利润 %.2f 亿元，ROE %.1f%%，资产负债率 %.1f%%。",
            stock.getName(),
            financial.getYear(),
            valueOrDefault(financial.getRevenue()),
            valueOrDefault(financial.getNetProfit()),
            safePercent(financial.getRoe()),
            safePercent(financial.getDebtRatio()));
    String companyProfile =
        String.format(
            "%s（%s）属于 %s 行业，上市日期为 %s，当前总市值展示为 %s。",
            stock.getName(),
            stock.getCode(),
            blankFallback(stock.getIndustry(), "A 股上市公司"),
            blankFallback(stock.getListingDate(), "--"),
            blankFallback(stock.getMarketCap(), "--"));
    String financialHighlights =
        String.format(
            "盈利能力方面，毛利率 %.1f%%、ROE %.1f%%；成长性方面，营收同比 %.1f%%、净利润同比 %.1f%%。",
            safePercent(financial.getGrossMargin()),
            safePercent(financial.getRoe()),
            safePercent(financial.getYoyRevenue()),
            safePercent(financial.getYoyNetProfit()));
    String growthAnalysis =
        buildGrowthAnalysis(financial.getYoyRevenue(), financial.getYoyNetProfit());
    String cashflowAnalysis =
        buildCashflowAnalysis(financial.getOperatingCashFlow(), financial.getNetProfit());
    String riskSignals = buildRiskSignals(financial.getDebtRatio());
    String aiConclusion =
        String.format(
            "%s 更适合作为中长期研究标的持续跟踪，建议结合估值、行业周期和观察池备注形成后续判断。",
            stock.getName());

    Map<String, Object> factorScorecard = buildFactorScorecard(financial);
    List<String> dataQualityWarnings = buildDataQualityWarnings(financial);

    return new ResearchReport(
        summary,
        companyProfile,
        financialHighlights,
        growthAnalysis,
        cashflowAnalysis,
        riskSignals,
        aiConclusion,
        buildAnalysisBlocks(
            summary,
            financialHighlights,
            growthAnalysis,
            cashflowAnalysis,
            riskSignals,
            aiConclusion),
        factorScorecard,
        dataQualityWarnings);
  }

  @Override
  @Transactional
  public void saveReport(Long userId, String stockCode, Integer year, ResearchReport report) {
    if (userId == null) {
      throw new BusinessException(401, ErrorKeys.UNAUTHORIZED, "请先登录后再保存报告");
    }

    StockBasic stock = stockService.getStockDetail(stockCode);
    ReportSnapshot existing =
        reportSnapshotMapper.selectOne(
            new LambdaQueryWrapper<ReportSnapshot>()
                .eq(ReportSnapshot::getUserId, userId)
                .eq(ReportSnapshot::getStockCode, stockCode)
                .eq(ReportSnapshot::getYear, year)
                .orderByDesc(ReportSnapshot::getUpdateTime)
                .orderByDesc(ReportSnapshot::getId)
                .last("LIMIT 1"));
    ReportSnapshot snapshot = existing == null ? new ReportSnapshot() : existing;
    if (snapshot.getId() == null) {
      snapshot.setUserId(userId);
      snapshot.setStockCode(stockCode);
      snapshot.setYear(year);
      snapshot.setCreateTime(LocalDateTime.now());
    }

    snapshot.setStockName(stock.getName());
    snapshot.setSummary(report.getSummary());
    snapshot.setCompanyProfile(report.getCompanyProfile());
    snapshot.setFinancialHighlights(report.getFinancialHighlights());
    snapshot.setGrowthAnalysis(report.getGrowthAnalysis());
    snapshot.setCashflowAnalysis(report.getCashflowAnalysis());
    snapshot.setRiskSignals(report.getRiskSignals());
    snapshot.setAiConclusion(report.getAiConclusion());
    snapshot.setReportMarkdown(toMarkdown(stock.getName(), stockCode, year, report));
    snapshot.setUpdateTime(LocalDateTime.now());

    if (existing == null) {
      reportSnapshotMapper.insert(snapshot);
    } else {
      reportSnapshotMapper.updateById(snapshot);
    }

    notificationService.createNotification(
        userId, "report_ready", stock.getName() + " 研报已保存", "您的研报快照已成功保存");
  }

  @Override
  public PageResult<ReportSnapshotView> getSavedReports(Long userId, int page, int size) {
    return getSavedReports(userId, page, size, null, null, DEFAULT_SORT);
  }

  @Override
  public PageResult<ReportSnapshotView> getSavedReports(
      Long userId, int page, int size, String keyword) {
    return getSavedReports(userId, page, size, keyword, null, DEFAULT_SORT);
  }

  @Override
  public PageResult<ReportSnapshotView> getSavedReports(
      Long userId, int page, int size, String keyword, Integer year) {
    return getSavedReports(userId, page, size, keyword, year, DEFAULT_SORT);
  }

  @Override
  public PageResult<ReportSnapshotView> getSavedReports(
      Long userId, int page, int size, String keyword, Integer year, String sort) {
    return getSavedReports(userId, page, size, keyword, year, sort, null);
  }

  @Override
  public PageResult<ReportSnapshotView> getSavedReports(
      Long userId, int page, int size, String keyword, Integer year, String sort, Integer recentDays) {
    if (userId == null) {
      throw new BusinessException(401, ErrorKeys.UNAUTHORIZED, "请先登录后查看报告中心");
    }

    int normalizedPage = Math.max(page, 1);
    int normalizedSize = Math.min(Math.max(size, 1), 100);
    LambdaQueryWrapper<ReportSnapshot> wrapper =
        new LambdaQueryWrapper<ReportSnapshot>().eq(ReportSnapshot::getUserId, userId);
    String normalizedKeyword = keyword == null ? "" : keyword.trim();
    if (!normalizedKeyword.isBlank()) {
      wrapper.and(
          nested ->
              nested
                  .like(ReportSnapshot::getStockCode, normalizedKeyword)
                  .or()
                  .like(ReportSnapshot::getStockName, normalizedKeyword)
                  .or()
                  .like(ReportSnapshot::getSummary, normalizedKeyword));
    }
    if (year != null) {
      wrapper.eq(ReportSnapshot::getYear, year);
    }
    if (recentDays != null) {
      wrapper.ge(ReportSnapshot::getCreateTime, LocalDateTime.now().minusDays(recentDays));
    }
    applyReportSort(wrapper, sort);

    Page<ReportSnapshot> result =
        reportSnapshotMapper.selectPage(new Page<>(normalizedPage, normalizedSize), wrapper);

    return new PageResult<>(
        result.getRecords().stream().map(this::toSnapshotView).toList(),
        result.getTotal(),
        normalizedPage,
        normalizedSize);
  }

  @Override
  public ReportSnapshotDetailView getSavedReport(Long userId, Long reportId) {
    if (userId == null) {
      throw new BusinessException(401, ErrorKeys.UNAUTHORIZED, "请先登录后查看报告中心");
    }

    ReportSnapshot snapshot =
        reportSnapshotMapper.selectOne(
            new LambdaQueryWrapper<ReportSnapshot>()
                .eq(ReportSnapshot::getId, reportId)
                .eq(ReportSnapshot::getUserId, userId)
                .last("LIMIT 1"));
    if (snapshot == null) {
      throw new BusinessException(404, ErrorKeys.NOT_FOUND, "未找到该报告快照");
    }

    ResearchReport report =
        new ResearchReport(
            snapshot.getSummary(),
            snapshot.getCompanyProfile(),
            snapshot.getFinancialHighlights(),
            snapshot.getGrowthAnalysis(),
            snapshot.getCashflowAnalysis(),
            snapshot.getRiskSignals(),
            snapshot.getAiConclusion(),
            buildAnalysisBlocks(
                snapshot.getSummary(),
                snapshot.getFinancialHighlights(),
                snapshot.getGrowthAnalysis(),
                snapshot.getCashflowAnalysis(),
                snapshot.getRiskSignals(),
                snapshot.getAiConclusion()),
            Map.of(),
            List.of());

    return new ReportSnapshotDetailView(
        snapshot.getId(),
        snapshot.getStockCode(),
        snapshot.getStockName(),
        snapshot.getYear(),
        snapshot.getSummary(),
        report,
        snapshot.getReportMarkdown(),
        snapshot.getCreateTime());
  }

  @Override
  @Transactional
  public ResearchDraftView createDraft(Long userId, ResearchDraftRequest request) {
    if (userId == null) {
      throw new BusinessException(401, ErrorKeys.UNAUTHORIZED, "请先登录后再创建草稿");
    }

    LocalDateTime now = LocalDateTime.now();
    ResearchDraft draft = new ResearchDraft();
    draft.setUserId(userId);
    draft.setTitle(blankFallback(request.getTitle(), "未命名研报草稿"));
    draft.setStockCode(normalizeStockCode(request.getStockCode()));
    draft.setContent(blankFallback(request.getContent(), ""));
    draft.setSource(normalizeDraftSource(request.getSource()));
    draft.setStatus(DEFAULT_DRAFT_STATUS);
    draft.setCreateTime(now);
    draft.setUpdateTime(now);
    researchDraftMapper.insert(draft);
    return toResearchDraftView(draft);
  }

  @Override
  public PageResult<ResearchDraftView> getDrafts(Long userId, int page, int size) {
    if (userId == null) {
      throw new BusinessException(401, ErrorKeys.UNAUTHORIZED, "请先登录后再查看草稿");
    }

    int normalizedPage = Math.max(page, 1);
    int normalizedSize = Math.min(Math.max(size, 1), 100);
    Page<ResearchDraft> result =
        researchDraftMapper.selectPage(
            new Page<>(normalizedPage, normalizedSize),
            new LambdaQueryWrapper<ResearchDraft>()
                .eq(ResearchDraft::getUserId, userId)
                .eq(ResearchDraft::getStatus, DEFAULT_DRAFT_STATUS)
                .orderByDesc(ResearchDraft::getUpdateTime)
                .orderByDesc(ResearchDraft::getId));

    return new PageResult<>(
        result.getRecords().stream().map(this::toResearchDraftView).toList(),
        result.getTotal(),
        normalizedPage,
        normalizedSize);
  }

  @Override
  public ResearchDraftView getDraft(Long userId, Long draftId) {
    if (userId == null) {
      throw new BusinessException(401, ErrorKeys.UNAUTHORIZED, "请先登录后再查看草稿");
    }
    return toResearchDraftView(requireOwnedDraft(userId, draftId));
  }

  @Override
  @Transactional
  public void updateDraft(Long userId, Long draftId, ResearchDraftRequest request) {
    if (userId == null) {
      throw new BusinessException(401, ErrorKeys.UNAUTHORIZED, "请先登录后再更新草稿");
    }

    ResearchDraft draft = requireOwnedDraft(userId, draftId);
    draft.setTitle(blankFallback(request.getTitle(), draft.getTitle()));
    draft.setStockCode(normalizeStockCode(request.getStockCode()));
    draft.setContent(blankFallback(request.getContent(), ""));
    draft.setSource(normalizeDraftSource(request.getSource()));
    draft.setUpdateTime(LocalDateTime.now());
    researchDraftMapper.updateById(draft);
  }

  @Override
  @Transactional
  public void deleteDraft(Long userId, Long draftId) {
    if (userId == null) {
      throw new BusinessException(401, ErrorKeys.UNAUTHORIZED, "请先登录后再删除草稿");
    }
    ResearchDraft draft = requireOwnedDraft(userId, draftId);
    researchDraftMapper.deleteById(draft.getId());
  }

  private ReportSnapshotView toSnapshotView(ReportSnapshot item) {
    return new ReportSnapshotView(
        item.getId(),
        item.getStockCode(),
        item.getStockName(),
        item.getYear(),
        item.getSummary(),
        item.getReportMarkdown(),
        item.getCreateTime());
  }

  private ResearchDraftView toResearchDraftView(ResearchDraft draft) {
    return new ResearchDraftView(
        draft.getId(),
        draft.getTitle(),
        blankFallback(draft.getStockCode(), ""),
        blankFallback(draft.getContent(), ""),
        normalizeDraftSource(draft.getSource()),
        blankFallback(draft.getStatus(), DEFAULT_DRAFT_STATUS),
        draft.getCreateTime(),
        draft.getUpdateTime());
  }

  private ResearchDraft requireOwnedDraft(Long userId, Long draftId) {
    ResearchDraft draft =
        researchDraftMapper.selectOne(
            new LambdaQueryWrapper<ResearchDraft>()
                .eq(ResearchDraft::getId, draftId)
                .eq(ResearchDraft::getUserId, userId)
                .last("LIMIT 1"));
    if (draft == null) {
      throw new BusinessException(404, ErrorKeys.NOT_FOUND, "未找到该研报草稿");
    }
    return draft;
  }

  private String normalizeDraftSource(String source) {
    return blankFallback(source, DEFAULT_DRAFT_SOURCE);
  }

  private String normalizeStockCode(String stockCode) {
    String normalized = blankFallback(stockCode, "");
    return normalized.isBlank() ? null : normalized;
  }

  private void applyReportSort(LambdaQueryWrapper<ReportSnapshot> wrapper, String sort) {
    switch (sort == null ? DEFAULT_SORT : sort) {
      case "created_asc" -> wrapper.orderByAsc(ReportSnapshot::getCreateTime);
      case "year_desc" ->
          wrapper.orderByDesc(ReportSnapshot::getYear).orderByDesc(ReportSnapshot::getCreateTime);
      case "year_asc" ->
          wrapper.orderByAsc(ReportSnapshot::getYear).orderByDesc(ReportSnapshot::getCreateTime);
      default -> wrapper.orderByDesc(ReportSnapshot::getCreateTime);
    }
  }

  private String buildGrowthAnalysis(Double yoyRevenue, Double yoyNetProfit) {
    double revenue = valueOrDefault(yoyRevenue);
    double profit = valueOrDefault(yoyNetProfit);
    if (revenue >= 0.10D && profit >= 0.10D) {
      return "公司收入和利润保持双位数增长，成长性表现较强。";
    }
    if (revenue >= 0D && profit >= 0D) {
      return "公司仍保持增长，但增速开始回落，需要继续观察经营弹性。";
    }
    return "公司增长承压，需结合行业景气度与竞争格局进一步判断。";
  }

  private String buildCashflowAnalysis(Double operatingCashFlow, Double netProfit) {
    double cashflow = valueOrDefault(operatingCashFlow);
    double profit = valueOrDefault(netProfit);
    if (cashflow >= profit && profit > 0D) {
      return "经营现金流能够覆盖净利润，利润含金量较好。";
    }
    if (cashflow > 0D) {
      return "经营现金流为正但覆盖能力一般，需要继续跟踪回款与库存变化。";
    }
    return "经营现金流偏弱，需要重点关注回款、库存和资本开支压力。";
  }

  private String buildRiskSignals(Double debtRatio) {
    if (valueOrDefault(debtRatio) >= 0.65D) {
      return "资产负债率偏高，建议重点关注杠杆与偿债能力。";
    }
    return "当前财务结构整体稳健，但仍需持续关注行业波动与业绩兑现。";
  }

  private String toMarkdown(String stockName, String stockCode, Integer year, ResearchReport report) {
    return String.join(
        "\n\n",
        "# " + stockName + "（" + stockCode + "）" + year + " 年研究报告",
        "## 摘要\n" + blankFallback(report.getSummary(), "暂无摘要"),
        "## 公司概况\n" + blankFallback(report.getCompanyProfile(), "暂无公司概况"),
        "## 财务亮点\n" + blankFallback(report.getFinancialHighlights(), "暂无财务亮点"),
        "## 成长性分析\n" + blankFallback(report.getGrowthAnalysis(), "暂无成长性分析"),
        "## 现金流分析\n" + blankFallback(report.getCashflowAnalysis(), "暂无现金流分析"),
        "## 风险提示\n" + blankFallback(report.getRiskSignals(), "暂无风险提示"),
        "## AI 总结\n" + blankFallback(report.getAiConclusion(), "暂无 AI 总结"),
        "## 因子评分\n" + factorScorecardMarkdown(report.getFactorScorecard()),
        "## 数据质量\n" + dataQualityMarkdown(report.getDataQualityWarnings()));
  }

  private List<Map<String, String>> buildAnalysisBlocks(
      String summary,
      String financialHighlights,
      String growthAnalysis,
      String cashflowAnalysis,
      String riskSignals,
      String aiConclusion) {
    return List.of(
        analysisBlock("摘要", summary),
        analysisBlock("关键指标解释", financialHighlights),
        analysisBlock("亮点", growthAnalysis),
        analysisBlock("风险", riskSignals),
        analysisBlock("待验证问题", cashflowAnalysis),
        analysisBlock("结论", aiConclusion));
  }

  private Map<String, String> analysisBlock(String title, String content) {
    Map<String, String> block = new LinkedHashMap<>();
    block.put("title", title);
    block.put("content", blankFallback(content, "暂无内容"));
    return block;
  }

  private Map<String, Object> buildFactorScorecard(StockFinancialDataResponse financial) {
    Map<String, Object> scorecard = new LinkedHashMap<>();
    scorecard.put("profitabilityScore", scoreHigherBetter(financial.getRoe(), 0.05D, 0.30D));
    scorecard.put(
        "growthScore",
        average(
            scoreHigherBetter(financial.getYoyRevenue(), -0.10D, 0.25D),
            scoreHigherBetter(financial.getYoyNetProfit(), -0.10D, 0.25D)));
    scorecard.put("solvencyScore", scoreLowerBetter(financial.getDebtRatio(), 0.85D, 0.25D));
    scorecard.put("cashflowScore", cashflowScore(financial));
    scorecard.put("valuationScore", 60D);
    scorecard.put(
        "factorScore",
        roundScore(
            ((Double) scorecard.get("profitabilityScore")) * 0.28D
                + ((Double) scorecard.get("growthScore")) * 0.24D
                + ((Double) scorecard.get("solvencyScore")) * 0.18D
                + ((Double) scorecard.get("valuationScore")) * 0.15D
                + ((Double) scorecard.get("cashflowScore")) * 0.15D));
    scorecard.put("valuationNote", "当前报告不输出交易建议；估值项采用中性分，需结合 PE/PB 数据复核。");
    return scorecard;
  }

  private List<String> buildDataQualityWarnings(StockFinancialDataResponse financial) {
    List<String> warnings = new ArrayList<>();
    if (valueOrDefault(financial.getRevenue()) <= 0D) {
      warnings.add("营收数据缺失或为 0，摘要可信度需要人工复核。");
    }
    if (valueOrDefault(financial.getNetProfit()) <= 0D) {
      warnings.add("净利润数据缺失或为 0，盈利质量判断需要人工复核。");
    }
    if (valueOrDefault(financial.getOperatingCashFlow()) == 0D) {
      warnings.add("经营现金流为 0 或缺失，现金流分析可能偏保守。");
    }
    if (warnings.isEmpty()) {
      warnings.add("核心财务字段完整，适合用于演示和初步研究。");
    }
    return warnings;
  }

  private String factorScorecardMarkdown(Map<String, Object> scorecard) {
    if (scorecard == null || scorecard.isEmpty()) {
      return "暂无因子评分";
    }
    return String.format(
        "综合 %.1f；盈利 %.1f，成长 %.1f，偿债 %.1f，估值 %.1f，现金流 %.1f。",
        number(scorecard.get("factorScore")),
        number(scorecard.get("profitabilityScore")),
        number(scorecard.get("growthScore")),
        number(scorecard.get("solvencyScore")),
        number(scorecard.get("valuationScore")),
        number(scorecard.get("cashflowScore")));
  }

  private String dataQualityMarkdown(List<String> warnings) {
    if (warnings == null || warnings.isEmpty()) {
      return "暂无数据质量提示";
    }
    return String.join("\n", warnings.stream().map(item -> "- " + item).toList());
  }

  private double scoreHigherBetter(Double value, double weakLine, double strongLine) {
    return roundScore(
        clamp((valueOrDefault(value) - weakLine) / (strongLine - weakLine) * 100D, 0D, 100D));
  }

  private double scoreLowerBetter(Double value, double weakLine, double strongLine) {
    return roundScore(
        clamp((weakLine - valueOrDefault(value)) / (weakLine - strongLine) * 100D, 0D, 100D));
  }

  private double cashflowScore(StockFinancialDataResponse financial) {
    double netProfit = valueOrDefault(financial.getNetProfit());
    double operatingCashFlow = valueOrDefault(financial.getOperatingCashFlow());
    if (netProfit <= 0D) {
      return operatingCashFlow > 0D ? 70D : 40D;
    }
    return roundScore(clamp(operatingCashFlow / netProfit * 80D, 0D, 100D));
  }

  private double average(double... values) {
    double total = 0D;
    for (double value : values) {
      total += value;
    }
    return roundScore(total / values.length);
  }

  private double clamp(double value, double min, double max) {
    return Math.max(min, Math.min(max, value));
  }

  private double roundScore(double value) {
    return Math.round(value * 10D) / 10D;
  }

  private double number(Object value) {
    return value instanceof Number number ? number.doubleValue() : 0D;
  }

  private double safePercent(Double value) {
    return valueOrDefault(value) * 100D;
  }

  private double valueOrDefault(Double value) {
    return value == null ? 0D : value;
  }

  private String blankFallback(String value, String fallback) {
    return value == null || value.isBlank() ? fallback : value;
  }
}
