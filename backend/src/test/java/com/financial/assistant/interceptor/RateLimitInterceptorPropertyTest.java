package com.financial.assistant.interceptor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.financial.assistant.config.LoginRateLimitProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class RateLimitInterceptorPropertyTest {

  @Mock private RedisTemplate<String, Object> redisTemplate;

  @Mock private ValueOperations<String, Object> valueOperations;

  private RateLimitInterceptor interceptor;

  @BeforeEach
  void setUp() {
    MockitoAnnotations.openMocks(this);
    when(redisTemplate.opsForValue()).thenReturn(valueOperations);
    LoginRateLimitProperties properties = new LoginRateLimitProperties();
    properties.setMaxFailCount(3);
    properties.setWindowSeconds(30L);
    interceptor = new RateLimitInterceptor(redisTemplate, new ObjectMapper(), properties);
  }

  @Test
  void blocksWhenFailCountReachesThreshold() throws Exception {
    MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/user/login");
    request.setRemoteAddr("127.0.0.1");
    MockHttpServletResponse response = new MockHttpServletResponse();
    when(valueOperations.get("login:fail:127.0.0.1")).thenReturn(3);

    boolean allowed = interceptor.preHandle(request, response, new Object());

    assertThat(allowed).isFalse();
    assertThat(response.getStatus()).isEqualTo(429);
    assertThat(response.getContentAsString()).contains("RATE_LIMITED");
  }

  @Test
  void allowsRequestsBelowThreshold() throws Exception {
    MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/user/login");
    request.setRemoteAddr("127.0.0.1");
    MockHttpServletResponse response = new MockHttpServletResponse();
    when(valueOperations.get("login:fail:127.0.0.1")).thenReturn(1);

    boolean allowed = interceptor.preHandle(request, response, new Object());

    assertThat(allowed).isTrue();
  }
}
