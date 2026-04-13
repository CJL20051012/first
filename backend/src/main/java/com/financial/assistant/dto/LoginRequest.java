package com.financial.assistant.dto;

import com.financial.assistant.common.AuthMessages;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class LoginRequest {

  @NotBlank(message = AuthMessages.USERNAME_REQUIRED)
  @Size(max = 50, message = AuthMessages.USERNAME_TOO_LONG)
  private String username;

  @NotBlank(message = AuthMessages.PASSWORD_REQUIRED)
  @Size(max = 100, message = AuthMessages.PASSWORD_TOO_LONG)
  private String password;
}
