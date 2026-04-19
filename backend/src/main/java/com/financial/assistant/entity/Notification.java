package com.financial.assistant.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("t_notification")
public class Notification {

  @TableId(type = IdType.AUTO)
  private Long id;

  @TableField("user_id")
  private Long userId;

  @TableField("type")
  private String type;

  @TableField("title")
  private String title;

  @TableField("content")
  private String content;

  @TableField("is_read")
  private Boolean isRead;

  @TableField("create_time")
  private LocalDateTime createTime;
}
