package com.financial.assistant.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("t_financial_report")
public class FinancialReport {

  @TableId(type = IdType.AUTO)
  private Long id;

  private String tsCode;

  private String code;

  private Integer year;

  private LocalDate reportDate;

  private LocalDate announcementDate;

  private Double revenue;

  private Double netProfit;

  private Double grossMargin;

  private Double roe;

  private Double debtRatio;

  private Double operatingCashFlow;

  private Double yoyRevenue;

  private Double yoyNetProfit;

  private LocalDateTime syncTime;
}
