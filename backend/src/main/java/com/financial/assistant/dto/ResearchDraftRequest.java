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
public class ResearchDraftRequest {

  @NotBlank(message = "标题不能为空")
  @Size(max = 200, message = "标题长度不能超过 200 个字符")
  private String title;

  @Pattern(regexp = "^$|^\\d{6}$", message = "股票代码必须是 6 位数字")
  @Size(max = 20, message = "股票代码长度不能超过 20 个字符")
  private String stockCode;

  @Size(max = 20000, message = "草稿内容长度不能超过 20000 个字符")
  private String content;

  @Size(max = 50, message = "草稿来源长度不能超过 50 个字符")
  private String source;
}
