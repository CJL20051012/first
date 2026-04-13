package com.financial.assistant.service.impl;

import com.financial.assistant.config.AppDataProperties;
import com.financial.assistant.config.MarketDataSyncStatusTracker;
import com.financial.assistant.dto.SystemSyncStatusResponse;
import com.financial.assistant.dto.SyncJobLogView;
import com.financial.assistant.mapper.FinancialReportMapper;
import com.financial.assistant.mapper.QuoteSnapshotMapper;
import com.financial.assistant.mapper.StockBasicMapper;
import com.financial.assistant.service.SyncJobLogService;
import com.financial.assistant.service.SystemStatusService;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class SystemStatusServiceImpl implements SystemStatusService {

  private final AppDataProperties appDataProperties;
  private final StockBasicMapper stockBasicMapper;
  private final FinancialReportMapper financialReportMapper;
  private final QuoteSnapshotMapper quoteSnapshotMapper;
  private final MarketDataSyncStatusTracker statusTracker;
  private final SyncJobLogService syncJobLogService;

  @Override
  public SystemSyncStatusResponse getSyncStatus() {
    long stockCount = stockBasicMapper.selectCount(null);
    long financialReportCount = financialReportMapper.selectCount(null);
    long quoteSnapshotCount = quoteSnapshotMapper.selectCount(null);
    Map<String, Object> syncStatus = statusTracker.snapshot();
    List<SyncJobLogView> recentLogs = syncJobLogService.getRecentLogs(20);

    return new SystemSyncStatusResponse(
        appDataProperties.getMode(),
        "akshare",
        appDataProperties.getNormalizedWatchlist().size(),
        stockCount,
        financialReportCount,
        quoteSnapshotCount,
        syncStatus,
        recentLogs,
        buildCoverage(stockCount, financialReportCount, quoteSnapshotCount),
        latestSuccess(recentLogs),
        latestFailureReason(recentLogs),
        buildWarnings(stockCount, financialReportCount, quoteSnapshotCount, recentLogs));
  }

  private Map<String, Object> buildCoverage(
      long stockCount, long financialReportCount, long quoteSnapshotCount) {
    Map<String, Object> coverage = new LinkedHashMap<>();
    coverage.put("stockBasics", stockCount);
    coverage.put("financialReports", financialReportCount);
    coverage.put("quoteSnapshots", quoteSnapshotCount);
    coverage.put(
        "financialReportsPerStock",
        stockCount == 0L ? 0D : Math.round((double) financialReportCount / stockCount * 10D) / 10D);
    coverage.put(
        "quoteSnapshotsPerStock",
        stockCount == 0L ? 0D : Math.round((double) quoteSnapshotCount / stockCount * 10D) / 10D);
    return coverage;
  }

  private LocalDateTime latestSuccess(List<SyncJobLogView> logs) {
    return logs.stream()
        .filter(log -> "SUCCESS".equalsIgnoreCase(log.getState()))
        .map(log -> log.getFinishedAt() == null ? log.getCreateTime() : log.getFinishedAt())
        .filter(time -> time != null)
        .findFirst()
        .orElse(null);
  }

  private String latestFailureReason(List<SyncJobLogView> logs) {
    return logs.stream()
        .filter(log -> "FAILED".equalsIgnoreCase(log.getState()))
        .map(SyncJobLogView::getErrorMessage)
        .filter(message -> message != null && !message.isBlank())
        .findFirst()
        .orElse("");
  }

  private List<String> buildWarnings(
      long stockCount, long financialReportCount, long quoteSnapshotCount, List<SyncJobLogView> logs) {
    java.util.ArrayList<String> warnings = new java.util.ArrayList<>();
    if (stockCount == 0L) {
      warnings.add("股票基础信息为空，搜索、选股和详情页会降级为空态。");
    }
    if (financialReportCount == 0L) {
      warnings.add("财报数据为空，报告生成和财务因子评分只能使用默认值。");
    }
    if (quoteSnapshotCount == 0L) {
      warnings.add("行情快照为空，涨跌幅与估值相关展示可能缺失。");
    }
    if (logs.stream().anyMatch(log -> "FAILED".equalsIgnoreCase(log.getState()))) {
      warnings.add("最近同步日志存在失败记录，请优先查看失败原因。");
    }
    return warnings;
  }
}
