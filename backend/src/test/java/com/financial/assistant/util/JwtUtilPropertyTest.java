package com.financial.assistant.util;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class JwtUtilPropertyTest {

  private JwtUtil jwtUtil;

  @BeforeEach
  void setUp() {
    jwtUtil = new JwtUtil();
    ReflectionTestUtils.setField(
        jwtUtil, "secret", "test-secret-key-that-is-at-least-32-bytes-long!!");
    ReflectionTestUtils.setField(jwtUtil, "expiration", 86_400_000L);
  }

  @Test
  void generatedTokenCanBeValidated() {
    String token = jwtUtil.generateToken(1L, "alice");

    assertThat(jwtUtil.validateToken(token)).isTrue();
  }

  @Test
  void invalidTokenFailsValidation() {
    assertThat(jwtUtil.validateToken("not-a-jwt")).isFalse();
  }
}
