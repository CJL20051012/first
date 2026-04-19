package com.financial.assistant.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class StockScreenerQuery {

  @Size(max = 50, message = "关键词长度不能超过 50 个字符")
  private String keyword;

  @Size(max = 100, message = "行业长度不能超过 100 个字符")
  private String industry;

  private Double minRoe;

  private Double maxDebtRatio;

  private Double minYoyRevenue;

  private Double minYoyNetProfit;

  private Double minFactorScore;

  private Double minPe;

  private Double maxPe;

  @Size(max = 20, message = "市场参数长度不能超过 20 个字符")
  private String market;

  @Pattern(
      regexp =
          "^(code|name|roe|debtRatio|yoyRevenue|yoyNetProfit|change|pe|factorScore|profitabilityScore|growthScore|solvencyScore|valuationScore|cashflowScore)?$",
      message = "不支持的排序字段")
  private String sortBy;

  @Pattern(regexp = "^(asc|desc)?$", message = "排序方向只能为 asc 或 desc")
  private String order;

  @Min(value = 1, message = "页码必须大于等于 1")
  private Integer page = 1;

  @Min(value = 1, message = "每页数量必须大于等于 1")
  @Max(value = 100, message = "每页数量不能超过 100")
  private Integer size = 20;
}
