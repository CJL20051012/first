package com.financial.assistant.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class StockSearchQuery {

  @Size(max = 50)
  private String keyword;

  @Size(max = 100)
  private String industry;

  @Size(max = 20)
  private String market;

  @Min(1)
  private Integer page = 1;

  @Min(1)
  @Max(100)
  private Integer size = 20;
}
