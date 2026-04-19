package com.financial.assistant.interceptor;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.financial.assistant.common.AuthMessages;
import com.financial.assistant.common.ErrorKeys;
import com.financial.assistant.common.Result;
import com.financial.assistant.util.JwtUtil;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.MalformedJwtException;
import io.jsonwebtoken.security.SignatureException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Slf4j
@Component
@RequiredArgsConstructor
public class JwtInterceptor implements HandlerInterceptor {

  private static final String BEARER_PREFIX = "Bearer ";

  private final JwtUtil jwtUtil;
  private final ObjectMapper objectMapper;

  @Override
  public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
      throws Exception {
    if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
      return true;
    }

    boolean publicEndpoint = isPublicEndpoint(request);
    String authHeader = request.getHeader("Authorization");
    if (authHeader == null || authHeader.isBlank()) {
      if (publicEndpoint) {
        return true;
      }
      log.warn("JWT validation failed: missing-token path={}", request.getRequestURI());
      writeErrorResponse(response, AuthMessages.MISSING_TOKEN);
      return false;
    }

    if (!authHeader.startsWith(BEARER_PREFIX)) {
      log.warn("JWT validation failed: invalid-format path={}", request.getRequestURI());
      writeErrorResponse(response, AuthMessages.INVALID_TOKEN_FORMAT);
      return false;
    }

    String token = authHeader.substring(BEARER_PREFIX.length());
    try {
      Claims claims = jwtUtil.parseToken(token);
      request.setAttribute("userId", claims.get("userId", Long.class));
      return true;
    } catch (ExpiredJwtException exception) {
      log.warn("JWT validation failed: expired path={}", request.getRequestURI());
      writeErrorResponse(response, AuthMessages.TOKEN_EXPIRED);
      return false;
    } catch (MalformedJwtException | SignatureException exception) {
      log.warn("JWT validation failed: malformed path={}", request.getRequestURI());
      writeErrorResponse(response, AuthMessages.INVALID_TOKEN_FORMAT);
      return false;
    } catch (Exception exception) {
      log.warn("JWT validation failed: auth-failed path={}", request.getRequestURI());
      writeErrorResponse(response, AuthMessages.AUTH_FAILED);
      return false;
    }
  }

  private boolean isPublicEndpoint(HttpServletRequest request) {
    String uri = request.getRequestURI();
    String method = request.getMethod();
    return uri.startsWith("/api/stock/")
        || uri.startsWith("/api/compare/")
        || uri.startsWith("/api/market/")
        || uri.startsWith("/api/news/")
        || "/api/ai/interpret".equals(uri)
        || "/api/user/login".equals(uri)
        || "/api/user/register".equals(uri)
        || ("GET".equalsIgnoreCase(method) && uri.startsWith("/api/research/report/"));
  }

  private void writeErrorResponse(HttpServletResponse response, String message) throws Exception {
    response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
    response.setContentType("application/json;charset=UTF-8");
    Result<?> result =
        Result.error(HttpServletResponse.SC_UNAUTHORIZED, message, ErrorKeys.UNAUTHORIZED);
    response.getWriter().write(objectMapper.writeValueAsString(result));
  }
}
