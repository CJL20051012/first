package com.financial.assistant.interceptor;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.financial.assistant.common.ErrorKeys;
import com.financial.assistant.common.Result;
import com.financial.assistant.config.LoginRateLimitProperties;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.concurrent.TimeUnit;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
@RequiredArgsConstructor
public class RateLimitInterceptor implements HandlerInterceptor {

  public static final ThreadLocal<String> CLIENT_IP = new ThreadLocal<>();
  public static final String KEY_PREFIX = "login:fail:";

  private final RedisTemplate<String, Object> redisTemplate;
  private final ObjectMapper objectMapper;
  private final LoginRateLimitProperties properties;

  @Override
  public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
      throws Exception {
    if (!"POST".equalsIgnoreCase(request.getMethod())
        || !"/api/user/login".equals(request.getRequestURI())) {
      return true;
    }

    String ip = extractIp(request);
    CLIENT_IP.set(ip);
    request.setAttribute("clientIp", ip);

    Object countObj = redisTemplate.opsForValue().get(KEY_PREFIX + ip);
    int count = countObj == null ? 0 : Integer.parseInt(countObj.toString());
    if (count >= properties.getMaxFailCount()) {
      response.setStatus(429);
      response.setContentType("application/json;charset=UTF-8");
      Result<?> result = Result.error(429, "登录尝试过于频繁，请稍后再试", ErrorKeys.RATE_LIMITED);
      response.getWriter().write(objectMapper.writeValueAsString(result));
      return false;
    }

    return true;
  }

  @Override
  public void afterCompletion(
      HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
    CLIENT_IP.remove();
  }

  public void incrementFailCount(String ip) {
    String key = KEY_PREFIX + ip;
    Long count = redisTemplate.opsForValue().increment(key, 1);
    if (count != null && count == 1) {
      redisTemplate.expire(key, properties.getWindowSeconds(), TimeUnit.SECONDS);
    }
  }

  private String extractIp(HttpServletRequest request) {
    String xForwardedFor = request.getHeader("X-Forwarded-For");
    if (xForwardedFor != null && !xForwardedFor.isBlank()) {
      return xForwardedFor.split(",")[0].trim();
    }
    return request.getRemoteAddr();
  }
}
