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
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@ConditionalOnProperty(name = "app.data.mode", havingValue = "real")
public class MarketDataSyncService {

  private static final Pattern A_SHARE_CODE_PATTERN = Pattern.compile("^\\d{6}$");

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

  public String warmUp() {
    log.info("Starting real-data warmup sync");
    akshareCliClient.ensureConfigured();
    List<String> warnings = new ArrayList<>();
    int stockCount = 0;
    int financialCount = 0;
    int quoteCount = 0;

    try {
      stockCount = syncStockBasics();
    } catch (RuntimeException exception) {
      log.warn("Stock basics warmup sync failed, keeping existing records", exception);
      warnings.add("stock basics unavailable");
    }

    try {
      financialCount = syncWatchlistFinancialReports();
    } catch (RuntimeException exception) {
      log.warn("Financial warmup sync failed, keeping existing reports", exception);
      warnings.add("financial reports unavailable");
    }

    try {
      quoteCount = syncWatchlistQuotes();
    } catch (RuntimeException exception) {
      log.warn("Quote warmup sync failed, keeping existing snapshots", exception);
      warnings.add("quote snapshots unavailable");
    }

    String summary =
        String.format(
            "stockBasics=%d, financialReports=%d, quoteSnapshots=%d",
            stockCount, financialCount, quoteCount);
    if (!warnings.isEmpty()) {
      summary += ", warnings=" + String.join("; ", warnings);
    }
    log.info("Warmup sync summary: {}", summary);
    log.info("Warmup sync completed");
    return summary;
  }

  public int syncStockBasics() {
    return syncStockBasics(appDataProperties.getNormalizedWatchlist());
  }

  public int syncStockBasicsForCodes(List<String> codes) {
    return syncStockBasics(normalizeCodes(codes));
  }

  public int syncQuotesForCodes(List<String> codes) {
    return syncQuotes(normalizeCodes(codes));
  }

  public int syncWatchlistQuotes() {
    return syncQuotes(appDataProperties.getNormalizedWatchlist());
  }

  private int syncStockBasics(List<String> codes) {
    List<AkshareCliClient.StockBasicPayload> basics =
        akshareCliClient.fetchStockBasics(codes);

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

  private int syncQuotes(List<String> codes) {
    LocalDateTime syncTime = LocalDateTime.now();
    List<AkshareCliClient.QuotePayload> quotes = akshareCliClient.fetchQuotes(codes);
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
          "No quote snapshots were synced for codes {}. Existing snapshots will be kept.",
          codes);
    }
    log.info("Synced quote snapshots for {} stocks", syncedCount);
    return syncedCount;
  }

  public int syncWatchlistFinancialReports() {
    LocalDateTime syncTime = LocalDateTime.now();
    int syncedCount = 0;

    for (String code : appDataProperties.getNormalizedWatchlist()) {
      syncedCount += syncFinancialReportsForCode(code, syncTime);
    }
    log.info(
        "Synced financial reports for {} watchlist stocks",
        appDataProperties.getNormalizedWatchlist().size());
    return syncedCount;
  }

  public int syncFinancialReportsForCode(String code) {
    return syncFinancialReportsForCode(code, LocalDateTime.now());
  }

  private int syncFinancialReportsForCode(String code, LocalDateTime syncTime) {
    List<AkshareCliClient.FinancialPayload> reports =
        akshareCliClient.fetchFinancialReports(code, syncScheduleProperties.getFinancialYears());
    int syncedCount = 0;
    for (AkshareCliClient.FinancialPayload payload : reports) {
      FinancialReport report = toFinancialReport(payload);
      report.setSyncTime(syncTime);
      upsertFinancialReport(report);
      syncedCount++;
    }
    log.info("Synced {} financial report rows for {}", syncedCount, code);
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
    return percentValue;
  }

  private List<String> normalizeCodes(List<String> codes) {
    if (codes == null) {
      return List.of();
    }
    return codes.stream()
        .map(code -> code == null ? "" : code.trim())
        .filter(code -> A_SHARE_CODE_PATTERN.matcher(code).matches())
        .distinct()
        .toList();
  }

  private String defaultString(String value) {
    return value == null ? "" : value;
  }

  private boolean isBlank(String value) {
    return value == null || value.isBlank();
  }
}
