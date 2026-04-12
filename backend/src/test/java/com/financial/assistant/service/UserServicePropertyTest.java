package com.financial.assistant.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.financial.assistant.common.BusinessException;
import com.financial.assistant.entity.Favorite;
import com.financial.assistant.entity.SearchHistory;
import com.financial.assistant.entity.User;
import com.financial.assistant.interceptor.RateLimitInterceptor;
import com.financial.assistant.mapper.FavoriteMapper;
import com.financial.assistant.mapper.SearchHistoryMapper;
import com.financial.assistant.mapper.UserMapper;
import com.financial.assistant.service.impl.UserServiceImpl;
import com.financial.assistant.util.JwtUtil;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.test.util.ReflectionTestUtils;

class UserServicePropertyTest {

  @Mock private UserMapper userMapper;

  @Mock private FavoriteMapper favoriteMapper;

  @Mock private SearchHistoryMapper searchHistoryMapper;

  @Mock private RedisTemplate<String, Object> redisTemplate;

  @Mock private ValueOperations<String, Object> valueOperations;

  private UserServiceImpl userService;

  @BeforeEach
  void setUp() {
    MockitoAnnotations.openMocks(this);
    JwtUtil jwtUtil = new JwtUtil();
    ReflectionTestUtils.setField(
        jwtUtil, "secret", "test-secret-key-that-is-at-least-32-bytes-long!!");
    ReflectionTestUtils.setField(jwtUtil, "expiration", 86_400_000L);

    when(redisTemplate.opsForValue()).thenReturn(valueOperations);
    userService =
        new UserServiceImpl(
            userMapper, favoriteMapper, searchHistoryMapper, jwtUtil, redisTemplate);
  }

  @AfterEach
  void tearDown() {
    RateLimitInterceptor.CLIENT_IP.remove();
  }

  @Test
  void registerRejectsDuplicateUsername() {
    when(userMapper.selectOne(any(QueryWrapper.class))).thenReturn(new User());

    assertThatThrownBy(() -> userService.register("alice", "password"))
        .isInstanceOf(BusinessException.class)
        .hasMessage("该用户名已被注册");
  }

  @Test
  void loginReturnsTokenAndClearsFailCounter() {
    User user = buildUser();
    user.setPassword(
        new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder().encode("password"));
    when(userMapper.selectOne(any(QueryWrapper.class))).thenReturn(user);
    RateLimitInterceptor.CLIENT_IP.set("127.0.0.1");

    Map<String, String> loginResult = userService.login("alice", "password");

    assertThat(loginResult).containsKey("token");
    verify(redisTemplate).delete("login:fail:127.0.0.1");
  }

  @Test
  void loginFailureIncrementsCounter() {
    when(userMapper.selectOne(any(QueryWrapper.class))).thenReturn(null);
    when(valueOperations.increment("login:fail:127.0.0.1", 1)).thenReturn(1L);
    RateLimitInterceptor.CLIENT_IP.set("127.0.0.1");

    assertThatThrownBy(() -> userService.login("alice", "bad-password"))
        .isInstanceOf(BusinessException.class)
        .hasMessage("用户名或密码错误");

    verify(valueOperations).increment("login:fail:127.0.0.1", 1);
    verify(redisTemplate)
        .expire("login:fail:127.0.0.1", 60L, java.util.concurrent.TimeUnit.SECONDS);
  }

  @Test
  void addFavoriteIsIdempotent() {
    when(favoriteMapper.selectOne(any(QueryWrapper.class))).thenReturn(new Favorite());

    userService.addFavorite(1L, "600519", "贵州茅台");

    verify(favoriteMapper, never()).insert(any(Favorite.class));
  }

  @Test
  void getHistoryReturnsMapperResults() {
    SearchHistory history = new SearchHistory();
    history.setKeyword("贵州茅台");
    history.setCreateTime(LocalDateTime.now());
    when(searchHistoryMapper.selectList(any(QueryWrapper.class))).thenReturn(List.of(history));

    List<SearchHistory> result = userService.getHistory(1L);

    assertThat(result).hasSize(1);
    assertThat(result.get(0).getKeyword()).isEqualTo("贵州茅台");
  }

  private User buildUser() {
    User user = new User();
    user.setId(1L);
    user.setUsername("alice");
    user.setNickname("alice");
    user.setCreateTime(LocalDateTime.now());
    user.setUpdateTime(LocalDateTime.now());
    return user;
  }
}
