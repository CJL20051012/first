package com.financial.assistant.dto;

import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SearchHistoryView {

  private String stockCode;

  private String stockName;

  private String keyword;

  private LocalDateTime createTime;
}
