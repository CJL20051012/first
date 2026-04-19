package com.financial.assistant.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CompareDataVO {

  private CompanyFinancialMetrics companyAData;

  private CompanyFinancialMetrics companyBData;

  private String benchmarkName;

  private CompanyFinancialMetrics benchmarkData;

  public CompareDataVO(CompanyFinancialMetrics companyAData, CompanyFinancialMetrics companyBData) {
    this.companyAData = companyAData;
    this.companyBData = companyBData;
  }
}
