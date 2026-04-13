package com.financial.assistant.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("t_report_snapshot")
public class ReportSnapshot {

  @TableId(type = IdType.AUTO)
  private Long id;

  private Long userId;

  private String stockCode;

  private String stockName;

  private Integer year;

  private String summary;

  private String companyProfile;

  private String financialHighlights;

  private String growthAnalysis;

  private String cashflowAnalysis;

  private String riskSignals;

  private String aiConclusion;

  private String reportMarkdown;

  private LocalDateTime createTime;

  private LocalDateTime updateTime;
}
