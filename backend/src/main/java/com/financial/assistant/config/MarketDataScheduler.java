package com.financial.assistant.config;

import com.financial.assistant.service.MarketDataSyncService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@ConditionalOnProperty(name = "app.data.mode", havingValue = "real")
public class MarketDataScheduler {

  private final MarketDataSyncService marketDataSyncService;
  private final MarketDataSyncStatusTracker statusTracker;

  public MarketDataScheduler(
      MarketDataSyncService marketDataSyncService, MarketDataSyncStatusTracker statusTracker) {
    this.marketDataSyncService = marketDataSyncService;
    this.statusTracker = statusTracker;
  }

  @Scheduled(cron = "#{@syncScheduleProperties.stockBasicsCron}")
  public void syncStockBasics() {
    runSafely("stock-basics", "stock basics", marketDataSyncService::syncStockBasics);
  }

  @Scheduled(cron = "#{@syncScheduleProperties.quoteCron}")
  public void syncQuotes() {
    runSafely("quotes", "quote snapshots", marketDataSyncService::syncWatchlistQuotes);
  }

  @Scheduled(cron = "#{@syncScheduleProperties.financialCron}")
  public void syncFinancialReports() {
    runSafely(
        "financial-reports",
        "financial reports",
        marketDataSyncService::syncWatchlistFinancialReports);
  }

  private void runSafely(String taskKey, String taskName, java.util.function.IntSupplier task) {
    try {
      statusTracker.markRunning(taskKey);
      int syncedCount = task.getAsInt();
      statusTracker.markSuccess(taskKey, "synced=" + syncedCount);
    } catch (Exception exception) {
      statusTracker.markFailure(taskKey, exception);
      log.error("Scheduled sync failed for {}", taskName, exception);
    }
  }
}
