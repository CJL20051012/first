package com.financial.assistant.interceptor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.financial.assistant.util.JwtUtil;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.http.HttpServletResponse;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import javax.crypto.SecretKey;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class JwtInterceptorPropertyTest {

  private final JwtUtil jwtUtil = org.mockito.Mockito.mock(JwtUtil.class);
  private final JwtInterceptor interceptor = new JwtInterceptor(jwtUtil, new ObjectMapper());

  @Test
  void allowsAnonymousAccessForPublicStockEndpoint() throws Exception {
    MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/stock/search");
    MockHttpServletResponse response = new MockHttpServletResponse();

    boolean allowed = interceptor.preHandle(request, response, new Object());

    assertTrue(allowed);
    assertEquals(HttpServletResponse.SC_OK, response.getStatus());
    assertNull(request.getAttribute("userId"));
    verifyNoInteractions(jwtUtil);
  }

  @Test
  void allowsAnonymousAccessForPublicMarketEndpoint() throws Exception {
    MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/market/indices");
    MockHttpServletResponse response = new MockHttpServletResponse();

    boolean allowed = interceptor.preHandle(request, response, new Object());

    assertTrue(allowed);
    assertEquals(HttpServletResponse.SC_OK, response.getStatus());
    assertNull(request.getAttribute("userId"));
    verifyNoInteractions(jwtUtil);
  }

  @Test
  void allowsAnonymousAccessForPublicNewsEndpoint() throws Exception {
    MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/news/financial");
    MockHttpServletResponse response = new MockHttpServletResponse();

    boolean allowed = interceptor.preHandle(request, response, new Object());

    assertTrue(allowed);
    assertEquals(HttpServletResponse.SC_OK, response.getStatus());
    assertNull(request.getAttribute("userId"));
    verifyNoInteractions(jwtUtil);
  }

  @Test
  void rejectsAnonymousAccessForProtectedUserEndpoint() throws Exception {
    MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/user/favorites");
    MockHttpServletResponse response = new MockHttpServletResponse();

    boolean allowed = interceptor.preHandle(request, response, new Object());

    assertFalse(allowed);
    assertEquals(HttpServletResponse.SC_UNAUTHORIZED, response.getStatus());
  }

  @Test
  void keepsUserContextForPublicEndpointWhenBearerTokenExists() throws Exception {
    MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/stock/search");
    MockHttpServletResponse response = new MockHttpServletResponse();
    String token = "test-token";
    request.addHeader("Authorization", "Bearer " + token);

    Claims claims = buildClaims(7L, "smoke-user");
    when(jwtUtil.parseToken(token)).thenReturn(claims);

    boolean allowed = interceptor.preHandle(request, response, new Object());

    assertTrue(allowed);
    assertEquals(7L, request.getAttribute("userId"));
  }

  private Claims buildClaims(Long userId, String username) {
    SecretKey key =
        Keys.hmacShaKeyFor("jwt-secret-for-test-at-least-32-bytes".getBytes(StandardCharsets.UTF_8));
    String token =
        Jwts.builder()
            .subject(username)
            .claim("userId", userId)
            .issuedAt(new Date())
            .signWith(key)
            .compact();
    return Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
  }
}
