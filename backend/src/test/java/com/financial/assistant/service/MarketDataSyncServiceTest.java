package com.financial.assistant.service;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.financial.assistant.config.AppDataProperties;
import com.financial.assistant.config.SyncScheduleProperties;
import com.financial.assistant.entity.QuoteSnapshot;
import com.financial.assistant.mapper.FinancialReportMapper;
import com.financial.assistant.mapper.QuoteSnapshotMapper;
import com.financial.assistant.mapper.StockBasicMapper;
import com.financial.assistant.provider.akshare.AkshareCliClient;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class MarketDataSyncServiceTest {

  @Mock private AkshareCliClient akshareCliClient;

  @Mock private StockBasicMapper stockBasicMapper;

  @Mock private FinancialReportMapper financialReportMapper;

  @Mock private QuoteSnapshotMapper quoteSnapshotMapper;

  @InjectMocks private MarketDataSyncService marketDataSyncService;

  @Test
  void syncWatchlistQuotesShouldSkipRowsWithoutTradeDate() {
    AppDataProperties appDataProperties = new AppDataProperties();
    appDataProperties.setMode("real");
    appDataProperties.setWatchlist(List.of("600519", "000858"));

    SyncScheduleProperties syncScheduleProperties = new SyncScheduleProperties();

    marketDataSyncService =
        new MarketDataSyncService(
            akshareCliClient,
            stockBasicMapper,
            financialReportMapper,
            quoteSnapshotMapper,
            appDataProperties,
            syncScheduleProperties);

    when(akshareCliClient.fetchQuotes(List.of("600519", "000858")))
        .thenReturn(
            List.of(
                new AkshareCliClient.QuotePayload(
                    "600519", "600519.SH", "2026-04-11", 1500D, 2.5D, null, null, 18800D),
                new AkshareCliClient.QuotePayload(
                    "000858", "000858.SZ", "", 120D, 1.2D, null, null, 3200D)));
    when(quoteSnapshotMapper.selectOne(any())).thenReturn(null);

    marketDataSyncService.syncWatchlistQuotes();

    ArgumentCaptor<QuoteSnapshot> snapshotCaptor = ArgumentCaptor.forClass(QuoteSnapshot.class);
    verify(quoteSnapshotMapper).insert(snapshotCaptor.capture());
    verify(quoteSnapshotMapper, never()).updateById(any());

    QuoteSnapshot snapshot = snapshotCaptor.getValue();
    org.junit.jupiter.api.Assertions.assertEquals("600519", snapshot.getCode());
    org.junit.jupiter.api.Assertions.assertEquals("600519.SH", snapshot.getTsCode());
    org.junit.jupiter.api.Assertions.assertEquals(1500D, snapshot.getClosePrice());
    org.junit.jupiter.api.Assertions.assertEquals(0.025D, snapshot.getChangePercent());
  }
}
