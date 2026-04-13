package com.financial.assistant.dto;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SystemSyncStatusResponse {

  private String mode;

  private String dataSource;

  private int watchlistSize;

  private long stockCount;

  private long financialReportCount;

  private long quoteSnapshotCount;

  private Map<String, Object> syncStatus;

  private List<SyncJobLogView> recentLogs;

  private Map<String, Object> dataCoverage;

  private LocalDateTime latestSuccessfulSyncAt;

  private String latestFailureReason;

  private List<String> dataQualityWarnings;
}
