package com.financial.assistant.common;

import jakarta.validation.ConstraintViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

  @ExceptionHandler(MethodArgumentNotValidException.class)
  public ResponseEntity<Result<?>> handleValidationException(
      MethodArgumentNotValidException exception) {
    String message =
        exception.getBindingResult().getFieldErrors().stream()
            .map(error -> error.getField() + ": " + error.getDefaultMessage())
            .findFirst()
            .orElse("请求参数校验失败");
    return ResponseEntity.status(HttpStatus.BAD_REQUEST)
        .body(Result.error(HttpStatus.BAD_REQUEST.value(), message, ErrorKeys.VALIDATION_ERROR));
  }

  @ExceptionHandler(ConstraintViolationException.class)
  public ResponseEntity<Result<?>> handleConstraintViolationException(
      ConstraintViolationException exception) {
    String message =
        exception.getConstraintViolations().stream()
            .map(violation -> violation.getMessage())
            .findFirst()
            .orElse("请求参数校验失败");
    return ResponseEntity.status(HttpStatus.BAD_REQUEST)
        .body(Result.error(HttpStatus.BAD_REQUEST.value(), message, ErrorKeys.VALIDATION_ERROR));
  }

  @ExceptionHandler(HttpMessageNotReadableException.class)
  public ResponseEntity<Result<?>> handleHttpMessageNotReadable(
      HttpMessageNotReadableException exception) {
    return ResponseEntity.status(HttpStatus.BAD_REQUEST)
        .body(Result.error(HttpStatus.BAD_REQUEST.value(), "请求体格式错误", ErrorKeys.VALIDATION_ERROR));
  }

  @ExceptionHandler(BusinessException.class)
  public ResponseEntity<Result<?>> handleBusinessException(BusinessException exception) {
    return ResponseEntity.status(exception.getCode())
        .body(Result.error(exception.getCode(), exception.getMessage(), exception.getErrorKey()));
  }

  @ExceptionHandler(Exception.class)
  public ResponseEntity<Result<?>> handleException(Exception exception) {
    return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
        .body(
            Result.error(
                HttpStatus.INTERNAL_SERVER_ERROR.value(), "服务器内部错误", ErrorKeys.INTERNAL_ERROR));
  }
}
