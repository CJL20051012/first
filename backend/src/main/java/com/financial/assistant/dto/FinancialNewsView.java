package com.financial.assistant.dto;

import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class FinancialNewsView {

  private Long id;

  private String title;

  private String summary;

  private String source;

  private LocalDateTime publishTime;

  private String url;
}
