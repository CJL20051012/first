package com.financial.assistant.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class SearchViewpointQuery {

  @Size(max = 50)
  private String keyword;

  @Size(max = 100)
  private String industry;

  @Size(max = 20)
  private String market;

  @Min(1)
  @Max(365)
  private Integer recentDays = 30;

  @Min(1)
  private Integer page = 1;

  @Min(1)
  @Max(50)
  private Integer size = 10;
}
