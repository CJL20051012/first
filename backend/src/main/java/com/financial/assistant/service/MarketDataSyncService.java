package com.financial.assistant.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.financial.assistant.config.AppDataProperties;
import com.financial.assistant.config.SyncScheduleProperties;
import com.financial.assistant.entity.FinancialReport;
import com.financial.assistant.entity.QuoteSnapshot;
import com.financial.assistant.entity.StockBasic;
import com.financial.assistant.mapper.FinancialReportMapper;
import com.financial.assistant.mapper.QuoteSnapshotMapper;
import com.financial.assistant.mapper.StockBasicMapper;
import com.financial.assistant.provider.akshare.AkshareCliClient;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@ConditionalOnProperty(name = "app.data.mode", havingValue = "real")
public class MarketDataSyncService {

  private final AkshareCliClient akshareCliClient;
  private final StockBasicMapper stockBasicMapper;
  private final FinancialReportMapper financialReportMapper;
  private final QuoteSnapshotMapper quoteSnapshotMapper;
  private final AppDataProperties appDataProperties;
  private final SyncScheduleProperties syncScheduleProperties;

  public MarketDataSyncService(
      AkshareCliClient akshareCliClient,
      StockBasicMapper stockBasicMapper,
      FinancialReportMapper financialReportMapper,
      QuoteSnapshotMapper quoteSnapshotMapper,
      AppDataProperties appDataProperties,
      SyncScheduleProperties syncScheduleProperties) {
    this.akshareCliClient = akshareCliClient;
    this.stockBasicMapper = stockBasicMapper;
    this.financialReportMapper = financialReportMapper;
    this.quoteSnapshotMapper = quoteSnapshotMapper;
    this.appDataProperties = appDataProperties;
    this.syncScheduleProperties = syncScheduleProperties;
  }

  public void warmUp() {
    log.info("Starting real-data warmup sync");
    akshareCliClient.ensureConfigured();
    int stockCount = syncStockBasics();
    int financialCount = syncWatchlistFinancialReports();
    try {
      int quoteCount = syncWatchlistQuotes();
      log.info(
          "Warmup sync summary: stockBasics={}, financialReports={}, quoteSnapshots={}",
          stockCount,
          financialCount,
          quoteCount);
    } catch (RuntimeException exception) {
      log.warn("Quote warmup sync failed, keeping existing snapshots", exception);
    }
    log.info("Warmup sync completed");
  }

  public int syncStockBasics() {
    List<AkshareCliClient.StockBasicPayload> basics =
        akshareCliClient.fetchStockBasics(appDataProperties.getNormalizedWatchlist());

    for (AkshareCliClient.StockBasicPayload row : basics) {
      String code = row.code();
      StockBasic stock =
          stockBasicMapper.selectOne(
              new LambdaQueryWrapper<StockBasic>().eq(StockBasic::getCode, code).last("LIMIT 1"));
      if (stock == null) {
        stock = new StockBasic();
      }

      stock.setTsCode(row.tsCode());
      stock.setCode(code);
      stock.setName(row.name());
      stock.setCompanyFullName(isBlank(row.companyFullName()) ? row.name() : row.companyFullName());
      stock.setArea(defaultString(row.area()));
      stock.setCity(defaultString(row.city()));
      stock.setIndustry(defaultString(row.industry()));
      stock.setMarket(defaultString(row.market()));
      stock.setExchange(defaultString(row.exchange()));
      stock.setListingDate(defaultString(row.listingDate()));
      stock.setWebsite(defaultString(row.website()));

      if (stock.getId() == null) {
        stockBasicMapper.insert(stock);
      } else {
        stockBasicMapper.updateById(stock);
      }
    }
    log.info("Synced {} stock basics", basics.size());
    return basics.size();
  }

  public int syncWatchlistQuotes() {
    LocalDateTime syncTime = LocalDateTime.now();
    List<AkshareCliClient.QuotePayload> quotes =
        akshareCliClient.fetchQuotes(appDataProperties.getNormalizedWatchlist());
    int syncedCount = 0;

    for (AkshareCliClient.QuotePayload quote : quotes) {
      String code = quote.code();
      if (isBlank(quote.tradeDate())) {
        log.warn("Skip quote sync for {} because no latest trade date was returned", code);
        continue;
      }

      LocalDate tradeDate = LocalDate.parse(quote.tradeDate());
      QuoteSnapshot snapshot =
          quoteSnapshotMapper.selectOne(
              new LambdaQueryWrapper<QuoteSnapshot>()
                  .eq(QuoteSnapshot::getCode, code)
                  .eq(QuoteSnapshot::getTradeDate, tradeDate)
                  .last("LIMIT 1"));
      if (snapshot == null) {
        snapshot = new QuoteSnapshot();
      }

      snapshot.setTsCode(quote.tsCode());
      snapshot.setCode(code);
      snapshot.setTradeDate(tradeDate);
      snapshot.setClosePrice(quote.closePrice());
      snapshot.setChangePercent(scalePercent(quote.changePercent()));
      snapshot.setPe(quote.pe());
      snapshot.setPb(quote.pb());
      snapshot.setMarketValue(quote.marketValue());
      snapshot.setSyncTime(syncTime);

      if (snapshot.getId() == null) {
        quoteSnapshotMapper.insert(snapshot);
      } else {
        quoteSnapshotMapper.updateById(snapshot);
      }
      syncedCount++;
    }

    if (syncedCount == 0) {
      log.warn(
          "No quote snapshots were synced for watchlist {}. Existing snapshots will be kept.",
          appDataProperties.getNormalizedWatchlist());
    }
    log.info("Synced quote snapshots for {} watchlist stocks", syncedCount);
    return syncedCount;
  }

  public int syncWatchlistFinancialReports() {
    LocalDateTime syncTime = LocalDateTime.now();
    int syncedCount = 0;

    for (String code : appDataProperties.getNormalizedWatchlist()) {
      List<AkshareCliClient.FinancialPayload> reports =
          akshareCliClient.fetchFinancialReports(code, syncScheduleProperties.getFinancialYears());
      for (AkshareCliClient.FinancialPayload payload : reports) {
        FinancialReport report = toFinancialReport(payload);
        report.setSyncTime(syncTime);
        upsertFinancialReport(report);
        syncedCount++;
      }
    }
    log.info(
        "Synced financial reports for {} watchlist stocks",
        appDataProperties.getNormalizedWatchlist().size());
    return syncedCount;
  }

  private void upsertFinancialReport(FinancialReport report) {
    FinancialReport existing =
        financialReportMapper.selectOne(
            new LambdaQueryWrapper<FinancialReport>()
                .eq(FinancialReport::getCode, report.getCode())
                .eq(FinancialReport::getYear, report.getYear())
                .last("LIMIT 1"));
    if (existing == null) {
      financialReportMapper.insert(report);
      return;
    }
    report.setId(existing.getId());
    financialReportMapper.updateById(report);
  }

  private FinancialReport toFinancialReport(AkshareCliClient.FinancialPayload payload) {
    FinancialReport report = new FinancialReport();
    report.setTsCode(payload.tsCode());
    report.setCode(payload.code());
    report.setYear(payload.year());
    report.setReportDate(parseIsoDate(payload.reportDate()));
    report.setAnnouncementDate(parseIsoDate(payload.announcementDate()));
    report.setRevenue(payload.revenue());
    report.setNetProfit(payload.netProfit());
    report.setGrossMargin(payload.grossMargin());
    report.setRoe(payload.roe());
    report.setDebtRatio(payload.debtRatio());
    report.setOperatingCashFlow(payload.operatingCashFlow());
    report.setYoyRevenue(payload.yoyRevenue());
    report.setYoyNetProfit(payload.yoyNetProfit());
    return report;
  }

  private LocalDate parseIsoDate(String value) {
    if (isBlank(value)) {
      return null;
    }
    return LocalDate.parse(value);
  }

  private Double scalePercent(Double percentValue) {
    return percentValue == null ? null : percentValue / 100D;
  }

  private String defaultString(String value) {
    return value == null ? "" : value;
  }

  private boolean isBlank(String value) {
    return value == null || value.isBlank();
  }
}
