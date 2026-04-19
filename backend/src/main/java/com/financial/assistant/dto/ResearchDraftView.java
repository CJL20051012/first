package com.financial.assistant.dto;

import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ResearchDraftView {

  private Long id;

  private String title;

  private String stockCode;

  private String content;

  private String source;

  private String status;

  private LocalDateTime createTime;

  private LocalDateTime updateTime;
}
