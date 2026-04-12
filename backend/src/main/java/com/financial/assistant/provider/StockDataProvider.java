package com.financial.assistant.provider;

import com.financial.assistant.dto.StockFinancialDataResponse;
import com.financial.assistant.dto.StockFinancialTrendItem;
import com.financial.assistant.entity.StockBasic;
import java.util.List;
import java.util.Optional;

public interface StockDataProvider {

  List<StockBasic> getStocks();

  Optional<StockBasic> findStockByCode(String code);

  Optional<StockFinancialDataResponse> getFinancialData(String code, Integer year);

  List<StockFinancialTrendItem> getFinancialTrend(String code);
}
