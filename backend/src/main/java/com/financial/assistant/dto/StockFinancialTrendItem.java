package com.financial.assistant.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class StockFinancialTrendItem {

  private Integer year;
  private double revenue;
  private double netProfit;
  private double grossMargin;
  private double roe;
  private double debtRatio;
  private double operatingCashFlow;
  private double yoyRevenue;
  private double yoyNetProfit;
}
