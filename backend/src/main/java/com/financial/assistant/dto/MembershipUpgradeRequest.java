package com.financial.assistant.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

@Data
public class MembershipUpgradeRequest {

  @NotBlank(message = "planCode不能为空")
  @Pattern(
      regexp = "^(pro_monthly|pro_quarterly|pro_yearly)$",
      message = "planCode仅支持 pro_monthly / pro_quarterly / pro_yearly")
  private String planCode;

  @Pattern(
      regexp = "^(alipay|wechat|bank)$",
      message = "paymentChannel仅支持 alipay / wechat / bank")
  private String paymentChannel;
}
