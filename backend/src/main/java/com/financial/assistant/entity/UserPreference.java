package com.financial.assistant.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("t_user_preference")
public class UserPreference {

  @TableId(type = IdType.AUTO)
  private Long id;

  @TableField("user_id")
  private Long userId;

  @TableField("compact_mode")
  private Boolean compactMode;

  @TableField("chart_preference")
  private String chartPreference;

  @TableField("update_time")
  private LocalDateTime updateTime;
}
