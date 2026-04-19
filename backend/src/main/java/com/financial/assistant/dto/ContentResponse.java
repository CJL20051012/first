package com.financial.assistant.dto;

import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ContentResponse {

  private String content;

  private String provider;

  private String source;

  private boolean fallback;

  private LocalDateTime generatedAt;

  public ContentResponse(String content) {
    this(content, null, null, false, null);
  }
}
