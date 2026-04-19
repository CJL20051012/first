package com.financial.assistant.dto;

import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class MarketIndexView {

  private String code;

  private String name;

  private Double point;

  private Double changeAmount;

  private Double changePercent;

  private LocalDateTime updateTime;
}
