package com.financial.assistant.dto;

import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ReportSnapshotDetailView {

  private Long id;

  private String stockCode;

  private String stockName;

  private Integer year;

  private String summary;

  private ResearchReport report;

  private String reportMarkdown;

  private LocalDateTime createTime;
}
