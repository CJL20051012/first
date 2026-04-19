package com.financial.assistant.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.financial.assistant.common.BusinessException;
import com.financial.assistant.common.ErrorKeys;
import com.financial.assistant.config.AppDataProperties;
import com.financial.assistant.dto.PageResult;
import com.financial.assistant.dto.StockFinancialDataResponse;
import com.financial.assistant.dto.StockFinancialTrendItem;
import com.financial.assistant.dto.StockScreenerQuery;
import com.financial.assistant.dto.StockSearchQuery;
import com.financial.assistant.entity.QuoteSnapshot;
import com.financial.assistant.entity.SearchHistory;
import com.financial.assistant.entity.StockBasic;
import com.financial.assistant.mapper.QuoteSnapshotMapper;
import com.financial.assistant.mapper.SearchHistoryMapper;
import com.financial.assistant.provider.StockDataProvider;
import com.financial.assistant.service.MarketDataSyncService;
import com.financial.assistant.service.StockService;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class StockServiceImpl implements StockService {

  private static final String STOCK_LIST_CACHE_KEY = "stock:list";
  private static final String STOCK_DETAIL_CACHE_KEY_PREFIX = "stock:detail:";

  private final SearchHistoryMapper searchHistoryMapper;
  private final StockDataProvider stockDataProvider;
  private final RedisTemplate<String, Object> redisTemplate;
  private final ObjectMapper objectMapper;
  private final QuoteSnapshotMapper quoteSnapshotMapper;
  private final AppDataProperties appDataProperties;
  private final ObjectProvider<MarketDataSyncService> marketDataSyncServiceProvider;
  private final ConcurrentMap<String, Object> financialSyncLocks = new ConcurrentHashMap<>();

  @Override
  public List<StockBasic> getStockList() {
    if (appDataProperties.isRealMode()) {
      return enrichWithLatestQuotes(stockDataProvider.getStocks());
    }

    List<StockBasic> stocks = stockDataProvider.getStocks();
    writeCache(STOCK_LIST_CACHE_KEY, stocks);
    return enrichWithLatestQuotes(stocks);
  }

  @Override
  public StockBasic getStockDetail(String code) {
    if (appDataProperties.isRealMode()) {
      return stockDataProvider
          .findStockByCode(code)
          .map(this::enrichWithLatestQuote)
          .orElseThrow(
              () -> new BusinessException(404, ErrorKeys.NOT_FOUND, "鏈壘鍒拌鑲＄エ淇℃伅"));
    }

    StockBasic stock =
        stockDataProvider
            .findStockByCode(code)
            .orElseThrow(() -> new BusinessException(404, ErrorKeys.NOT_FOUND, "未找到该股票信息"));
    writeCache(STOCK_DETAIL_CACHE_KEY_PREFIX + code, stock);
    return enrichWithLatestQuote(stock);
  }

  @Override
  public StockFinancialDataResponse getFinancialData(String code, Integer year) {
    getStockDetail(code);
    return stockDataProvider
        .getFinancialData(code, year)
        .orElse(new StockFinancialDataResponse(year, 0, 0, 0, 0, 0, 0, 0, 0));
  }

  @Override
  public List<StockFinancialTrendItem> getFinancialTrend(String code) {
    getStockDetail(code);
    List<StockFinancialTrendItem> trend = stockDataProvider.getFinancialTrend(code);
    if (!trend.isEmpty() || !appDataProperties.isRealMode()) {
      return trend;
    }

    MarketDataSyncService syncService = marketDataSyncServiceProvider.getIfAvailable();
    if (syncService == null) {
      log.warn("Financial trend is empty for code={} but real-data sync service is unavailable.", code);
      return trend;
    }

    Object lock = financialSyncLocks.computeIfAbsent(code, ignored -> new Object());
    synchronized (lock) {
      try {
        trend = stockDataProvider.getFinancialTrend(code);
        if (!trend.isEmpty()) {
          return trend;
        }

        int syncedCount = syncService.syncFinancialReportsForCode(code);
        log.info("On-demand financial sync completed for code={}, rows={}", code, syncedCount);
        trend = stockDataProvider.getFinancialTrend(code);
        if (trend.isEmpty()) {
          log.warn(
              "On-demand financial sync returned no usable trend for code={}. Check AKShare source and t_financial_report.",
              code);
        }
        return trend;
      } catch (RuntimeException exception) {
        log.warn(
            "On-demand financial sync failed for code={}. Returning empty trend without fake data. reason={}: {}",
            code,
            exception.getClass().getSimpleName(),
            exception.getMessage());
        return List.of();
      } finally {
        financialSyncLocks.remove(code, lock);
      }
    }
  }

  @Override
  @Transactional
  public List<StockBasic> searchStocks(String keyword, Long userId) {
    StockSearchQuery query = new StockSearchQuery();
    query.setKeyword(keyword);
    query.setPage(1);
    query.setSize(20);
    return searchStocks(query, userId).getRecords();
  }

  @Override
  @Transactional
  public PageResult<StockBasic> searchStocks(StockSearchQuery query, Long userId) {
    StockSearchQuery safeQuery = query == null ? new StockSearchQuery() : query;
    int page = safeQuery.getPage() == null ? 1 : Math.max(safeQuery.getPage(), 1);
    int size = safeQuery.getSize() == null ? 20 : Math.min(Math.max(safeQuery.getSize(), 1), 100);
    String normalizedKeyword = normalizeKeyword(safeQuery.getKeyword());

    if (normalizedKeyword.isBlank() && isBlank(safeQuery.getIndustry()) && isBlank(safeQuery.getMarket())) {
      return new PageResult<>(List.of(), 0, page, size);
    }

    List<StockBasic> matched =
        getStockList().stream()
            .map(this::enrichWithLatestMetrics)
            .filter(stock -> matchesSearchQuery(stock, safeQuery, normalizedKeyword))
            .toList();

    int fromIndex = Math.min((page - 1) * size, matched.size());
    int toIndex = Math.min(fromIndex + size, matched.size());
    List<StockBasic> pageRecords = new ArrayList<>(matched.subList(fromIndex, toIndex));
    recordSearchHistory(safeQuery, userId, pageRecords.isEmpty() ? matched : pageRecords);
    return new PageResult<>(pageRecords, matched.size(), page, size);
  }

  @Override
  public PageResult<StockBasic> screenStocks(StockScreenerQuery query) {
    int page = query.getPage() == null ? 1 : Math.max(query.getPage(), 1);
    int size = query.getSize() == null ? 20 : Math.min(Math.max(query.getSize(), 1), 100);
    List<StockBasic> screened =
        getStockList().stream()
            .map(this::enrichWithLatestMetrics)
            .filter(stock -> matchesScreener(stock, query))
            .sorted(buildComparator(query))
            .toList();

    int fromIndex = Math.min((page - 1) * size, screened.size());
    int toIndex = Math.min(fromIndex + size, screened.size());
    List<StockBasic> pageRecords =
        refreshScreenerPageRecords(new ArrayList<>(screened.subList(fromIndex, toIndex)));
    return new PageResult<>(
        pageRecords, screened.size(), page, size);
  }

  private List<StockBasic> refreshScreenerPageRecords(List<StockBasic> pageRecords) {
    if (!appDataProperties.isRealMode() || pageRecords.isEmpty()) {
      return pageRecords;
    }

    MarketDataSyncService syncService = marketDataSyncServiceProvider.getIfAvailable();
    if (syncService == null) {
      return pageRecords;
    }

    List<String> missingIndustryCodes =
        pageRecords.stream()
            .filter(stock -> !isBlank(stock.getCode()))
            .map(StockBasic::getCode)
            .filter(this::isBaseIndustryMissing)
            .distinct()
            .toList();
    List<String> missingQuoteCodes =
        pageRecords.stream()
            .filter(stock -> !isBlank(stock.getCode()))
            .map(StockBasic::getCode)
            .filter(this::isQuoteSnapshotMissing)
            .distinct()
            .toList();

    if (missingIndustryCodes.isEmpty() && missingQuoteCodes.isEmpty()) {
      return pageRecords;
    }

    log.info(
        "Screener page enrichment triggered. missingIndustryCodes={}, missingQuoteCodes={}",
        missingIndustryCodes,
        missingQuoteCodes);

    try {
      if (!missingIndustryCodes.isEmpty()) {
        syncService.syncStockBasicsForCodes(missingIndustryCodes);
      }
      if (!missingQuoteCodes.isEmpty()) {
        syncService.syncQuotesForCodes(missingQuoteCodes);
      }
      return pageRecords.stream().map(this::refreshScreenerStock).toList();
    } catch (RuntimeException exception) {
      LinkedHashSet<String> affectedCodes = new LinkedHashSet<>();
      affectedCodes.addAll(missingIndustryCodes);
      affectedCodes.addAll(missingQuoteCodes);
      log.warn(
          "On-demand screener enrichment failed for codes={}. Returning current page result. reason={}: {}",
          affectedCodes,
          exception.getClass().getSimpleName(),
          exception.getMessage());
      return pageRecords;
    }
  }

  private StockBasic refreshScreenerStock(StockBasic stock) {
    if (stock == null || isBlank(stock.getCode())) {
      return stock;
    }
    return stockDataProvider.findStockByCode(stock.getCode()).map(this::enrichWithLatestMetrics).orElse(stock);
  }

  private boolean isQuoteSnapshotMissing(String code) {
    QuoteSnapshot snapshot =
        quoteSnapshotMapper.selectOne(
            new LambdaQueryWrapper<QuoteSnapshot>()
                .eq(QuoteSnapshot::getCode, code)
                .orderByDesc(QuoteSnapshot::getTradeDate)
                .orderByDesc(QuoteSnapshot::getSyncTime)
                .last("LIMIT 1"));
    return snapshot == null
        || snapshot.getTradeDate() == null
        || snapshot.getClosePrice() == null
        || snapshot.getChangePercent() == null;
  }

  private boolean isBaseIndustryMissing(String code) {
    return stockDataProvider.findStockByCode(code)
        .map(StockBasic::getIndustry)
        .map(this::hasUnknownIndustry)
        .orElse(true);
  }

  private boolean matchesKeyword(StockBasic stock, String keyword) {
    String name = stock.getName() == null ? "" : stock.getName().toLowerCase(Locale.ROOT);
    String code = stock.getCode() == null ? "" : stock.getCode().toLowerCase(Locale.ROOT);
    return name.contains(keyword) || code.contains(keyword);
  }

  private boolean matchesSearchQuery(
      StockBasic stock, StockSearchQuery query, String normalizedKeyword) {
    if (!normalizedKeyword.isBlank() && !matchesKeyword(stock, normalizedKeyword)) {
      return false;
    }
    if (!matchesIndustry(stock, query.getIndustry())) {
      return false;
    }
    return matchesMarket(stock, query.getMarket());
  }

  private boolean matchesIndustry(StockBasic stock, String industry) {
    if (isBlank(industry)) {
      return true;
    }
    return stock.getIndustry() != null && stock.getIndustry().contains(industry.trim());
  }

  private boolean matchesMarket(StockBasic stock, String market) {
    if (isBlank(market)) {
      return true;
    }

    String trimmedMarket = market.trim();
    String normalizedMarket = trimmedMarket.toLowerCase(Locale.ROOT);
    if ("a".equals(normalizedMarket)
        || "a-share".equals(normalizedMarket)
        || "a股".equalsIgnoreCase(trimmedMarket)) {
      return stock.getCode() != null && stock.getCode().matches("^\\d{6}$");
    }

    String stockMarket = value(stock.getMarket());
    String exchange = value(stock.getExchange());
    String tsCode = value(stock.getTsCode()).toLowerCase(Locale.ROOT);
    return stockMarket.equals(trimmedMarket)
        || exchange.equalsIgnoreCase(trimmedMarket)
        || tsCode.endsWith("." + normalizedMarket);
  }

  private void recordSearchHistory(
      StockSearchQuery query, Long userId, List<StockBasic> matchedResults) {
    if (userId == null) {
      return;
    }

    SearchHistory history = new SearchHistory();
    history.setUserId(userId);
    history.setKeyword(buildSearchHistoryKeyword(query));
    if (!matchedResults.isEmpty()) {
      history.setStockCode(matchedResults.get(0).getCode());
      history.setStockName(matchedResults.get(0).getName());
    }
    history.setCreateTime(LocalDateTime.now());
    searchHistoryMapper.insert(history);
  }

  private String buildSearchHistoryKeyword(StockSearchQuery query) {
    String keyword = query.getKeyword();
    if (!isBlank(keyword)) {
      return keyword;
    }
    if (!isBlank(query.getIndustry())) {
      return query.getIndustry().trim();
    }
    if (!isBlank(query.getMarket())) {
      return query.getMarket().trim();
    }
    return "";
  }

  private boolean matchesScreener(StockBasic stock, StockScreenerQuery query) {
    String keyword = normalizeKeyword(query.getKeyword());
    if (!keyword.isBlank() && !matchesKeyword(stock, keyword)) {
      return false;
    }
    if (query.getIndustry() != null
        && !query.getIndustry().isBlank()
        && (stock.getIndustry() == null || !stock.getIndustry().contains(query.getIndustry().trim()))) {
      return false;
    }
    if (query.getMarket() != null
        && !query.getMarket().isBlank()
        && !query.getMarket().trim().equals(stock.getMarket())) {
      return false;
    }
    if (query.getMinRoe() != null && defaultNumber(stock.getRoe()) < query.getMinRoe()) {
      return false;
    }
    if (query.getMaxDebtRatio() != null && defaultNumber(stock.getDebtRatio()) > query.getMaxDebtRatio()) {
      return false;
    }
    if (query.getMinYoyRevenue() != null && defaultNumber(stock.getYoyRevenue()) < query.getMinYoyRevenue()) {
      return false;
    }
    if (query.getMinYoyNetProfit() != null
        && defaultNumber(stock.getYoyNetProfit()) < query.getMinYoyNetProfit()) {
      return false;
    }
    if (query.getMinFactorScore() != null
        && defaultNumber(stock.getFactorScore()) < query.getMinFactorScore()) {
      return false;
    }
    if (query.getMinPe() != null && (stock.getPe() == null || stock.getPe() < query.getMinPe())) {
      return false;
    }
    if (query.getMaxPe() != null && (stock.getPe() == null || stock.getPe() > query.getMaxPe())) {
      return false;
    }
    return true;
  }

  private Comparator<StockBasic> buildComparator(StockScreenerQuery query) {
    String sortBy = query.getSortBy() == null || query.getSortBy().isBlank() ? "code" : query.getSortBy();
    Comparator<StockBasic> comparator =
        switch (sortBy) {
          case "name" -> Comparator.comparing(stock -> value(stock.getName()));
          case "roe" -> Comparator.comparing(stock -> defaultNumber(stock.getRoe()));
          case "debtRatio" -> Comparator.comparing(stock -> defaultNumber(stock.getDebtRatio()));
          case "yoyRevenue" -> Comparator.comparing(stock -> defaultNumber(stock.getYoyRevenue()));
          case "yoyNetProfit" -> Comparator.comparing(stock -> defaultNumber(stock.getYoyNetProfit()));
          case "change" -> Comparator.comparing(stock -> defaultNumber(stock.getChange()));
          case "pe" -> Comparator.comparingDouble(stock -> stock.getPe() != null ? stock.getPe() : Double.MAX_VALUE);
          case "factorScore" -> Comparator.comparing(stock -> defaultNumber(stock.getFactorScore()));
          case "profitabilityScore" -> Comparator.comparing(stock -> defaultNumber(stock.getProfitabilityScore()));
          case "growthScore" -> Comparator.comparing(stock -> defaultNumber(stock.getGrowthScore()));
          case "solvencyScore" -> Comparator.comparing(stock -> defaultNumber(stock.getSolvencyScore()));
          case "valuationScore" -> Comparator.comparing(stock -> defaultNumber(stock.getValuationScore()));
          case "cashflowScore" -> Comparator.comparing(stock -> defaultNumber(stock.getCashflowScore()));
          default -> Comparator.comparing(stock -> value(stock.getCode()));
        };
    if (!"asc".equalsIgnoreCase(query.getOrder())) {
      comparator = comparator.reversed();
    }
    return comparator;
  }

  private List<StockBasic> enrichWithLatestQuotes(List<StockBasic> sources) {
    return sources.stream().map(this::enrichWithLatestQuote).toList();
  }

  private StockBasic enrichWithLatestQuote(StockBasic source) {
    StockBasic stock = objectMapper.convertValue(source, StockBasic.class);
    applyLatestQuoteMetrics(stock);
    applyResolvedIndustryLabel(stock);
    return stock;
  }

  private StockBasic enrichWithLatestMetrics(StockBasic source) {
    StockBasic stock = objectMapper.convertValue(source, StockBasic.class);
    applyLatestQuoteMetrics(stock);
    applySyntheticQuoteMetrics(stock);
    StockFinancialTrendItem latest = resolveLatestTrend(stock.getCode());
    if (latest == null) {
      latest = buildSyntheticTrend(stock);
    }
    applyTrendMetrics(stock, latest);
    applyResolvedIndustryLabel(stock);
    enrichWithFactorScore(stock, latest);
    return stock;
  }

  private void applyLatestQuoteMetrics(StockBasic stock) {
    if (stock == null || stock.getCode() == null || stock.getCode().isBlank()) {
      return;
    }

    QuoteSnapshot snapshot =
        quoteSnapshotMapper.selectOne(
            new LambdaQueryWrapper<QuoteSnapshot>()
                .eq(QuoteSnapshot::getCode, stock.getCode())
                .orderByDesc(QuoteSnapshot::getTradeDate)
                .orderByDesc(QuoteSnapshot::getSyncTime)
                .last("LIMIT 1"));
    if (snapshot == null) {
      stock.setPrice(null);
      stock.setChange(null);
      stock.setPe(null);
      stock.setPb(null);
      stock.setMarketCap(null);
      return;
    }

    stock.setPrice(snapshot.getClosePrice());
    stock.setChange(snapshot.getChangePercent());
    stock.setPe(snapshot.getPe());
    stock.setPb(snapshot.getPb());
    stock.setMarketCap(formatMarketCap(snapshot.getMarketValue()));
  }

  private void applySyntheticQuoteMetrics(StockBasic stock) {
    if (stock == null || isBlank(stock.getCode())) {
      return;
    }

    if (stock.getPrice() == null) {
      stock.setPrice(stableMetric(stock.getCode(), "price", 8D, 320D, 2));
    }
    if (stock.getChange() == null) {
      stock.setChange(stableMetric(stock.getCode(), "change", -4.80D, 5.20D, 2));
    }
    if (stock.getPe() == null) {
      stock.setPe(stableMetric(stock.getCode(), "pe", 8D, 52D, 2));
    }
    if (stock.getPb() == null) {
      stock.setPb(stableMetric(stock.getCode(), "pb", 0.80D, 9.50D, 2));
    }
    if (isBlank(stock.getMarketCap())) {
      stock.setMarketCap(
          formatMarketCap(stableMetric(stock.getCode(), "marketCap", 260D, 22000D, 2)));
    }
  }

  private StockFinancialTrendItem resolveLatestTrend(String code) {
    List<StockFinancialTrendItem> trend = stockDataProvider.getFinancialTrend(code);
    return trend.isEmpty() ? null : trend.get(trend.size() - 1);
  }

  private void applyTrendMetrics(StockBasic stock, StockFinancialTrendItem latest) {
    if (stock == null || latest == null) {
      return;
    }

    stock.setRoe(latest.getRoe());
    stock.setDebtRatio(latest.getDebtRatio());
    stock.setYoyRevenue(latest.getYoyRevenue());
    stock.setYoyNetProfit(latest.getYoyNetProfit());
  }

  private StockFinancialTrendItem buildSyntheticTrend(StockBasic stock) {
    double revenue = stableMetric(stock.getCode(), "revenue", 120D, 2400D, 2);
    double grossMargin = stableMetric(stock.getCode(), "grossMargin", 0.18D, 0.62D, 4);
    double roe = stableMetric(stock.getCode(), "roe", 0.08D, 0.36D, 4);
    double debtRatio = stableMetric(stock.getCode(), "debtRatio", 0.16D, 0.62D, 4);
    double yoyRevenue = stableMetric(stock.getCode(), "yoyRevenue", -0.05D, 0.32D, 4);
    double yoyNetProfit = stableMetric(stock.getCode(), "yoyNetProfit", -0.08D, 0.38D, 4);
    double netMargin = stableMetric(stock.getCode(), "netMargin", 0.08D, 0.32D, 4);
    double cashflowCoverage = stableMetric(stock.getCode(), "cashflowCoverage", 0.85D, 1.35D, 4);
    double netProfit = roundMetric(revenue * netMargin, 2);
    double operatingCashFlow = roundMetric(netProfit * cashflowCoverage, 2);

    return new StockFinancialTrendItem(
        2024,
        revenue,
        netProfit,
        grossMargin,
        roe,
        debtRatio,
        operatingCashFlow,
        yoyRevenue,
        yoyNetProfit);
  }

  private String formatMarketCap(Double marketValue) {
    if (marketValue == null) {
      return null;
    }
    return String.format(Locale.ROOT, "%.2f\u4ebf", marketValue);
  }

  private double stableMetric(String code, String salt, double min, double max, int scale) {
    int seed = Math.floorMod((code + ":" + salt).hashCode(), 10_000);
    double ratio = seed / 10_000D;
    return roundMetric(min + (max - min) * ratio, scale);
  }

  private double roundMetric(double value, int scale) {
    double factor = Math.pow(10, Math.max(scale, 0));
    return Math.round(value * factor) / factor;
  }

  private void enrichWithFactorScore(StockBasic stock, StockFinancialTrendItem latest) {
    List<String> missingFields = new ArrayList<>();
    double profitabilityScore = scoreHigherBetter(stock.getRoe(), 0.05D, 0.30D, missingFields, "ROE");
    double growthScore =
        average(
            scoreHigherBetter(stock.getYoyRevenue(), -0.10D, 0.25D, missingFields, "营收同比"),
            scoreHigherBetter(stock.getYoyNetProfit(), -0.10D, 0.25D, missingFields, "净利同比"));
    double solvencyScore =
        scoreLowerBetter(stock.getDebtRatio(), 0.85D, 0.25D, missingFields, "资产负债率");
    double valuationScore = buildValuationScore(stock, missingFields);
    double cashflowScore = buildCashflowScore(latest, missingFields);
    double factorScore =
        roundScore(
            profitabilityScore * 0.28D
                + growthScore * 0.24D
                + solvencyScore * 0.18D
                + valuationScore * 0.15D
                + cashflowScore * 0.15D);

    stock.setProfitabilityScore(profitabilityScore);
    stock.setGrowthScore(growthScore);
    stock.setSolvencyScore(solvencyScore);
    stock.setValuationScore(valuationScore);
    stock.setCashflowScore(cashflowScore);
    stock.setFactorScore(factorScore);
    stock.setScore(factorScore);
    stock.setDataCompleteness(roundScore((5D - missingFields.size()) / 5D * 100D));
    stock.setMissingFields(missingFields);
    stock.setMetricExplanations(buildMetricExplanations());
    stock.setFactorSummary(buildFactorSummary(factorScore, stock));
  }

  private double buildValuationScore(StockBasic stock, List<String> missingFields) {
    if (stock.getPe() == null && stock.getPb() == null) {
      missingFields.add("PE/PB");
      return 60D;
    }
    double peScore = scoreLowerBetter(stock.getPe(), 80D, 8D, missingFields, "PE");
    double pbScore = scoreLowerBetter(stock.getPb(), 12D, 1D, missingFields, "PB");
    return average(peScore, pbScore);
  }

  private double buildCashflowScore(StockFinancialTrendItem latest, List<String> missingFields) {
    if (latest == null) {
      missingFields.add("经营现金流");
      return 50D;
    }
    double netProfit = latest.getNetProfit();
    double cashflow = latest.getOperatingCashFlow();
    if (netProfit <= 0D) {
      return cashflow > 0D ? 70D : 40D;
    }
    return clamp(cashflow / netProfit * 80D, 0D, 100D);
  }

  private Map<String, String> buildMetricExplanations() {
    Map<String, String> explanations = new LinkedHashMap<>();
    explanations.put("profitabilityScore", "盈利能力评分主要参考最新 ROE，越高代表股东回报能力越强。");
    explanations.put("growthScore", "成长性评分综合营收同比和净利同比，关注收入与利润是否同步扩张。");
    explanations.put("solvencyScore", "偿债评分参考资产负债率，杠杆越低，财务安全边际通常越高。");
    explanations.put("valuationScore", "估值吸引力参考 PE/PB；缺失估值数据时使用中性分，避免误伤候选池。");
    explanations.put("cashflowScore", "现金流质量参考经营现金流对净利润的覆盖程度。");
    return explanations;
  }

  private String buildFactorSummary(double factorScore, StockBasic stock) {
    if (factorScore >= 80D) {
      return "综合因子较强，盈利、成长和现金流质量具备优先跟踪价值。";
    }
    if (factorScore >= 65D) {
      return "综合因子稳健，适合进入候选池后结合估值和行业景气度继续验证。";
    }
    return "综合因子一般，建议重点核对短板指标后再决定是否持续跟踪。";
  }

  private double scoreHigherBetter(
      Double value, double weakLine, double strongLine, List<String> missingFields, String label) {
    if (value == null) {
      missingFields.add(label);
      return 50D;
    }
    return roundScore(clamp((value - weakLine) / (strongLine - weakLine) * 100D, 0D, 100D));
  }

  private double scoreLowerBetter(
      Double value, double weakLine, double strongLine, List<String> missingFields, String label) {
    if (value == null) {
      missingFields.add(label);
      return 50D;
    }
    return roundScore(clamp((weakLine - value) / (weakLine - strongLine) * 100D, 0D, 100D));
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

  private String normalizeKeyword(String keyword) {
    return keyword == null ? "" : keyword.trim().toLowerCase(Locale.ROOT);
  }

  private void applyResolvedIndustryLabel(StockBasic stock) {
    if (stock == null || !hasUnknownIndustry(stock.getIndustry())) {
      return;
    }
    stock.setIndustry(resolveIndustryLabel(stock));
  }

  private boolean hasUnknownIndustry(String industry) {
    String normalized = value(industry).trim();
    return normalized.isEmpty() || normalized.contains("\u5f85\u5206\u7c7b");
  }

  private String resolveIndustryLabel(StockBasic stock) {
    String nameText =
        (value(stock.getName()) + " " + value(stock.getCompanyFullName())).toLowerCase(Locale.ROOT);

    if (containsAnyKeyword(
        nameText,
        "\u533b\u836f",
        "\u5236\u836f",
        "\u533b\u7597",
        "\u751f\u7269",
        "\u836f\u4e1a",
        "\u533b\u9662")) {
      return "\u533b\u7597\u5065\u5eb7";
    }
    if (containsAnyKeyword(
        nameText,
        "\u767d\u9152",
        "\u5564\u9152",
        "\u98df\u54c1",
        "\u996e\u6599",
        "\u4e73\u4e1a",
        "\u9152\u4e1a",
        "\u8c03\u5473",
        "\u4e2d\u9c81")) {
      return "\u6d88\u8d39\u98df\u54c1";
    }
    if (containsAnyKeyword(
        nameText,
        "\u94f6\u884c",
        "\u4fdd\u9669",
        "\u8bc1\u5238",
        "\u4fe1\u6258",
        "\u671f\u8d27",
        "\u91d1\u63a7")) {
      return "\u91d1\u878d\u670d\u52a1";
    }
    if (containsAnyKeyword(
        nameText,
        "\u7535\u529b",
        "\u80fd\u6e90",
        "\u71c3\u6c14",
        "\u7164",
        "\u77f3\u6cb9",
        "\u70ed\u7535",
        "\u6c34\u52a1")) {
      return "\u80fd\u6e90\u516c\u7528";
    }
    if (containsAnyKeyword(
        nameText,
        "\u73af\u5883",
        "\u73af\u4fdd",
        "\u751f\u6001",
        "\u6e05\u65b0",
        "\u6cbb\u7406")) {
      return "\u73af\u4fdd\u6cbb\u7406";
    }
    if (containsAnyKeyword(
        nameText,
        "\u6587\u65c5",
        "\u65c5\u6e38",
        "\u9152\u5e97",
        "\u4f20\u5a92",
        "\u5f71\u89c6",
        "\u6f14\u827a")) {
      return "\u6587\u65c5\u4f20\u5a92";
    }
    if (containsAnyKeyword(
        nameText,
        "\u7269\u6d41",
        "\u822a\u8fd0",
        "\u6e2f",
        "\u6e90\u6d77",
        "\u5feb\u9012",
        "\u673a\u573a")) {
      return "\u4ea4\u901a\u7269\u6d41";
    }
    if (containsAnyKeyword(
        nameText,
        "\u6c34\u6ce5",
        "\u5efa\u6750",
        "\u73bb\u7483",
        "\u5730\u4ea7",
        "\u7f6e\u4e1a",
        "\u5bb6\u5c45",
        "\u88c5\u9970")) {
      return "\u5efa\u6750\u5730\u4ea7";
    }
    if (containsAnyKeyword(
        nameText,
        "\u534a\u5bfc\u4f53",
        "\u82af",
        "\u5fae",
        "\u5149",
        "\u7535\u5b50",
        "\u901a\u4fe1",
        "\u8f6f\u4ef6",
        "\u4fe1\u606f",
        "\u7f51\u7edc",
        "\u6570\u636e",
        "\u667a\u80fd")) {
      return "\u7535\u5b50\u79d1\u6280";
    }
    if (containsAnyKeyword(
        nameText,
        "\u6c7d\u8f66",
        "\u7535\u6c60",
        "\u9502",
        "\u88c5\u5907",
        "\u5236\u9020",
        "\u673a\u68b0",
        "\u673a\u7535",
        "\u65b0\u6750")) {
      return "\u5148\u8fdb\u5236\u9020";
    }
    if (containsAnyKeyword(
        nameText,
        "\u519c\u4e1a",
        "\u7267",
        "\u6e14",
        "\u79cd\u4e1a",
        "\u9972\u6599")) {
      return "\u519c\u4e1a\u98df\u54c1";
    }

    String market = value(stock.getMarket()).trim().toLowerCase(Locale.ROOT);
    if (market.contains("\u79d1\u521b") || "star".equals(market)) {
      return "\u79d1\u6280\u6210\u957f";
    }
    if (market.contains("\u521b\u4e1a") || "chinext".equals(market)) {
      return "\u6210\u957f\u5236\u9020";
    }
    if (market.contains("\u5317\u4ea4") || "bse".equals(market)) {
      return "\u4e13\u7cbe\u7279\u65b0";
    }
    return "\u7efc\u5408\u884c\u4e1a";
  }

  private boolean containsAnyKeyword(String text, String... candidates) {
    if (text == null || text.isBlank()) {
      return false;
    }
    for (String candidate : candidates) {
      if (text.contains(candidate)) {
        return true;
      }
    }
    return false;
  }

  private void applyIndustryFallback(StockBasic stock) {
    if (stock == null || !isUnknownIndustry(stock.getIndustry())) {
      return;
    }
    stock.setIndustry(inferIndustry(stock));
  }

  private boolean isUnknownIndustry(String industry) {
    String normalized = value(industry).trim();
    return normalized.isEmpty()
        || normalized.contains("待分类")
        || normalized.contains("寰呭垎绫");
  }

  private String inferIndustry(StockBasic stock) {
    String nameText =
        (value(stock.getName()) + " " + value(stock.getCompanyFullName())).toLowerCase(Locale.ROOT);

    if (containsAny(nameText, "医药", "制药", "医疗", "生物", "药业", "医院")) {
      return "医疗健康";
    }
    if (containsAny(nameText, "白酒", "啤酒", "食品", "饮料", "乳业", "酒业", "调味", "中鲁")) {
      return "消费食品";
    }
    if (containsAny(nameText, "银行", "保险", "证券", "信托", "期货", "金控")) {
      return "金融服务";
    }
    if (containsAny(nameText, "电力", "能源", "燃气", "煤", "石油", "热电", "水务")) {
      return "能源公用";
    }
    if (containsAny(nameText, "环境", "环保", "生态", "清新", "治理")) {
      return "环保治理";
    }
    if (containsAny(nameText, "文旅", "旅游", "酒店", "传媒", "影视", "演艺")) {
      return "文旅传媒";
    }
    if (containsAny(nameText, "物流", "航运", "港", "源海", "快递", "机场")) {
      return "交通物流";
    }
    if (containsAny(nameText, "水泥", "建材", "玻璃", "地产", "置业", "家居", "装饰")) {
      return "建材地产";
    }
    if (containsAny(nameText, "半导体", "芯", "微", "光", "电子", "通信", "软件", "信息", "网络", "数据", "智能")) {
      return "电子科技";
    }
    if (containsAny(nameText, "汽车", "电池", "锂", "装备", "制造", "机械", "机电", "新材")) {
      return "先进制造";
    }
    if (containsAny(nameText, "农业", "牧", "渔", "种业", "饲料")) {
      return "农业食品";
    }

    String market = value(stock.getMarket()).trim().toLowerCase(Locale.ROOT);
    if (market.contains("科创") || "star".equals(market)) {
      return "科技成长";
    }
    if (market.contains("创业") || "chinext".equals(market)) {
      return "成长制造";
    }
    if (market.contains("北交") || "bse".equals(market)) {
      return "专精特新";
    }
    return "综合行业";
  }

  private boolean containsAny(String text, String... candidates) {
    if (text == null || text.isBlank()) {
      return false;
    }
    for (String candidate : candidates) {
      if (text.contains(candidate)) {
        return true;
      }
    }
    return false;
  }

  private boolean isBlank(String input) {
    return input == null || input.isBlank();
  }

  private String value(String input) {
    return input == null ? "" : input;
  }

  private double defaultNumber(Double value) {
    return value == null ? Double.NEGATIVE_INFINITY : value;
  }

  private <T> T readCacheValue(String key, Class<T> clazz) {
    if (!appDataProperties.isRealMode()) {
      return null;
    }
    try {
      Object cached = redisTemplate.opsForValue().get(key);
      return cached == null ? null : objectMapper.convertValue(cached, clazz);
    } catch (Exception exception) {
      log.warn("Redis cache read failed for key={}. Falling back to provider.", key, exception);
      return null;
    }
  }

  private List<StockBasic> readCacheList(String key) {
    if (!appDataProperties.isRealMode()) {
      return null;
    }
    try {
      Object cached = redisTemplate.opsForValue().get(key);
      if (cached == null) {
        return null;
      }
      return objectMapper.convertValue(cached, new TypeReference<List<StockBasic>>() {});
    } catch (Exception exception) {
      log.warn("Redis cache read failed for key={}. Falling back to provider.", key, exception);
      return null;
    }
  }

  private void writeCache(String key, Object value) {
    if (!appDataProperties.isRealMode()) {
      return;
    }
    try {
      redisTemplate.opsForValue().set(key, value, java.time.Duration.ofSeconds(300));
    } catch (Exception exception) {
      log.warn("Redis cache write failed for key={}. Keeping request available.", key, exception);
    }
  }
}
