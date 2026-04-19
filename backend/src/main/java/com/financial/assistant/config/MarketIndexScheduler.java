package com.financial.assistant.config;

import com.financial.assistant.service.MarketService;
import com.financial.assistant.service.SyncJobLogService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.data.mode", havingValue = "real")
public class MarketIndexScheduler {

  private final MarketService marketService;
  private final MarketDataSyncStatusTracker statusTracker;
  private final SyncJobLogService syncJobLogService;

  @Scheduled(cron = "#{@syncScheduleProperties.marketIndexCron}")
  public void syncMarketIndices() {
    Long jobLogId = null;
    try {
      statusTracker.markRunning("market-indices");
      jobLogId = syncJobLogService.recordStart("market-indices");
      int syncedCount = marketService.syncMarketIndices();
      String summary = "synced=" + syncedCount;
      statusTracker.markSuccess("market-indices", summary);
      syncJobLogService.recordSuccess(jobLogId, summary);
    } catch (Exception exception) {
      statusTracker.markFailure("market-indices", exception);
      syncJobLogService.recordFailure(jobLogId, exception);
      log.error("Scheduled sync failed for market indices", exception);
    }
  }

  @Scheduled(cron = "#{@syncScheduleProperties.hotSectorCron}")
  public void syncHotSectors() {
    Long jobLogId = null;
    try {
      statusTracker.markRunning("hot-sectors");
      jobLogId = syncJobLogService.recordStart("hot-sectors");
      int syncedCount = marketService.syncHotSectors();
      String summary = "synced=" + syncedCount;
      statusTracker.markSuccess("hot-sectors", summary);
      syncJobLogService.recordSuccess(jobLogId, summary);
    } catch (Exception exception) {
      statusTracker.markFailure("hot-sectors", exception);
      syncJobLogService.recordFailure(jobLogId, exception);
      log.error("Scheduled sync failed for hot sectors", exception);
    }
  }
}
