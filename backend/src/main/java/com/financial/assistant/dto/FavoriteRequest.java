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
public class FavoriteRequest {

  @NotBlank(message = "股票代码不能为空")
  @Pattern(regexp = "^\\d{6}$", message = "股票代码必须为 6 位数字")
  @Size(max = 20, message = "股票代码长度不能超过 20 个字符")
  private String stockCode;

  @NotBlank(message = "股票名称不能为空")
  @Size(max = 100, message = "股票名称长度不能超过 100 个字符")
  private String stockName;
}
