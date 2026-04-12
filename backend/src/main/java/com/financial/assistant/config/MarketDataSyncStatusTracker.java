package com.financial.assistant.config;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;

@Component
public class MarketDataSyncStatusTracker {

  private final Map<String, SyncStatus> statuses = new ConcurrentHashMap<>();

  public void markRunning(String taskName) {
    SyncStatus current = statuses.get(taskName);
    SyncStatus next = current == null ? new SyncStatus() : current.copy();
    next.setState("RUNNING");
    next.setLastStartedAt(LocalDateTime.now());
    next.setLastError("");
    statuses.put(taskName, next);
  }

  public void markSuccess(String taskName, String summary) {
    SyncStatus current = statuses.get(taskName);
    SyncStatus next = current == null ? new SyncStatus() : current.copy();
    next.setState("SUCCESS");
    next.setLastSucceededAt(LocalDateTime.now());
    next.setSummary(summary == null ? "" : summary);
    next.setLastError("");
    statuses.put(taskName, next);
  }

  public void markFailure(String taskName, Exception exception) {
    SyncStatus current = statuses.get(taskName);
    SyncStatus next = current == null ? new SyncStatus() : current.copy();
    next.setState("FAILED");
    next.setLastFailedAt(LocalDateTime.now());
    next.setLastError(exception == null ? "" : safeMessage(exception));
    statuses.put(taskName, next);
  }

  public Map<String, Object> snapshot() {
    Map<String, Object> details = new LinkedHashMap<>();
    for (String taskName : new String[] {"warmup", "stock-basics", "quotes", "financial-reports"}) {
      SyncStatus status = statuses.get(taskName);
      if (status != null) {
        details.put(taskName, status.toMap());
      }
    }
    return details;
  }

  private String safeMessage(Exception exception) {
    String message = exception.getMessage();
    if (message == null || message.isBlank()) {
      return exception.getClass().getSimpleName();
    }
    return message;
  }

  static class SyncStatus {

    private String state = "IDLE";
    private LocalDateTime lastStartedAt;
    private LocalDateTime lastSucceededAt;
    private LocalDateTime lastFailedAt;
    private String summary = "";
    private String lastError = "";

    SyncStatus copy() {
      SyncStatus copy = new SyncStatus();
      copy.state = state;
      copy.lastStartedAt = lastStartedAt;
      copy.lastSucceededAt = lastSucceededAt;
      copy.lastFailedAt = lastFailedAt;
      copy.summary = summary;
      copy.lastError = lastError;
      return copy;
    }

    Map<String, Object> toMap() {
      Map<String, Object> map = new LinkedHashMap<>();
      map.put("state", state);
      map.put("lastStartedAt", lastStartedAt);
      map.put("lastSucceededAt", lastSucceededAt);
      map.put("lastFailedAt", lastFailedAt);
      map.put("summary", summary);
      map.put("lastError", lastError);
      return map;
    }

    public void setState(String state) {
      this.state = state;
    }

    public void setLastStartedAt(LocalDateTime lastStartedAt) {
      this.lastStartedAt = lastStartedAt;
    }

    public void setLastSucceededAt(LocalDateTime lastSucceededAt) {
      this.lastSucceededAt = lastSucceededAt;
    }

    public void setLastFailedAt(LocalDateTime lastFailedAt) {
      this.lastFailedAt = lastFailedAt;
    }

    public void setSummary(String summary) {
      this.summary = summary;
    }

    public void setLastError(String lastError) {
      this.lastError = lastError;
    }
  }
}
