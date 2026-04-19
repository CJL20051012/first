package com.financial.assistant.dto;

import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class NotificationView {

  private Long id;

  private String type;

  private String title;

  private String content;

  private Boolean isRead;

  private LocalDateTime createTime;
}
