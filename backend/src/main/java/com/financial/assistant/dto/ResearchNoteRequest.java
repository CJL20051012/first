package com.financial.assistant.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ResearchNoteRequest {

  @NotBlank(message = "股票代码不能为空")
  @Pattern(regexp = "^\\d{6}$", message = "股票代码必须是 6 位数字")
  private String stockCode;

  @Size(max = 255, message = "标签长度不能超过 255 个字符")
  private String tags;

  @Size(max = 2000, message = "备注长度不能超过 2000 个字符")
  private String note;

  @Size(max = 50, message = "研究状态长度不能超过 50 个字符")
  private String researchStatus;
}
