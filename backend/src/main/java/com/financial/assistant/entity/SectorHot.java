package com.financial.assistant.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("t_sector_hot")
public class SectorHot {

  @TableId(type = IdType.AUTO)
  private Long id;

  private String sectorName;

  private Double changePercent;

  private Double turnoverAmount;

  private String leadingStock;

  private Integer stockCount;

  private LocalDate tradeDate;

  private LocalDateTime syncTime;
}
