package com.financial.assistant.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SaveReportRequest {

  @NotBlank(message = "股票代码不能为空")
  @Pattern(regexp = "^\\d{6}$", message = "股票代码必须是 6 位数字")
  private String stockCode;

  @NotNull(message = "年份不能为空")
  @Min(value = 2000, message = "年份不能早于 2000")
  @Max(value = 2100, message = "年份不能晚于 2100")
  private Integer year;

  @Valid
  @NotNull(message = "报告内容不能为空")
  private ResearchReport report;
}
