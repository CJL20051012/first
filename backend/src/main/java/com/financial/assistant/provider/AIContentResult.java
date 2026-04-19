package com.financial.assistant.provider;

import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AIContentResult {

  private String content;

  private String provider;

  private String source;

  private boolean fallback;

  private LocalDateTime generatedAt;
}
