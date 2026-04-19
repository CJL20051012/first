package com.financial.assistant.config;

import com.financial.assistant.service.MarketDataSyncService;
import com.financial.assistant.service.NewsService;
import com.financial.assistant.service.SyncJobLogService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@ConditionalOnProperty(name = "app.data.mode", havingValue = "real")
public class MarketDataScheduler {

  private final MarketDataSyncService marketDataSyncService;
  private final NewsService newsService;
  private final MarketDataSyncStatusTracker statusTracker;
  private final SyncJobLogService syncJobLogService;

  public MarketDataScheduler(
      MarketDataSyncService marketDataSyncService,
      NewsService newsService,
      MarketDataSyncStatusTracker statusTracker,
      SyncJobLogService syncJobLogService) {
    this.marketDataSyncService = marketDataSyncService;
    this.newsService = newsService;
    this.statusTracker = statusTracker;
    this.syncJobLogService = syncJobLogService;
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

  @Scheduled(cron = "#{@syncScheduleProperties.financialNewsCron}")
  public void syncFinancialNews() {
    runSafely("financial-news", "financial news", newsService::syncFinancialNews);
  }

  private void runSafely(String taskKey, String taskName, java.util.function.IntSupplier task) {
    Long jobLogId = null;
    try {
      statusTracker.markRunning(taskKey);
      jobLogId = syncJobLogService.recordStart(taskKey);
      int syncedCount = task.getAsInt();
      String summary = "synced=" + syncedCount;
      statusTracker.markSuccess(taskKey, summary);
      syncJobLogService.recordSuccess(jobLogId, summary);
    } catch (Exception exception) {
      statusTracker.markFailure(taskKey, exception);
      syncJobLogService.recordFailure(jobLogId, exception);
      log.error("Scheduled sync failed for {}", taskName, exception);
    }
  }
}
