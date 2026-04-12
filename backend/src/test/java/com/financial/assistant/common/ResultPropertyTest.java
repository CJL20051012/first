package com.financial.assistant.common;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;

class ResultPropertyTest {

  @Test
  void successResultContainsExpectedFields() {
    Result<String> result = Result.success("ok");

    assertThat(result.getCode()).isEqualTo(200);
    assertThat(result.getMessage()).isEqualTo("success");
    assertThat(result.getErrorKey()).isNull();
    assertThat(result.getData()).isEqualTo("ok");
  }

  @Test
  void errorResultContainsErrorKey() {
    Result<Void> result = Result.error(401, "未授权", ErrorKeys.UNAUTHORIZED);

    assertThat(result.getCode()).isEqualTo(401);
    assertThat(result.getMessage()).isEqualTo("未授权");
    assertThat(result.getErrorKey()).isEqualTo(ErrorKeys.UNAUTHORIZED);
    assertThat(result.getData()).isNull();
  }

  @Test
  void businessExceptionIsTranslatedToStableErrorEnvelope() {
    GlobalExceptionHandler handler = new GlobalExceptionHandler();

    ResponseEntity<Result<?>> response =
        handler.handleBusinessException(new BusinessException(404, ErrorKeys.NOT_FOUND, "未找到资源"));

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    assertThat(response.getBody()).isNotNull();
    assertThat(response.getBody().getErrorKey()).isEqualTo(ErrorKeys.NOT_FOUND);
    assertThat(response.getBody().getMessage()).isEqualTo("未找到资源");
  }

  @Test
  void validationExceptionUsesValidationErrorKey() {
    GlobalExceptionHandler handler = new GlobalExceptionHandler();
    MethodArgumentNotValidException exception = mock(MethodArgumentNotValidException.class);

    when(exception.getBindingResult())
        .thenReturn(
            new org.springframework.validation.BeanPropertyBindingResult(new Object(), "request"));

    ResponseEntity<Result<?>> response = handler.handleValidationException(exception);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    assertThat(response.getBody()).isNotNull();
    assertThat(response.getBody().getErrorKey()).isEqualTo(ErrorKeys.VALIDATION_ERROR);
  }
}
