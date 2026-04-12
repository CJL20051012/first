package com.financial.assistant.interceptor;

import com.fasterxml.jackson.databind.ObjectMapper;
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
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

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
      writeErrorResponse(response, "未提供认证令牌");
      return false;
    }

    if (!authHeader.startsWith(BEARER_PREFIX)) {
      writeErrorResponse(response, "认证令牌格式无效");
      return false;
    }

    String token = authHeader.substring(BEARER_PREFIX.length());
    try {
      Claims claims = jwtUtil.parseToken(token);
      request.setAttribute("userId", claims.get("userId", Long.class));
      return true;
    } catch (ExpiredJwtException exception) {
      writeErrorResponse(response, "登录已过期，请重新登录");
      return false;
    } catch (MalformedJwtException | SignatureException exception) {
      writeErrorResponse(response, "认证令牌无效");
      return false;
    } catch (Exception exception) {
      writeErrorResponse(response, "认证失败，请重新登录");
      return false;
    }
  }

  private boolean isPublicEndpoint(HttpServletRequest request) {
    String uri = request.getRequestURI();
    return uri.startsWith("/api/stock/")
        || uri.startsWith("/api/compare/")
        || "/api/ai/interpret".equals(uri)
        || "/api/user/login".equals(uri)
        || "/api/user/register".equals(uri);
  }

  private void writeErrorResponse(HttpServletResponse response, String message) throws Exception {
    response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
    response.setContentType("application/json;charset=UTF-8");
    Result<?> result =
        Result.error(HttpServletResponse.SC_UNAUTHORIZED, message, ErrorKeys.UNAUTHORIZED);
    response.getWriter().write(objectMapper.writeValueAsString(result));
  }
}
