package com.financial.assistant.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class MembershipUpgradeView {

  private String orderNo;

  private String planCode;

  private String planTitle;

  private String paymentChannel;

  private BigDecimal amount;

  private String currency;

  private String status;

  private String message;

  private LocalDateTime expiresAt;
}
