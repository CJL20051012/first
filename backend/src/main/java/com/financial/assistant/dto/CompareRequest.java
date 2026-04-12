package com.financial.assistant.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CompareRequest {

  @NotBlank(message = "股票代码 A 不能为空")
  @Pattern(regexp = "^\\d{6}$", message = "股票代码 A 必须为 6 位数字")
  private String codeA;

  @NotBlank(message = "股票代码 B 不能为空")
  @Pattern(regexp = "^\\d{6}$", message = "股票代码 B 必须为 6 位数字")
  private String codeB;
}
