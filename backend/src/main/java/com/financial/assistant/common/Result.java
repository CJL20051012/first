package com.financial.assistant.common;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class Result<T> {

  private int code;
  private String message;
  private String errorKey;
  private T data;

  public static <T> Result<T> success(T data) {
    return new Result<>(200, "success", null, data);
  }

  public static <T> Result<T> error(int code, String message) {
    return error(code, message, ErrorKeys.BUSINESS_ERROR);
  }

  public static <T> Result<T> error(int code, String message, String errorKey) {
    return new Result<>(code, message, errorKey, null);
  }
}
