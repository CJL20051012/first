package com.financial.assistant.service;

import com.financial.assistant.dto.SyncJobLogView;
import java.util.List;

public interface SyncJobLogService {

  Long recordStart(String taskName);

  void recordSuccess(Long id, String summary);

  void recordFailure(Long id, Exception exception);

  List<SyncJobLogView> getRecentLogs(int limit);
}
