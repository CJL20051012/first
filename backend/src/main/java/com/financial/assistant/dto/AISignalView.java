package com.financial.assistant.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AISignalView {

  private String time;

  private String type;

  private String text;

  private String to;
}
