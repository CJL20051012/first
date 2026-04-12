package com.financial.assistant.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class LoginRequest {

  @NotBlank(message = "用户名不能为空")
  @Size(max = 50, message = "用户名长度不能超过 50 个字符")
  private String username;

  @NotBlank(message = "密码不能为空")
  @Size(max = 100, message = "密码长度不能超过 100 个字符")
  private String password;
}
