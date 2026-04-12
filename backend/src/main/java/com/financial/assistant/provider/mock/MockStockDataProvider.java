package com.financial.assistant.provider.mock;

import com.financial.assistant.dto.StockFinancialDataResponse;
import com.financial.assistant.dto.StockFinancialTrendItem;
import com.financial.assistant.entity.StockBasic;
import com.financial.assistant.provider.StockDataProvider;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

@Component
@Primary
@ConditionalOnProperty(name = "app.data.mode", havingValue = "mock", matchIfMissing = true)
public class MockStockDataProvider implements StockDataProvider {

  private static final List<StockBasic> MOCK_STOCKS =
      List.of(
          new StockBasic(1L, "600519", "贵州茅台", "白酒", "2001-08-27", "22000亿"),
          new StockBasic(2L, "000858", "五粮液", "白酒", "1998-04-27", "6500亿"),
          new StockBasic(3L, "000333", "美的集团", "家电", "2013-09-18", "5200亿"),
          new StockBasic(4L, "601318", "中国平安", "保险", "2007-03-01", "8500亿"),
          new StockBasic(5L, "600036", "招商银行", "银行", "2002-04-09", "9800亿"));

  private static final Map<String, Map<Integer, StockFinancialDataResponse>> FINANCIAL_DATA =
      new LinkedHashMap<>();

  static {
    Map<Integer, StockFinancialDataResponse> maotai = new LinkedHashMap<>();
    maotai.put(
        2019, createFinancialData(2019, 854.3, 412.1, 0.913, 0.272, 0.251, 413.85, 0.162, 0.171));
    maotai.put(
        2020, createFinancialData(2020, 979.9, 467.0, 0.916, 0.276, 0.248, 498.23, 0.101, 0.113));
    maotai.put(
        2021, createFinancialData(2021, 1094.6, 524.6, 0.917, 0.285, 0.242, 556.71, 0.118, 0.123));
    maotai.put(
        2022, createFinancialData(2022, 1275.5, 627.2, 0.920, 0.298, 0.235, 612.34, 0.165, 0.172));
    maotai.put(
        2023, createFinancialData(2023, 1505.6, 747.3, 0.922, 0.312, 0.228, 723.45, 0.180, 0.191));
    maotai.put(
        2024, createFinancialData(2024, 1658.2, 812.4, 0.925, 0.318, 0.224, 845.67, 0.101, 0.087));
    FINANCIAL_DATA.put("600519", maotai);

    Map<Integer, StockFinancialDataResponse> wuliangye = new LinkedHashMap<>();
    wuliangye.put(
        2019, createFinancialData(2019, 501.2, 174.8, 0.744, 0.192, 0.352, 162.43, 0.112, 0.128));
    wuliangye.put(
        2020, createFinancialData(2020, 573.2, 199.6, 0.751, 0.205, 0.345, 188.27, 0.142, 0.155));
    wuliangye.put(
        2021, createFinancialData(2021, 662.1, 237.0, 0.762, 0.218, 0.338, 214.38, 0.152, 0.168));
    wuliangye.put(
        2022, createFinancialData(2022, 739.7, 266.9, 0.771, 0.232, 0.325, 241.12, 0.118, 0.125));
    wuliangye.put(
        2023, createFinancialData(2023, 832.7, 302.1, 0.778, 0.245, 0.312, 278.64, 0.125, 0.138));
    wuliangye.put(
        2024, createFinancialData(2024, 901.5, 326.4, 0.781, 0.251, 0.305, 301.58, 0.083, 0.080));
    FINANCIAL_DATA.put("000858", wuliangye);
  }

  @Override
  public List<StockBasic> getStocks() {
    return MOCK_STOCKS;
  }

  @Override
  public Optional<StockBasic> findStockByCode(String code) {
    return MOCK_STOCKS.stream().filter(stock -> stock.getCode().equals(code)).findFirst();
  }

  @Override
  public Optional<StockFinancialDataResponse> getFinancialData(String code, Integer year) {
    return Optional.ofNullable(FINANCIAL_DATA.getOrDefault(code, Map.of()).get(year))
        .map(MockStockDataProvider::copyFinancialData);
  }

  @Override
  public List<StockFinancialTrendItem> getFinancialTrend(String code) {
    return FINANCIAL_DATA.getOrDefault(code, Map.of()).values().stream()
        .map(MockStockDataProvider::copyTrendItem)
        .map(item -> (StockFinancialTrendItem) item)
        .toList();
  }

  private static StockFinancialDataResponse createFinancialData(
      Integer year,
      double revenue,
      double netProfit,
      double grossMargin,
      double roe,
      double debtRatio,
      double operatingCashFlow,
      double yoyRevenue,
      double yoyNetProfit) {
    return new StockFinancialDataResponse(
        year,
        revenue,
        netProfit,
        grossMargin,
        roe,
        debtRatio,
        operatingCashFlow,
        yoyRevenue,
        yoyNetProfit);
  }

  private static StockFinancialTrendItem copyTrendItem(StockFinancialTrendItem item) {
    return new StockFinancialTrendItem(
        item.getYear(),
        item.getRevenue(),
        item.getNetProfit(),
        item.getGrossMargin(),
        item.getRoe(),
        item.getDebtRatio(),
        item.getOperatingCashFlow(),
        item.getYoyRevenue(),
        item.getYoyNetProfit());
  }

  private static StockFinancialDataResponse copyFinancialData(StockFinancialDataResponse item) {
    return new StockFinancialDataResponse(
        item.getYear(),
        item.getRevenue(),
        item.getNetProfit(),
        item.getGrossMargin(),
        item.getRoe(),
        item.getDebtRatio(),
        item.getOperatingCashFlow(),
        item.getYoyRevenue(),
        item.getYoyNetProfit());
  }
}
