package com.financial.assistant.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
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
  @Pattern(regexp = "^\\d{6}$", message = "股票代码 A 必须是 6 位数字")
  private String codeA;

  @NotBlank(message = "股票代码 B 不能为空")
  @Pattern(regexp = "^\\d{6}$", message = "股票代码 B 必须是 6 位数字")
  private String codeB;

  @Min(value = 2000, message = "年份不能早于 2000")
  @Max(value = 2100, message = "年份不能晚于 2100")
  private Integer year;

  public CompareRequest(String codeA, String codeB) {
    this(codeA, codeB, null);
  }
}
