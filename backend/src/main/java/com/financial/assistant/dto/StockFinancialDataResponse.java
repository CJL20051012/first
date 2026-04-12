package com.financial.assistant.dto;

import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class StockFinancialDataResponse extends StockFinancialTrendItem {

  public StockFinancialDataResponse(
      Integer year,
      double revenue,
      double netProfit,
      double grossMargin,
      double roe,
      double debtRatio,
      double operatingCashFlow,
      double yoyRevenue,
      double yoyNetProfit) {
    super(
        year,
        revenue,
        netProfit,
        grossMargin,
        roe,
        debtRatio,
        operatingCashFlow,
        yoyRevenue,
        yoyNetProfit);
  }
}
