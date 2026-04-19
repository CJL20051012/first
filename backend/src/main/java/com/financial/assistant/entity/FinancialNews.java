package com.financial.assistant.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("t_financial_news")
public class FinancialNews {

  @TableId(type = IdType.AUTO)
  private Long id;

  @TableField("title")
  private String title;

  @TableField("content")
  private String content;

  @TableField("source")
  private String source;

  @TableField("publish_time")
  private LocalDateTime publishTime;

  @TableField("url")
  private String url;

  @TableField("sync_time")
  private LocalDateTime syncTime;
}
