package com.financial.assistant.provider.real;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.financial.assistant.config.AppDataProperties;
import com.financial.assistant.dto.StockFinancialDataResponse;
import com.financial.assistant.dto.StockFinancialTrendItem;
import com.financial.assistant.entity.FinancialReport;
import com.financial.assistant.entity.QuoteSnapshot;
import com.financial.assistant.entity.StockBasic;
import com.financial.assistant.mapper.FinancialReportMapper;
import com.financial.assistant.mapper.QuoteSnapshotMapper;
import com.financial.assistant.mapper.StockBasicMapper;
import com.financial.assistant.provider.StockDataProvider;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "app.data.mode", havingValue = "real")
public class DatabaseStockDataProvider implements StockDataProvider {

  private static final DecimalFormat DECIMAL_FORMAT = new DecimalFormat("0.##");

  private final StockBasicMapper stockBasicMapper;
  private final FinancialReportMapper financialReportMapper;
  private final QuoteSnapshotMapper quoteSnapshotMapper;
  private final AppDataProperties appDataProperties;

  public DatabaseStockDataProvider(
      StockBasicMapper stockBasicMapper,
      FinancialReportMapper financialReportMapper,
      QuoteSnapshotMapper quoteSnapshotMapper,
      AppDataProperties appDataProperties) {
    this.stockBasicMapper = stockBasicMapper;
    this.financialReportMapper = financialReportMapper;
    this.quoteSnapshotMapper = quoteSnapshotMapper;
    this.appDataProperties = appDataProperties;
  }

  @Override
  public List<StockBasic> getStocks() {
    List<StockBasic> stocks =
        new ArrayList<>(
            stockBasicMapper.selectList(
                new LambdaQueryWrapper<StockBasic>().orderByAsc(StockBasic::getCode)));
    Map<String, QuoteSnapshot> latestSnapshots = getLatestSnapshotMap();
    stocks.forEach(stock -> applySnapshot(stock, latestSnapshots.get(stock.getCode())));
    stocks.sort(stockComparator());
    return stocks;
  }

  @Override
  public Optional<StockBasic> findStockByCode(String code) {
    StockBasic stock =
        stockBasicMapper.selectOne(
            new LambdaQueryWrapper<StockBasic>().eq(StockBasic::getCode, code).last("LIMIT 1"));
    if (stock == null) {
      return Optional.empty();
    }

    applySnapshot(stock, findLatestSnapshot(code).orElse(null));
    return Optional.of(stock);
  }

  @Override
  public Optional<StockFinancialDataResponse> getFinancialData(String code, Integer year) {
    FinancialReport report =
        financialReportMapper.selectOne(
            new LambdaQueryWrapper<FinancialReport>()
                .eq(FinancialReport::getCode, code)
                .eq(FinancialReport::getYear, year)
                .last("LIMIT 1"));
    return Optional.ofNullable(report).map(this::toFinancialResponse);
  }

  @Override
  public List<StockFinancialTrendItem> getFinancialTrend(String code) {
    return financialReportMapper.selectList(
            new LambdaQueryWrapper<FinancialReport>()
                .eq(FinancialReport::getCode, code)
                .orderByAsc(FinancialReport::getYear))
        .stream()
        .map(this::toFinancialResponse)
        .map(
            item ->
                new StockFinancialTrendItem(
                    item.getYear(),
                    item.getRevenue(),
                    item.getNetProfit(),
                    item.getGrossMargin(),
                    item.getRoe(),
                    item.getDebtRatio(),
                    item.getOperatingCashFlow(),
                    item.getYoyRevenue(),
                    item.getYoyNetProfit()))
        .toList();
  }

  private Map<String, QuoteSnapshot> getLatestSnapshotMap() {
    List<QuoteSnapshot> snapshots =
        quoteSnapshotMapper.selectList(
            new LambdaQueryWrapper<QuoteSnapshot>()
                .orderByDesc(QuoteSnapshot::getTradeDate)
                .orderByDesc(QuoteSnapshot::getSyncTime));
    Map<String, QuoteSnapshot> result = new LinkedHashMap<>();
    for (QuoteSnapshot snapshot : snapshots) {
      result.putIfAbsent(snapshot.getCode(), snapshot);
    }
    return result;
  }

  private Optional<QuoteSnapshot> findLatestSnapshot(String code) {
    QuoteSnapshot snapshot =
        quoteSnapshotMapper.selectOne(
            new LambdaQueryWrapper<QuoteSnapshot>()
                .eq(QuoteSnapshot::getCode, code)
                .orderByDesc(QuoteSnapshot::getTradeDate)
                .orderByDesc(QuoteSnapshot::getSyncTime)
                .last("LIMIT 1"));
    return Optional.ofNullable(snapshot);
  }

  private void applySnapshot(StockBasic stock, QuoteSnapshot snapshot) {
    if (snapshot == null) {
      stock.setChange(0D);
      stock.setPe(null);
      stock.setPb(null);
      stock.setMarketCap("--");
      return;
    }

    stock.setChange(snapshot.getChangePercent());
    stock.setPe(snapshot.getPe());
    stock.setPb(snapshot.getPb());
    stock.setMarketCap(formatMarketCap(snapshot.getMarketValue()));
  }

  private Comparator<StockBasic> stockComparator() {
    List<String> watchlist = appDataProperties.getNormalizedWatchlist();
    Map<String, Integer> order = new LinkedHashMap<>();
    for (int index = 0; index < watchlist.size(); index++) {
      order.put(watchlist.get(index), index);
    }

    return Comparator.<StockBasic>comparingInt(
            stock -> order.getOrDefault(stock.getCode(), Integer.MAX_VALUE))
        .thenComparing(StockBasic::getCode);
  }

  private StockFinancialDataResponse toFinancialResponse(FinancialReport report) {
    return new StockFinancialDataResponse(
        report.getYear(),
        defaultNumber(report.getRevenue()),
        defaultNumber(report.getNetProfit()),
        defaultNumber(report.getGrossMargin()),
        defaultNumber(report.getRoe()),
        defaultNumber(report.getDebtRatio()),
        defaultNumber(report.getOperatingCashFlow()),
        defaultNumber(report.getYoyRevenue()),
        defaultNumber(report.getYoyNetProfit()));
  }

  private String formatMarketCap(Double marketValue) {
    if (marketValue == null || marketValue <= 0) {
      return "--";
    }
    if (marketValue >= 10000D) {
      return DECIMAL_FORMAT.format(marketValue / 10000D) + "万亿";
    }
    return DECIMAL_FORMAT.format(marketValue) + "亿元";
  }

  private double defaultNumber(Double value) {
    return value == null ? 0D : value;
  }
}
