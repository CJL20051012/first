package com.financial.assistant.config;

import com.financial.assistant.service.MarketDataSyncService;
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

  public MarketDataStartupRunner(
      MarketDataSyncService marketDataSyncService,
      SyncScheduleProperties syncScheduleProperties,
      MarketDataSyncStatusTracker statusTracker) {
    this.marketDataSyncService = marketDataSyncService;
    this.syncScheduleProperties = syncScheduleProperties;
    this.statusTracker = statusTracker;
  }

  @Override
  public void run(ApplicationArguments args) {
    if (!syncScheduleProperties.isStartupEnabled()) {
      return;
    }

    try {
      statusTracker.markRunning("warmup");
      marketDataSyncService.warmUp();
      statusTracker.markSuccess("warmup", "startup warmup completed");
    } catch (Exception exception) {
      statusTracker.markFailure("warmup", exception);
      log.error("Warmup sync failed", exception);
    }
  }
}
