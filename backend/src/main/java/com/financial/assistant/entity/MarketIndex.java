package com.financial.assistant.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("t_market_index")
public class MarketIndex {

  @TableId(type = IdType.AUTO)
  private Long id;

  private String code;

  private String name;

  private Double point;

  private Double changeAmount;

  private Double changePercent;

  private Double volume;

  private Double amount;

  private LocalDateTime updateTime;

  private LocalDateTime syncTime;
}
