package com.financial.assistant.service;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.financial.assistant.config.AppDataProperties;
import com.financial.assistant.config.SyncScheduleProperties;
import com.financial.assistant.entity.FinancialReport;
import com.financial.assistant.entity.QuoteSnapshot;
import com.financial.assistant.entity.StockBasic;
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
    org.junit.jupiter.api.Assertions.assertEquals(2.5D, snapshot.getChangePercent());
  }

  @Test
  void syncStockBasicsForCodesShouldOnlyUpsertRequestedCodes() {
    marketDataSyncService = buildService(List.of("600519"));
    when(akshareCliClient.fetchStockBasics(List.of("300404", "688205")))
        .thenReturn(
            List.of(
                new AkshareCliClient.StockBasicPayload(
                    "300404",
                    "博济医药",
                    "博济医药股份有限公司",
                    "医药生物",
                    "创业板",
                    "SZSE",
                    "2015-04-24",
                    "https://example.com/300404",
                    "广东",
                    "广州",
                    "300404.SZ"),
                new AkshareCliClient.StockBasicPayload(
                    "688205",
                    "德科立",
                    "德科立股份有限公司",
                    "电子",
                    "科创板",
                    "SSE",
                    "2022-08-09",
                    "https://example.com/688205",
                    "江苏",
                    "无锡",
                    "688205.SH")));
    when(stockBasicMapper.selectOne(any())).thenReturn(null);

    int syncedCount = marketDataSyncService.syncStockBasicsForCodes(List.of("300404", "688205"));

    org.junit.jupiter.api.Assertions.assertEquals(2, syncedCount);
    ArgumentCaptor<StockBasic> stockCaptor = ArgumentCaptor.forClass(StockBasic.class);
    verify(stockBasicMapper, org.mockito.Mockito.times(2)).insert(stockCaptor.capture());
    org.junit.jupiter.api.Assertions.assertEquals("300404", stockCaptor.getAllValues().get(0).getCode());
    org.junit.jupiter.api.Assertions.assertEquals("医药生物", stockCaptor.getAllValues().get(0).getIndustry());
    org.junit.jupiter.api.Assertions.assertEquals("688205", stockCaptor.getAllValues().get(1).getCode());
    org.junit.jupiter.api.Assertions.assertEquals("电子", stockCaptor.getAllValues().get(1).getIndustry());
  }

  @Test
  void syncFinancialReportsForCodeShouldFetchAndUpsertSingleStockReports() {
    marketDataSyncService = buildService(List.of("600519"));
    when(akshareCliClient.fetchFinancialReports("600519", 6))
        .thenReturn(
            List.of(
                new AkshareCliClient.FinancialPayload(
                    "600519",
                    "600519.SH",
                    2023,
                    "2023-12-31",
                    "2024-03-30",
                    1505.6D,
                    747.3D,
                    0.922D,
                    0.312D,
                    0.228D,
                    723.45D,
                    0.180D,
                    0.191D),
                new AkshareCliClient.FinancialPayload(
                    "600519",
                    "600519.SH",
                    2024,
                    "2024-12-31",
                    "2025-03-30",
                    1658.2D,
                    812.4D,
                    0.925D,
                    0.318D,
                    0.224D,
                    845.67D,
                    0.101D,
                    0.087D)));
    when(financialReportMapper.selectOne(any())).thenReturn(null);

    int syncedCount = marketDataSyncService.syncFinancialReportsForCode("600519");

    org.junit.jupiter.api.Assertions.assertEquals(2, syncedCount);
    ArgumentCaptor<FinancialReport> reportCaptor = ArgumentCaptor.forClass(FinancialReport.class);
    verify(financialReportMapper, org.mockito.Mockito.times(2)).insert(reportCaptor.capture());
    org.junit.jupiter.api.Assertions.assertEquals("600519", reportCaptor.getAllValues().get(0).getCode());
    org.junit.jupiter.api.Assertions.assertEquals(2023, reportCaptor.getAllValues().get(0).getYear());
    org.junit.jupiter.api.Assertions.assertNotNull(reportCaptor.getAllValues().get(0).getSyncTime());
  }

  private MarketDataSyncService buildService(List<String> watchlist) {
    AppDataProperties appDataProperties = new AppDataProperties();
    appDataProperties.setMode("real");
    appDataProperties.setWatchlist(watchlist);
    SyncScheduleProperties syncScheduleProperties = new SyncScheduleProperties();
    return new MarketDataSyncService(
        akshareCliClient,
        stockBasicMapper,
        financialReportMapper,
        quoteSnapshotMapper,
        appDataProperties,
        syncScheduleProperties);
  }
}
