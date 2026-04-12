package com.financial.assistant.common;

import lombok.Getter;

@Getter
public class BusinessException extends RuntimeException {

  private final int code;
  private final String errorKey;

  public BusinessException(int code, String message) {
    this(code, ErrorKeys.BUSINESS_ERROR, message);
  }

  public BusinessException(int code, String errorKey, String message) {
    super(message);
    this.code = code;
    this.errorKey = errorKey;
  }
}
