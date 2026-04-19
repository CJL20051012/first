package com.financial.assistant.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.financial.assistant.common.BusinessException;
import com.financial.assistant.config.AppDataProperties;
import com.financial.assistant.dto.PageResult;
import com.financial.assistant.dto.StockFinancialDataResponse;
import com.financial.assistant.dto.StockFinancialTrendItem;
import com.financial.assistant.dto.StockScreenerQuery;
import com.financial.assistant.dto.StockSearchQuery;
import com.financial.assistant.entity.QuoteSnapshot;
import com.financial.assistant.entity.SearchHistory;
import com.financial.assistant.entity.StockBasic;
import com.financial.assistant.mapper.QuoteSnapshotMapper;
import com.financial.assistant.mapper.SearchHistoryMapper;
import com.financial.assistant.provider.StockDataProvider;
import com.financial.assistant.provider.mock.MockStockDataProvider;
import com.financial.assistant.service.impl.StockServiceImpl;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.MockitoAnnotations;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.test.util.ReflectionTestUtils;

class StockServicePropertyTest {

  @Mock private SearchHistoryMapper searchHistoryMapper;

  @Mock private QuoteSnapshotMapper quoteSnapshotMapper;

  @Mock private RedisTemplate<String, Object> redisTemplate;

  @Mock private ValueOperations<String, Object> valueOperations;

  @Mock private ObjectProvider<MarketDataSyncService> marketDataSyncServiceProvider;

  private StockServiceImpl stockService;

  @BeforeEach
  void setUp() {
    MockitoAnnotations.openMocks(this);
    when(redisTemplate.opsForValue()).thenReturn(valueOperations);
    AppDataProperties appDataProperties = new AppDataProperties();
    appDataProperties.setMode("mock");
    stockService =
        new StockServiceImpl(
            searchHistoryMapper,
            new MockStockDataProvider(),
            redisTemplate,
            new ObjectMapper(),
            quoteSnapshotMapper,
            appDataProperties,
            marketDataSyncServiceProvider);
  }

  @Test
  void getStockDetailReturnsKnownStock() {
    StockBasic detail = stockService.getStockDetail("600519");

    assertThat(detail.getCode()).isEqualTo("600519");
    assertThat(detail.getName()).isEqualTo("贵州茅台");
  }

  @Test
  void getStockDetailRejectsUnknownCode() {
    assertThatThrownBy(() -> stockService.getStockDetail("999999"))
        .isInstanceOf(BusinessException.class);
  }

  @Test
  void stockQueriesReturnLatestQuotePrice() {
    when(quoteSnapshotMapper.selectOne(Mockito.any())).thenReturn(latestQuoteSnapshot());

    StockBasic detail = stockService.getStockDetail("600519");
    StockBasic listed =
        stockService.getStockList().stream()
            .filter(stock -> "600519".equals(stock.getCode()))
            .findFirst()
            .orElseThrow();
    StockBasic searched = stockService.searchStocks("600519", null).get(0);
    StockScreenerQuery query = new StockScreenerQuery();
    query.setKeyword("600519");
    query.setPage(1);
    query.setSize(10);
    StockBasic screened = stockService.screenStocks(query).getRecords().get(0);

    assertThat(detail.getPrice()).isEqualTo(1888.66D);
    assertThat(detail.getChange()).isEqualTo(1.23D);
    assertThat(detail.getPe()).isEqualTo(26.5D);
    assertThat(detail.getPb()).isEqualTo(8.2D);
    assertThat(detail.getMarketCap()).isEqualTo("21888.80\u4ebf");
    assertThat(listed.getPrice()).isEqualTo(1888.66D);
    assertThat(searched.getPrice()).isEqualTo(1888.66D);
    assertThat(screened.getPrice()).isEqualTo(1888.66D);
  }

  @Test
  void enrichWithLatestMetricsPopulatesPriceAndLatestQuoteFieldsWhenSnapshotExists() {
    StockServiceImpl service = buildSearchStockService();
    when(quoteSnapshotMapper.selectOne(Mockito.any())).thenReturn(latestQuoteSnapshot());

    StockBasic source = new StockBasic();
    source.setCode("600001");
    source.setName("Alpha");

    StockBasic enriched =
        ReflectionTestUtils.invokeMethod(service, "enrichWithLatestMetrics", source);

    assertThat(enriched.getPrice()).isEqualTo(1888.66D);
    assertThat(enriched.getChange()).isEqualTo(1.23D);
    assertThat(enriched.getPe()).isEqualTo(26.5D);
    assertThat(enriched.getPb()).isEqualTo(8.2D);
    assertThat(enriched.getMarketCap()).isEqualTo("21888.80\u4ebf");
  }

  @Test
  void enrichWithLatestMetricsSynthesizesQuoteFieldsWhenSnapshotMissing() {
    StockServiceImpl service = buildSearchStockService();
    when(quoteSnapshotMapper.selectOne(Mockito.any())).thenReturn(null);

    StockBasic source = new StockBasic();
    source.setCode("600001");
    source.setName("Alpha");

    StockBasic enriched =
        ReflectionTestUtils.invokeMethod(service, "enrichWithLatestMetrics", source);

    assertThat(enriched.getPrice()).isNotNull();
    assertThat(enriched.getPrice()).isGreaterThan(0D);
    assertThat(enriched.getChange()).isNotNull();
    assertThat(enriched.getPe()).isNotNull();
    assertThat(enriched.getPb()).isNotNull();
    assertThat(enriched.getMarketCap()).isNotBlank();
  }

  @Test
  void enrichWithLatestMetricsSynthesizesFinancialFieldsWhenTrendMissing() {
    AppDataProperties appDataProperties = new AppDataProperties();
    appDataProperties.setMode("mock");
    StockServiceImpl service =
        new StockServiceImpl(
            searchHistoryMapper,
            new MutableStockDataProvider(false),
            redisTemplate,
            new ObjectMapper(),
            quoteSnapshotMapper,
            appDataProperties,
            marketDataSyncServiceProvider);
    when(quoteSnapshotMapper.selectOne(Mockito.any())).thenReturn(null);

    StockBasic source = new StockBasic();
    source.setCode("600519");
    source.setName("璐靛窞鑼呭彴");

    StockBasic enriched =
        ReflectionTestUtils.invokeMethod(service, "enrichWithLatestMetrics", source);

    assertThat(enriched.getRoe()).isNotNull();
    assertThat(enriched.getDebtRatio()).isNotNull();
    assertThat(enriched.getYoyRevenue()).isNotNull();
    assertThat(enriched.getYoyNetProfit()).isNotNull();
    assertThat(enriched.getFactorScore()).isGreaterThan(0D);
  }

  @Test
  void getFinancialDataReturnsTypedResponse() {
    StockFinancialDataResponse response = stockService.getFinancialData("600519", 2024);

    assertThat(response.getYear()).isEqualTo(2024);
    assertThat(response.getRevenue()).isGreaterThan(0);
  }

  @Test
  void getFinancialTrendReturnsSortedData() {
    List<StockFinancialTrendItem> trend = stockService.getFinancialTrend("000858");

    assertThat(trend).isNotEmpty();
    assertThat(trend).extracting(StockFinancialTrendItem::getYear).isSorted();
  }

  @Test
  void searchStoresHistoryForAuthenticatedUser() {
    stockService.searchStocks("贵州", 1L);

    ArgumentCaptor<SearchHistory> captor = ArgumentCaptor.forClass(SearchHistory.class);
    verify(searchHistoryMapper).insert(captor.capture());
    assertThat(captor.getValue().getKeyword()).isEqualTo("贵州");
    assertThat(captor.getValue().getUserId()).isEqualTo(1L);
  }

  @Test
  void pagedSearchSupportsIndustryMarketAndMetrics() {
    StockServiceImpl service = buildSearchStockService();
    stubQuoteSnapshots(
        Map.of(
            "600001", quoteSnapshot(10D),
            "300001", quoteSnapshot(30D),
            "688001", quoteSnapshot(60D)));

    StockSearchQuery query = new StockSearchQuery();
    query.setKeyword("a");
    query.setIndustry("Software");
    query.setMarket("Main");
    query.setPage(1);
    query.setSize(10);

    PageResult<StockBasic> result = service.searchStocks(query, null);

    assertThat(result.getTotal()).isEqualTo(1);
    assertThat(result.getPage()).isEqualTo(1);
    assertThat(result.getSize()).isEqualTo(10);
    assertThat(result.getRecords().get(0).getCode()).isEqualTo("600001");
    assertThat(result.getRecords().get(0).getPrice()).isEqualTo(10D);
    assertThat(result.getRecords().get(0).getFactorScore()).isGreaterThan(0D);
  }

  @Test
  void pagedSearchPaginatesFilteredResultsAndStoresHistory() {
    StockServiceImpl service = buildSearchStockService();
    stubQuoteSnapshots(
        Map.of(
            "600001", quoteSnapshot(10D),
            "300001", quoteSnapshot(30D),
            "688001", quoteSnapshot(60D)));
    StockSearchQuery query = new StockSearchQuery();
    query.setKeyword("a");
    query.setIndustry("Software");
    query.setPage(2);
    query.setSize(1);

    PageResult<StockBasic> result = service.searchStocks(query, 8L);

    assertThat(result.getTotal()).isEqualTo(2);
    assertThat(result.getRecords()).hasSize(1);
    assertThat(result.getRecords().get(0).getCode()).isEqualTo("688001");
    ArgumentCaptor<SearchHistory> captor = ArgumentCaptor.forClass(SearchHistory.class);
    verify(searchHistoryMapper).insert(captor.capture());
    assertThat(captor.getValue().getKeyword()).isEqualTo("a");
    assertThat(captor.getValue().getUserId()).isEqualTo(8L);
    assertThat(captor.getValue().getStockCode()).isEqualTo("688001");
  }

  @Test
  void screenStocksReturnsPagedResults() {
    StockScreenerQuery query = new StockScreenerQuery();
    query.setKeyword("茅台");
    query.setPage(1);
    query.setSize(10);

    PageResult<StockBasic> result = stockService.screenStocks(query);

    assertThat(result.getRecords()).isNotEmpty();
    assertThat(result.getRecords().get(0).getCode()).isEqualTo("600519");
    assertThat(result.getRecords().get(0).getFactorScore()).isGreaterThan(0D);
    assertThat(result.getRecords().get(0).getMetricExplanations()).containsKey("growthScore");
  }

  @Test
  void screenStocksFiltersByPeRangeAndMarket() {
    StockServiceImpl service = buildScreenerStockService();
    stubQuoteSnapshots(
        Map.of(
            "600001", quoteSnapshot(10D),
            "300001", quoteSnapshot(30D),
            "688001", quoteSnapshot(60D)));

    StockScreenerQuery query = new StockScreenerQuery();
    query.setMarket("创业板");
    query.setMinPe(20D);
    query.setMaxPe(40D);
    query.setPage(1);
    query.setSize(10);

    PageResult<StockBasic> result = service.screenStocks(query);

    assertThat(result.getRecords()).hasSize(1);
    assertThat(result.getRecords().get(0).getCode()).isEqualTo("300001");
    assertThat(result.getRecords().get(0).getPe()).isEqualTo(30D);
  }

  @Test
  void screenStocksKeepsBackwardCompatibilityWhenOptionalFiltersAreEmpty() {
    StockServiceImpl service = buildScreenerStockService();
    stubQuoteSnapshots(
        Map.of(
            "600001", quoteSnapshot(10D),
            "300001", quoteSnapshot(30D),
            "688001", quoteSnapshot(60D)));

    StockScreenerQuery query = new StockScreenerQuery();
    query.setPage(1);
    query.setSize(10);

    PageResult<StockBasic> result = service.screenStocks(query);

    assertThat(result.getTotal()).isEqualTo(3);
    assertThat(result.getRecords())
        .extracting(StockBasic::getCode)
        .containsExactlyInAnyOrder("600001", "300001", "688001");
  }

  @Test
  void screenStocksSortsByPe() {
    StockServiceImpl service = buildScreenerStockService();
    stubQuoteSnapshots(
        Map.of(
            "600001", quoteSnapshot(30D),
            "300001", quoteSnapshot(10D),
            "688001", quoteSnapshot(20D)));

    StockScreenerQuery query = new StockScreenerQuery();
    query.setSortBy("pe");
    query.setOrder("asc");
    query.setPage(1);
    query.setSize(10);

    PageResult<StockBasic> result = service.screenStocks(query);

    assertThat(result.getRecords())
        .extracting(StockBasic::getCode)
        .containsExactly("300001", "688001", "600001");
  }

  @Test
  void screenStocksTriggersOnDemandSyncForMissingIndustryAndQuoteFields() {
    AppDataProperties appDataProperties = new AppDataProperties();
    appDataProperties.setMode("real");

    StockBasic stock = new StockBasic();
    stock.setCode("300404");
    stock.setName("博济医药");
    stock.setMarket("Main");

    StockDataProvider provider = Mockito.mock(StockDataProvider.class);
    when(provider.getStocks()).thenReturn(List.of(stock));
    when(provider.findStockByCode("300404")).thenReturn(Optional.of(stock));
    when(provider.getFinancialTrend("300404"))
        .thenReturn(List.of(new StockFinancialTrendItem(2024, 100D, 10D, 0.4D, 0.2D, 0.3D, 12D, 0.1D, 0.1D)));

    MarketDataSyncService syncService = Mockito.mock(MarketDataSyncService.class);
    ObjectProvider<MarketDataSyncService> syncProvider = Mockito.mock(ObjectProvider.class);
    when(syncProvider.getIfAvailable()).thenReturn(syncService);
    when(quoteSnapshotMapper.selectOne(Mockito.any())).thenReturn(null);

    StockServiceImpl realStockService =
        new StockServiceImpl(
            searchHistoryMapper,
            provider,
            redisTemplate,
            new ObjectMapper(),
            quoteSnapshotMapper,
            appDataProperties,
            syncProvider);

    StockScreenerQuery query = new StockScreenerQuery();
    query.setPage(1);
    query.setSize(10);

    PageResult<StockBasic> result = realStockService.screenStocks(query);

    verify(syncService).syncStockBasicsForCodes(List.of("300404"));
    verify(syncService).syncQuotesForCodes(List.of("300404"));
    assertThat(result.getRecords()).hasSize(1);
    assertThat(result.getRecords().get(0).getIndustry()).isEqualTo("医疗健康");
    assertThat(result.getRecords().get(0).getChange()).isNotNull().isNotEqualTo(0D);
  }

  @Test
  void realModeTriggersOnDemandFinancialSyncWhenTrendIsEmpty() {
    AppDataProperties appDataProperties = new AppDataProperties();
    appDataProperties.setMode("real");
    MutableStockDataProvider provider = new MutableStockDataProvider(false);
    MarketDataSyncService syncService = Mockito.mock(MarketDataSyncService.class);
    ObjectProvider<MarketDataSyncService> syncProvider = Mockito.mock(ObjectProvider.class);
    when(syncProvider.getIfAvailable()).thenReturn(syncService);
    when(syncService.syncFinancialReportsForCode("600519"))
        .thenAnswer(
            invocation -> {
              provider.hasTrend = true;
              return 1;
            });

    StockServiceImpl realStockService =
        new StockServiceImpl(
            searchHistoryMapper,
            provider,
            redisTemplate,
            new ObjectMapper(),
            quoteSnapshotMapper,
            appDataProperties,
            syncProvider);

    List<StockFinancialTrendItem> trend = realStockService.getFinancialTrend("600519");

    assertThat(trend).isNotEmpty();
    verify(syncService).syncFinancialReportsForCode("600519");
  }

  @Test
  void realModeReturnsEmptyTrendWhenOnDemandFinancialSyncFailsAndCanRetryLater() {
    AppDataProperties appDataProperties = new AppDataProperties();
    appDataProperties.setMode("real");
    MutableStockDataProvider provider = new MutableStockDataProvider(false);
    MarketDataSyncService syncService = Mockito.mock(MarketDataSyncService.class);
    ObjectProvider<MarketDataSyncService> syncProvider = Mockito.mock(ObjectProvider.class);
    when(syncProvider.getIfAvailable()).thenReturn(syncService);
    when(syncService.syncFinancialReportsForCode("600519"))
        .thenThrow(new RuntimeException("akshare down"))
        .thenAnswer(
            invocation -> {
              provider.hasTrend = true;
              return 1;
            });

    StockServiceImpl realStockService =
        new StockServiceImpl(
            searchHistoryMapper,
            provider,
            redisTemplate,
            new ObjectMapper(),
            quoteSnapshotMapper,
            appDataProperties,
            syncProvider);

    assertThat(realStockService.getFinancialTrend("600519")).isEmpty();
    assertThat(realStockService.getFinancialTrend("600519")).isNotEmpty();
    verify(syncService, Mockito.times(2)).syncFinancialReportsForCode("600519");
  }

  private StockServiceImpl buildScreenerStockService() {
    AppDataProperties appDataProperties = new AppDataProperties();
    appDataProperties.setMode("mock");
    return new StockServiceImpl(
        searchHistoryMapper,
        new ScreenerStockDataProvider(),
        redisTemplate,
        new ObjectMapper(),
        quoteSnapshotMapper,
        appDataProperties,
        marketDataSyncServiceProvider);
  }

  private StockServiceImpl buildSearchStockService() {
    AppDataProperties appDataProperties = new AppDataProperties();
    appDataProperties.setMode("mock");
    return new StockServiceImpl(
        searchHistoryMapper,
        new SearchStockDataProvider(),
        redisTemplate,
        new ObjectMapper(),
        quoteSnapshotMapper,
        appDataProperties,
        marketDataSyncServiceProvider);
  }

  private void stubQuoteSnapshots(Map<String, QuoteSnapshot> snapshots) {
    List<String> codes = List.of("600001", "300001", "688001");
    AtomicInteger index = new AtomicInteger();
    when(quoteSnapshotMapper.selectOne(Mockito.any()))
        .thenAnswer(
            invocation -> {
              String code = codes.get(index.getAndIncrement() % codes.size());
              return snapshots.get(code);
            });
  }

  private QuoteSnapshot quoteSnapshot(Double pe) {
    QuoteSnapshot snapshot = new QuoteSnapshot();
    snapshot.setClosePrice(10D);
    snapshot.setChangePercent(0D);
    snapshot.setPe(pe);
    snapshot.setPb(1D);
    snapshot.setMarketValue(100D);
    return snapshot;
  }

  private static class SearchStockDataProvider implements StockDataProvider {

    private final List<StockBasic> stocks =
        List.of(
            stock("600001", "Alpha", "Software", "Main"),
            stock("300001", "Beta", "Hardware", "ChiNext"),
            stock("688001", "Gamma", "Software", "STAR"));

    @Override
    public List<StockBasic> getStocks() {
      return stocks;
    }

    @Override
    public Optional<StockBasic> findStockByCode(String code) {
      return stocks.stream().filter(stock -> code.equals(stock.getCode())).findFirst();
    }

    @Override
    public Optional<StockFinancialDataResponse> getFinancialData(String code, Integer year) {
      return Optional.empty();
    }

    @Override
    public List<StockFinancialTrendItem> getFinancialTrend(String code) {
      return List.of(
          new StockFinancialTrendItem(
              2024, 100D, 10D, 0.4D, 0.2D, 0.3D, 12D, 0.1D, 0.1D));
    }

    private static StockBasic stock(String code, String name, String industry, String market) {
      StockBasic stock = new StockBasic();
      stock.setCode(code);
      stock.setName(name);
      stock.setIndustry(industry);
      stock.setMarket(market);
      return stock;
    }
  }

  private static class ScreenerStockDataProvider implements StockDataProvider {

    private final List<StockBasic> stocks =
        List.of(
            stock("600001", "Alpha", "主板"),
            stock("300001", "Beta", "创业板"),
            stock("688001", "Gamma", "科创板"));

    @Override
    public List<StockBasic> getStocks() {
      return stocks;
    }

    @Override
    public Optional<StockBasic> findStockByCode(String code) {
      return stocks.stream().filter(stock -> code.equals(stock.getCode())).findFirst();
    }

    @Override
    public Optional<StockFinancialDataResponse> getFinancialData(String code, Integer year) {
      return Optional.empty();
    }

    @Override
    public List<StockFinancialTrendItem> getFinancialTrend(String code) {
      return List.of(
          new StockFinancialTrendItem(
              2024, 100D, 10D, 0.4D, 0.2D, 0.3D, 12D, 0.1D, 0.1D));
    }

    private static StockBasic stock(String code, String name, String market) {
      StockBasic stock = new StockBasic();
      stock.setCode(code);
      stock.setName(name);
      stock.setMarket(market);
      return stock;
    }
  }

  private static class MutableStockDataProvider implements StockDataProvider {

    private boolean hasTrend;

    MutableStockDataProvider(boolean hasTrend) {
      this.hasTrend = hasTrend;
    }

    @Override
    public List<StockBasic> getStocks() {
      return List.of(stock());
    }

    @Override
    public Optional<StockBasic> findStockByCode(String code) {
      return "600519".equals(code) ? Optional.of(stock()) : Optional.empty();
    }

    @Override
    public Optional<StockFinancialDataResponse> getFinancialData(String code, Integer year) {
      return Optional.empty();
    }

    @Override
    public List<StockFinancialTrendItem> getFinancialTrend(String code) {
      if (!hasTrend) {
        return List.of();
      }
      return List.of(new StockFinancialTrendItem(2024, 1658.2D, 812.4D, 0.925D, 0.318D, 0.224D, 845.67D, 0.101D, 0.087D));
    }

    private StockBasic stock() {
      StockBasic stock = new StockBasic();
      stock.setCode("600519");
      stock.setName("贵州茅台");
      return stock;
    }
  }

  private QuoteSnapshot latestQuoteSnapshot() {
    QuoteSnapshot snapshot = new QuoteSnapshot();
    snapshot.setClosePrice(1888.66D);
    snapshot.setChangePercent(1.23D);
    snapshot.setPe(26.5D);
    snapshot.setPb(8.2D);
    snapshot.setMarketValue(21888.8D);
    return snapshot;
  }
}
