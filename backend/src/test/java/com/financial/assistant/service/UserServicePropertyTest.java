package com.financial.assistant.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.financial.assistant.common.BusinessException;
import com.financial.assistant.dto.PageResult;
import com.financial.assistant.dto.SearchHistoryView;
import com.financial.assistant.entity.Favorite;
import com.financial.assistant.entity.SearchHistory;
import com.financial.assistant.entity.User;
import com.financial.assistant.interceptor.RateLimitInterceptor;
import com.financial.assistant.mapper.FavoriteMapper;
import com.financial.assistant.mapper.ResearchNoteMapper;
import com.financial.assistant.mapper.SearchHistoryMapper;
import com.financial.assistant.mapper.UserMapper;
import com.financial.assistant.service.impl.UserServiceImpl;
import com.financial.assistant.util.JwtUtil;
import java.time.LocalDateTime;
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

  @Mock private ResearchNoteMapper researchNoteMapper;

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
            userMapper,
            favoriteMapper,
            searchHistoryMapper,
            researchNoteMapper,
            jwtUtil,
            redisTemplate);
  }

  @AfterEach
  void tearDown() {
    RateLimitInterceptor.CLIENT_IP.remove();
  }

  @Test
  void registerRejectsDuplicateUsername() {
    when(userMapper.selectOne(any())).thenReturn(new User());

    assertThatThrownBy(() -> userService.register("alice", "password"))
        .isInstanceOf(BusinessException.class);
  }

  @Test
  void loginReturnsTokenAndClearsFailCounter() {
    User user = buildUser();
    user.setPassword(
        new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder().encode("password"));
    when(userMapper.selectOne(any())).thenReturn(user);
    RateLimitInterceptor.CLIENT_IP.set("127.0.0.1");

    Map<String, String> loginResult = userService.login("alice", "password");

    assertThat(loginResult).containsKey("token");
    verify(redisTemplate).delete("login:fail:127.0.0.1");
  }

  @Test
  void loginFailureIncrementsCounter() {
    when(userMapper.selectOne(any())).thenReturn(null);
    when(valueOperations.increment("login:fail:127.0.0.1", 1)).thenReturn(1L);
    RateLimitInterceptor.CLIENT_IP.set("127.0.0.1");

    assertThatThrownBy(() -> userService.login("alice", "bad-password"))
        .isInstanceOf(BusinessException.class);

    verify(valueOperations).increment("login:fail:127.0.0.1", 1);
    verify(redisTemplate)
        .expire("login:fail:127.0.0.1", 60L, java.util.concurrent.TimeUnit.SECONDS);
  }

  @Test
  void addFavoriteIsIdempotent() {
    when(favoriteMapper.selectOne(any())).thenReturn(new Favorite());

    userService.addFavorite(1L, "600519", "贵州茅台");

    verify(favoriteMapper, never()).insert(any(Favorite.class));
  }

  @Test
  void getHistoryReturnsPagedMapperResults() {
    SearchHistory history = new SearchHistory();
    history.setStockCode("600519");
    history.setStockName("贵州茅台");
    history.setKeyword("贵州茅台");
    history.setCreateTime(LocalDateTime.now());

    Page<SearchHistory> page = new Page<>(1, 20);
    page.setRecords(java.util.List.of(history));
    page.setTotal(1L);
    when(searchHistoryMapper.selectPage(any(Page.class), any())).thenReturn(page);

    PageResult<SearchHistoryView> result = userService.getHistory(1L, 1, 20);

    assertThat(result.getRecords()).hasSize(1);
    assertThat(result.getRecords().get(0).getKeyword()).isEqualTo("贵州茅台");
    assertThat(result.getTotal()).isEqualTo(1L);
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
