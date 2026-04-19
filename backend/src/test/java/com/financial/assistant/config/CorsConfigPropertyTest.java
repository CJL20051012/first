package com.financial.assistant.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.core.Ordered;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.filter.CorsFilter;

class CorsConfigPropertyTest {

  @Test
  void parsesMultipleOrigins() {
    CorsConfig corsConfig = new CorsConfig();
    ReflectionTestUtils.setField(
        corsConfig, "allowedOrigins", "http://localhost:5173, https://example.com");

    FilterRegistrationBean<CorsFilter> registrationBean = corsConfig.corsFilter();
    CorsFilter corsFilter = registrationBean.getFilter();
    Object source = ReflectionTestUtils.getField(corsFilter, "configSource");
    CorsConfiguration configuration =
        (CorsConfiguration)
            ReflectionTestUtils.invokeMethod(
                source,
                "getCorsConfiguration",
                new org.springframework.mock.web.MockHttpServletRequest("GET", "/api/test"));

    assertThat(configuration.getAllowedOrigins())
        .containsExactly("http://localhost:5173", "https://example.com");
    assertThat(registrationBean.getOrder()).isEqualTo(Ordered.HIGHEST_PRECEDENCE);
  }
}
