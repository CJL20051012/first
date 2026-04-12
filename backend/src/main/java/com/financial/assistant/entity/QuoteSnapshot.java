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
@TableName("t_quote_snapshot")
public class QuoteSnapshot {

  @TableId(type = IdType.AUTO)
  private Long id;

  private String tsCode;

  private String code;

  private LocalDate tradeDate;

  private Double closePrice;

  private Double changePercent;

  private Double pe;

  private Double pb;

  private Double marketValue;

  private LocalDateTime syncTime;
}
