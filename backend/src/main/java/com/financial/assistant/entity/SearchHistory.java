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
@TableName("t_search_history")
public class SearchHistory {

  @TableId(type = IdType.AUTO)
  private Long id;

  private Long userId;

  private String keyword;

  private String stockCode;

  private String stockName;

  private LocalDateTime createTime;
}
