package com.financial.assistant.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.financial.assistant.dto.SyncJobLogView;
import com.financial.assistant.entity.SyncJobLog;
import com.financial.assistant.mapper.SyncJobLogMapper;
import com.financial.assistant.service.SyncJobLogService;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class SyncJobLogServiceImpl implements SyncJobLogService {

  private final SyncJobLogMapper syncJobLogMapper;

  @Override
  public Long recordStart(String taskName) {
    SyncJobLog log = new SyncJobLog();
    log.setTaskName(taskName);
    log.setState("RUNNING");
    log.setStartedAt(LocalDateTime.now());
    log.setCreateTime(LocalDateTime.now());
    syncJobLogMapper.insert(log);
    return log.getId();
  }

  @Override
  public void recordSuccess(Long id, String summary) {
    if (id == null) {
      return;
    }
    SyncJobLog log = new SyncJobLog();
    log.setId(id);
    log.setState("SUCCESS");
    log.setSummary(summary == null ? "" : summary);
    log.setFinishedAt(LocalDateTime.now());
    syncJobLogMapper.updateById(log);
  }

  @Override
  public void recordFailure(Long id, Exception exception) {
    if (id == null) {
      return;
    }
    SyncJobLog log = new SyncJobLog();
    log.setId(id);
    log.setState("FAILED");
    log.setErrorMessage(exception == null ? "" : safeMessage(exception));
    log.setFinishedAt(LocalDateTime.now());
    syncJobLogMapper.updateById(log);
  }

  @Override
  public List<SyncJobLogView> getRecentLogs(int limit) {
    int normalizedLimit = Math.max(1, limit);
    return syncJobLogMapper.selectList(
            new LambdaQueryWrapper<SyncJobLog>()
                .orderByDesc(SyncJobLog::getCreateTime)
                .last("LIMIT " + normalizedLimit))
        .stream()
        .map(
            item ->
                new SyncJobLogView(
                    item.getTaskName(),
                    item.getState(),
                    item.getSummary(),
                    item.getErrorMessage(),
                    item.getStartedAt(),
                    item.getFinishedAt(),
                    item.getCreateTime()))
        .toList();
  }

  private String safeMessage(Exception exception) {
    String message = exception.getMessage();
    if (message == null || message.isBlank()) {
      return exception.getClass().getSimpleName();
    }
    return message;
  }
}
