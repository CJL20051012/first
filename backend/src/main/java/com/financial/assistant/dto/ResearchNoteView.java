package com.financial.assistant.dto;

import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ResearchNoteView {

  private String stockCode;

  private String tags;

  private String note;

  private String researchStatus;

  private LocalDateTime createTime;

  private LocalDateTime updateTime;
}
