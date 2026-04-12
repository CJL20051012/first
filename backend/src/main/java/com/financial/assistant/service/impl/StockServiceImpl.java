package com.financial.assistant.service.impl;

import com.financial.assistant.common.BusinessException;
import com.financial.assistant.common.ErrorKeys;
import com.financial.assistant.dto.StockFinancialDataResponse;
import com.financial.assistant.dto.StockFinancialTrendItem;
import com.financial.assistant.entity.SearchHistory;
import com.financial.assistant.entity.StockBasic;
import com.financial.assistant.mapper.SearchHistoryMapper;
import com.financial.assistant.provider.StockDataProvider;
import com.financial.assistant.service.StockService;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class StockServiceImpl implements StockService {

  private final SearchHistoryMapper searchHistoryMapper;
  private final StockDataProvider stockDataProvider;

  @Override
  public List<StockBasic> getStockList() {
    return stockDataProvider.getStocks();
  }

  @Override
  public StockBasic getStockDetail(String code) {
    return stockDataProvider
        .findStockByCode(code)
        .orElseThrow(() -> new BusinessException(404, ErrorKeys.NOT_FOUND, "未找到该股票信息"));
  }

  @Override
  public StockFinancialDataResponse getFinancialData(String code, Integer year) {
    getStockDetail(code);
    return stockDataProvider
        .getFinancialData(code, year)
        .orElse(new StockFinancialDataResponse(year, 0, 0, 0, 0, 0, 0, 0, 0));
  }

  @Override
  public List<StockFinancialTrendItem> getFinancialTrend(String code) {
    getStockDetail(code);
    return stockDataProvider.getFinancialTrend(code);
  }

  @Override
  public List<StockBasic> searchStocks(String keyword, Long userId) {
    List<StockBasic> results =
        stockDataProvider.getStocks().stream()
            .filter(stock -> stock.getName().contains(keyword) || stock.getCode().contains(keyword))
            .limit(20)
            .toList();

    if (userId != null && keyword != null && !keyword.isBlank()) {
      SearchHistory history = new SearchHistory();
      history.setUserId(userId);
      history.setKeyword(keyword);
      if (!results.isEmpty()) {
        history.setStockCode(results.get(0).getCode());
        history.setStockName(results.get(0).getName());
      }
      history.setCreateTime(LocalDateTime.now());
      searchHistoryMapper.insert(history);
    }

    return results;
  }
}
