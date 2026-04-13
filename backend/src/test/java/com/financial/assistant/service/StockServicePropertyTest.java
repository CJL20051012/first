package com.financial.assistant.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.financial.assistant.common.BusinessException;
import com.financial.assistant.config.AppDataProperties;
import com.financial.assistant.dto.PageResult;
import com.financial.assistant.dto.StockFinancialDataResponse;
import com.financial.assistant.dto.StockFinancialTrendItem;
import com.financial.assistant.dto.StockScreenerQuery;
import com.financial.assistant.entity.SearchHistory;
import com.financial.assistant.entity.StockBasic;
import com.financial.assistant.mapper.SearchHistoryMapper;
import com.financial.assistant.provider.mock.MockStockDataProvider;
import com.financial.assistant.service.impl.StockServiceImpl;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.data.redis.core.RedisTemplate;

class StockServicePropertyTest {

  @Mock private SearchHistoryMapper searchHistoryMapper;

  @Mock private RedisTemplate<String, Object> redisTemplate;

  private StockServiceImpl stockService;

  @BeforeEach
  void setUp() {
    MockitoAnnotations.openMocks(this);
    AppDataProperties appDataProperties = new AppDataProperties();
    appDataProperties.setMode("mock");
    stockService =
        new StockServiceImpl(
            searchHistoryMapper,
            new MockStockDataProvider(),
            redisTemplate,
            new ObjectMapper(),
            appDataProperties);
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
}
