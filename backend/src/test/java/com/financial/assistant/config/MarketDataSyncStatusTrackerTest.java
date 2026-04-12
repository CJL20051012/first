package com.financial.assistant.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.junit.jupiter.api.Test;

class MarketDataSyncStatusTrackerTest {

  @Test
  void snapshotShouldContainSuccessSummaryAndFailureMessage() {
    MarketDataSyncStatusTracker tracker = new MarketDataSyncStatusTracker();

    tracker.markRunning("quotes");
    tracker.markSuccess("quotes", "synced=4");
    tracker.markFailure("financial-reports", new IllegalStateException("boom"));

    Map<String, Object> snapshot = tracker.snapshot();
    Map<?, ?> quoteStatus = (Map<?, ?>) snapshot.get("quotes");
    Map<?, ?> financialStatus = (Map<?, ?>) snapshot.get("financial-reports");

    assertEquals("SUCCESS", quoteStatus.get("state"));
    assertEquals("synced=4", quoteStatus.get("summary"));
    assertEquals("FAILED", financialStatus.get("state"));
    assertEquals("boom", financialStatus.get("lastError"));
    assertTrue(snapshot.containsKey("quotes"));
  }
}
