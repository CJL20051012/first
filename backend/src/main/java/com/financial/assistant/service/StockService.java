package com.financial.assistant.service;

import com.financial.assistant.dto.PageResult;
import com.financial.assistant.dto.StockFinancialDataResponse;
import com.financial.assistant.dto.StockFinancialTrendItem;
import com.financial.assistant.dto.StockScreenerQuery;
import com.financial.assistant.dto.StockSearchQuery;
import com.financial.assistant.entity.StockBasic;
import java.util.List;

public interface StockService {

  List<StockBasic> getStockList();

  StockBasic getStockDetail(String code);

  StockFinancialDataResponse getFinancialData(String code, Integer year);

  List<StockFinancialTrendItem> getFinancialTrend(String code);

  List<StockBasic> searchStocks(String keyword, Long userId);

  PageResult<StockBasic> searchStocks(StockSearchQuery query, Long userId);

  PageResult<StockBasic> screenStocks(StockScreenerQuery query);
}
