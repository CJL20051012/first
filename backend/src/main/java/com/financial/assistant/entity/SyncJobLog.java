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
@TableName("t_sync_job_log")
public class SyncJobLog {

  @TableId(type = IdType.AUTO)
  private Long id;

  private String taskName;

  private String state;

  private String summary;

  private String errorMessage;

  private LocalDateTime startedAt;

  private LocalDateTime finishedAt;

  private LocalDateTime createTime;
}
