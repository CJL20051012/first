package com.financial.assistant.dto;

import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SyncJobLogView {

  private String taskName;

  private String state;

  private String summary;

  private String errorMessage;

  private LocalDateTime startedAt;

  private LocalDateTime finishedAt;

  private LocalDateTime createTime;
}
