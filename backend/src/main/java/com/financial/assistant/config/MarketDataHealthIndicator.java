package com.financial.assistant.config;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.financial.assistant.entity.FinancialReport;
import com.financial.assistant.entity.QuoteSnapshot;
import com.financial.assistant.entity.StockBasic;
import com.financial.assistant.mapper.FinancialReportMapper;
import com.financial.assistant.mapper.QuoteSnapshotMapper;
import com.financial.assistant.mapper.StockBasicMapper;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.stereotype.Component;

@Component
public class MarketDataHealthIndicator implements HealthIndicator {

  private final AppDataProperties appDataProperties;
  private final AkshareProperties akshareProperties;
  private final StockBasicMapper stockBasicMapper;
  private final FinancialReportMapper financialReportMapper;
  private final QuoteSnapshotMapper quoteSnapshotMapper;
  private final MarketDataSyncStatusTracker syncStatusTracker;

  public MarketDataHealthIndicator(
      AppDataProperties appDataProperties,
      AkshareProperties akshareProperties,
      StockBasicMapper stockBasicMapper,
      FinancialReportMapper financialReportMapper,
      QuoteSnapshotMapper quoteSnapshotMapper,
      MarketDataSyncStatusTracker syncStatusTracker) {
    this.appDataProperties = appDataProperties;
    this.akshareProperties = akshareProperties;
    this.stockBasicMapper = stockBasicMapper;
    this.financialReportMapper = financialReportMapper;
    this.quoteSnapshotMapper = quoteSnapshotMapper;
    this.syncStatusTracker = syncStatusTracker;
  }

  @Override
  public Health health() {
    Health.Builder builder = appDataProperties.isRealMode() ? Health.up() : Health.status("MOCK");
    builder
        .withDetail("mode", appDataProperties.getMode())
        .withDetail("watchlistSize", appDataProperties.getNormalizedWatchlist().size())
        .withDetail("dataSource", "akshare")
        .withDetail("pythonCommand", akshareProperties.getPythonCommand())
        .withDetail("stockCount", stockBasicMapper.selectCount(null))
        .withDetail("financialReportCount", financialReportMapper.selectCount(null))
        .withDetail("quoteSnapshotCount", quoteSnapshotMapper.selectCount(null))
        .withDetail("syncStatus", syncStatusTracker.snapshot());

    FinancialReport latestReport =
        financialReportMapper.selectOne(
            new LambdaQueryWrapper<FinancialReport>()
                .orderByDesc(FinancialReport::getSyncTime)
                .last("LIMIT 1"));
    QuoteSnapshot latestSnapshot =
        quoteSnapshotMapper.selectOne(
            new LambdaQueryWrapper<QuoteSnapshot>()
                .orderByDesc(QuoteSnapshot::getSyncTime)
                .last("LIMIT 1"));
    StockBasic latestStock =
        stockBasicMapper.selectOne(
            new LambdaQueryWrapper<StockBasic>().orderByDesc(StockBasic::getId).last("LIMIT 1"));

    if (latestStock != null) {
      builder.withDetail("latestStockCode", latestStock.getCode());
    }
    if (latestReport != null) {
      builder.withDetail("latestFinancialSyncTime", latestReport.getSyncTime());
    }
    if (latestSnapshot != null) {
      builder.withDetail("latestQuoteSyncTime", latestSnapshot.getSyncTime());
    }
    return builder.build();
  }
}
