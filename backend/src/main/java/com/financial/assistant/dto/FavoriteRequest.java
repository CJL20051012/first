package com.financial.assistant.dto;

import com.financial.assistant.common.AuthMessages;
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

  @NotBlank(message = AuthMessages.STOCK_CODE_REQUIRED)
  @Pattern(regexp = "^\\d{6}$", message = AuthMessages.STOCK_CODE_INVALID)
  @Size(max = 20, message = AuthMessages.STOCK_CODE_TOO_LONG)
  private String stockCode;

  @NotBlank(message = AuthMessages.STOCK_NAME_REQUIRED)
  @Size(max = 100, message = AuthMessages.STOCK_NAME_TOO_LONG)
  private String stockName;
}
