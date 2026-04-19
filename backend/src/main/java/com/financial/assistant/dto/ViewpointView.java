package com.financial.assistant.dto;

import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ViewpointView {

  private String id;

  private String title;

  private String summary;

  private String tag;

  private String source;

  private String stockCode;

  private String to;

  private LocalDateTime publishedAt;
}
