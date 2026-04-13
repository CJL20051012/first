package com.financial.assistant.config;

import com.financial.assistant.service.MarketDataSyncService;
import com.financial.assistant.service.SyncJobLogService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@ConditionalOnProperty(name = "app.data.mode", havingValue = "real")
public class MarketDataStartupRunner implements ApplicationRunner {

  private final MarketDataSyncService marketDataSyncService;
  private final SyncScheduleProperties syncScheduleProperties;
  private final MarketDataSyncStatusTracker statusTracker;
  private final SyncJobLogService syncJobLogService;

  public MarketDataStartupRunner(
      MarketDataSyncService marketDataSyncService,
      SyncScheduleProperties syncScheduleProperties,
      MarketDataSyncStatusTracker statusTracker,
      SyncJobLogService syncJobLogService) {
    this.marketDataSyncService = marketDataSyncService;
    this.syncScheduleProperties = syncScheduleProperties;
    this.statusTracker = statusTracker;
    this.syncJobLogService = syncJobLogService;
  }

  @Override
  public void run(ApplicationArguments args) {
    if (!syncScheduleProperties.isStartupEnabled()) {
      return;
    }

    Long jobLogId = null;
    try {
      statusTracker.markRunning("warmup");
      jobLogId = syncJobLogService.recordStart("warmup");
      String summary = marketDataSyncService.warmUp();
      String finalSummary = summary == null ? "startup warmup completed" : summary;
      statusTracker.markSuccess("warmup", finalSummary);
      syncJobLogService.recordSuccess(jobLogId, finalSummary);
    } catch (Exception exception) {
      statusTracker.markFailure("warmup", exception);
      syncJobLogService.recordFailure(jobLogId, exception);
      log.error("Warmup sync failed", exception);
    }
  }
}
