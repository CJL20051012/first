package com.financial.assistant.dto;

import java.time.LocalDate;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SectorHotView {

  private String sectorName;

  private Double changePercent;

  private Double turnoverAmount;

  private String leadingStock;

  private Integer stockCount;

  private LocalDate tradeDate;
}
