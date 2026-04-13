package com.financial.assistant.service.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.financial.assistant.common.BusinessException;
import com.financial.assistant.common.ErrorKeys;
import com.financial.assistant.config.AppDataProperties;
import com.financial.assistant.dto.PageResult;
import com.financial.assistant.dto.StockFinancialDataResponse;
import com.financial.assistant.dto.StockFinancialTrendItem;
import com.financial.assistant.dto.StockScreenerQuery;
import com.financial.assistant.entity.SearchHistory;
import com.financial.assistant.entity.StockBasic;
import com.financial.assistant.mapper.SearchHistoryMapper;
import com.financial.assistant.provider.StockDataProvider;
import com.financial.assistant.service.StockService;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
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
  private final AppDataProperties appDataProperties;

  @Override
  public List<StockBasic> getStockList() {
    if (appDataProperties.isRealMode()) {
      List<StockBasic> cached = readCacheList(STOCK_LIST_CACHE_KEY);
      if (cached != null) {
        return cached;
      }
    }

    List<StockBasic> stocks = stockDataProvider.getStocks();
    writeCache(STOCK_LIST_CACHE_KEY, stocks);
    return stocks;
  }

  @Override
  public StockBasic getStockDetail(String code) {
    if (appDataProperties.isRealMode()) {
      StockBasic cached = readCacheValue(STOCK_DETAIL_CACHE_KEY_PREFIX + code, StockBasic.class);
      if (cached != null) {
        return cached;
      }
    }

    StockBasic stock =
        stockDataProvider
            .findStockByCode(code)
            .orElseThrow(() -> new BusinessException(404, ErrorKeys.NOT_FOUND, "未找到该股票信息"));
    writeCache(STOCK_DETAIL_CACHE_KEY_PREFIX + code, stock);
    return stock;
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
    return stockDataProvider.getFinancialTrend(code);
  }

  @Override
  @Transactional
  public List<StockBasic> searchStocks(String keyword, Long userId) {
    String normalizedKeyword = normalizeKeyword(keyword);
    if (normalizedKeyword.isBlank()) {
      return List.of();
    }

    List<StockBasic> results =
        getStockList().stream()
            .filter(stock -> matchesKeyword(stock, normalizedKeyword))
            .limit(20)
            .toList();

    if (userId != null) {
      SearchHistory history = new SearchHistory();
      history.setUserId(userId);
      history.setKeyword(keyword);
      if (!results.isEmpty()) {
        history.setStockCode(results.get(0).getCode());
        history.setStockName(results.get(0).getName());
      }
      history.setCreateTime(LocalDateTime.now());
      searchHistoryMapper.insert(history);
    }

    return results;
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
    return new PageResult<>(
        new ArrayList<>(screened.subList(fromIndex, toIndex)), screened.size(), page, size);
  }

  private boolean matchesKeyword(StockBasic stock, String keyword) {
    String name = stock.getName() == null ? "" : stock.getName().toLowerCase(Locale.ROOT);
    String code = stock.getCode() == null ? "" : stock.getCode().toLowerCase(Locale.ROOT);
    return name.contains(keyword) || code.contains(keyword);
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

  private StockBasic enrichWithLatestMetrics(StockBasic source) {
    StockBasic stock = objectMapper.convertValue(source, StockBasic.class);
    List<StockFinancialTrendItem> trend = stockDataProvider.getFinancialTrend(stock.getCode());
    if (!trend.isEmpty()) {
      StockFinancialTrendItem latest = trend.get(trend.size() - 1);
      stock.setRoe(latest.getRoe());
      stock.setDebtRatio(latest.getDebtRatio());
      stock.setYoyRevenue(latest.getYoyRevenue());
      stock.setYoyNetProfit(latest.getYoyNetProfit());
      enrichWithFactorScore(stock, latest);
    } else {
      enrichWithFactorScore(stock, null);
    }
    return stock;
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
