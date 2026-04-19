package com.financial.assistant.dto;

import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class FavoriteView {

  private String stockCode;

  private String stockName;

  private String industry;

  private Double price;

  private Double change;

  private String marketCap;

  private String tags;

  private String note;

  private String researchStatus;

  private LocalDateTime createTime;
}
