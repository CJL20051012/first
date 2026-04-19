package com.financial.assistant.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.financial.assistant.common.BusinessException;
import com.financial.assistant.dto.FavoriteView;
import com.financial.assistant.dto.PageResult;
import com.financial.assistant.dto.SearchHistoryView;
import com.financial.assistant.dto.UserPreferenceRequest;
import com.financial.assistant.dto.UserPreferenceView;
import com.financial.assistant.entity.Favorite;
import com.financial.assistant.entity.QuoteSnapshot;
import com.financial.assistant.entity.SearchHistory;
import com.financial.assistant.entity.StockBasic;
import com.financial.assistant.entity.User;
import com.financial.assistant.entity.UserPreference;
import com.financial.assistant.interceptor.RateLimitInterceptor;
import com.financial.assistant.mapper.FavoriteMapper;
import com.financial.assistant.mapper.QuoteSnapshotMapper;
import com.financial.assistant.mapper.ResearchNoteMapper;
import com.financial.assistant.mapper.SearchHistoryMapper;
import com.financial.assistant.mapper.StockBasicMapper;
import com.financial.assistant.mapper.UserMapper;
import com.financial.assistant.mapper.UserPreferenceMapper;
import com.financial.assistant.service.impl.UserServiceImpl;
import com.financial.assistant.util.JwtUtil;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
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
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;

class UserServicePropertyTest {

  @Mock private UserMapper userMapper;

  @Mock private FavoriteMapper favoriteMapper;

  @Mock private SearchHistoryMapper searchHistoryMapper;

  @Mock private ResearchNoteMapper researchNoteMapper;

  @Mock private StockBasicMapper stockBasicMapper;

  @Mock private QuoteSnapshotMapper quoteSnapshotMapper;

  @Mock private UserPreferenceMapper userPreferenceMapper;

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
            stockBasicMapper,
            quoteSnapshotMapper,
            userPreferenceMapper,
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
  void getFavoritesEnrichesStockAndQuoteFields() {
    Favorite favorite = new Favorite();
    favorite.setStockCode("600519");
    favorite.setStockName("Maotai");
    favorite.setCreateTime(LocalDateTime.now());

    Page<Favorite> page = new Page<>(1, 20);
    page.setRecords(List.of(favorite));
    page.setTotal(1L);
    when(favoriteMapper.selectPage(any(Page.class), any())).thenReturn(page);
    when(researchNoteMapper.selectList(any())).thenReturn(List.of());

    StockBasic basic = new StockBasic();
    basic.setCode("600519");
    basic.setIndustry("Baijiu");
    when(stockBasicMapper.selectList(any())).thenReturn(List.of(basic));

    QuoteSnapshot latest = new QuoteSnapshot();
    latest.setCode("600519");
    latest.setTradeDate(LocalDate.of(2026, 4, 16));
    latest.setSyncTime(LocalDateTime.of(2026, 4, 16, 18, 0));
    latest.setClosePrice(1888.66D);
    latest.setChangePercent(1.23D);
    latest.setMarketValue(21888.8D);

    QuoteSnapshot older = new QuoteSnapshot();
    older.setCode("600519");
    older.setTradeDate(LocalDate.of(2026, 4, 15));
    older.setSyncTime(LocalDateTime.of(2026, 4, 15, 18, 0));
    older.setClosePrice(1800D);
    older.setChangePercent(-0.5D);
    older.setMarketValue(21000D);
    when(quoteSnapshotMapper.selectList(any())).thenReturn(List.of(latest, older));

    PageResult<FavoriteView> result = userService.getFavorites(1L, 1, 20);

    assertThat(result.getRecords()).hasSize(1);
    FavoriteView view = result.getRecords().get(0);
    assertThat(view.getIndustry()).isEqualTo("Baijiu");
    assertThat(view.getPrice()).isEqualTo(1888.66D);
    assertThat(view.getChange()).isEqualTo(1.23D);
    assertThat(view.getMarketCap()).isEqualTo("21888.80\u4ebf");
  }

  @Test
  void getFavoritesReturnsNullExtendedFieldsWhenRelatedDataIsMissing() {
    Favorite favorite = new Favorite();
    favorite.setStockCode("600519");
    favorite.setStockName("Maotai");
    favorite.setCreateTime(LocalDateTime.now());

    Page<Favorite> page = new Page<>(1, 20);
    page.setRecords(List.of(favorite));
    page.setTotal(1L);
    when(favoriteMapper.selectPage(any(Page.class), any())).thenReturn(page);
    when(researchNoteMapper.selectList(any())).thenReturn(List.of());
    when(stockBasicMapper.selectList(any())).thenReturn(List.of());
    when(quoteSnapshotMapper.selectList(any())).thenReturn(List.of());

    PageResult<FavoriteView> result = userService.getFavorites(1L, 1, 20);

    assertThat(result.getRecords()).hasSize(1);
    FavoriteView view = result.getRecords().get(0);
    assertThat(view.getIndustry()).isNull();
    assertThat(view.getPrice()).isNull();
    assertThat(view.getChange()).isNull();
    assertThat(view.getMarketCap()).isNull();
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

  @Test
  void getPreferencesReturnsDefaultWhenMissing() {
    when(userMapper.selectById(1L)).thenReturn(buildUser());
    when(userPreferenceMapper.selectOne(any())).thenReturn(null);

    UserPreferenceView result = userService.getPreferences(1L);

    assertThat(result.getCompactMode()).isFalse();
    assertThat(result.getChartPreference()).isEqualTo("line");
    assertThat(result.getUpdateTime()).isNull();
  }

  @Test
  void updatePreferencesCreatesRecordWhenMissing() {
    when(userMapper.selectById(1L)).thenReturn(buildUser());
    when(userPreferenceMapper.selectOne(any())).thenReturn(null);

    userService.updatePreferences(1L, new UserPreferenceRequest(Boolean.TRUE, "bar"));

    verify(userPreferenceMapper).insert(any(UserPreference.class));
  }

  @Test
  void updatePreferencesUpdatesExistingRecord() {
    when(userMapper.selectById(1L)).thenReturn(buildUser());
    UserPreference existing = new UserPreference();
    existing.setId(10L);
    existing.setUserId(1L);
    existing.setCompactMode(false);
    existing.setChartPreference("line");
    when(userPreferenceMapper.selectOne(any())).thenReturn(existing);

    userService.updatePreferences(1L, new UserPreferenceRequest(Boolean.TRUE, "bar"));

    verify(userPreferenceMapper).updateById(existing);
    assertThat(existing.getCompactMode()).isTrue();
    assertThat(existing.getChartPreference()).isEqualTo("bar");
  }

  @Test
  void importFavoritesRejectsNonCsvFile() {
    when(userMapper.selectById(1L)).thenReturn(buildUser());
    MockMultipartFile file =
        new MockMultipartFile(
            "file",
            "favorites.txt",
            "text/plain",
            "stockCode,stockName\n600519,Maotai".getBytes(StandardCharsets.UTF_8));

    assertThatThrownBy(() -> userService.importFavorites(1L, file))
        .isInstanceOf(BusinessException.class)
        .hasMessageContaining("CSV");
  }

  @Test
  void importFavoritesRejectsOversizedFile() {
    when(userMapper.selectById(1L)).thenReturn(buildUser());
    MockMultipartFile file =
        new MockMultipartFile(
            "file",
            "favorites.csv",
            "text/csv",
            new byte[1024 * 1024 + 1]);

    assertThatThrownBy(() -> userService.importFavorites(1L, file))
        .isInstanceOf(BusinessException.class)
        .hasMessageContaining("1MB");
  }

  @Test
  void importFavoritesRejectsFilesWithMoreThanTwoHundredRows() {
    when(userMapper.selectById(1L)).thenReturn(buildUser());
    when(favoriteMapper.selectList(any())).thenReturn(List.of());
    when(favoriteMapper.selectOne(any())).thenReturn(null);

    StringBuilder builder = new StringBuilder("stockCode,stockName\n");
    for (int index = 1; index <= 201; index++) {
      builder.append(String.format("%06d,Stock-%d%n", index, index));
    }

    MockMultipartFile file =
        new MockMultipartFile(
            "file",
            "favorites.csv",
            "text/csv",
            builder.toString().getBytes(StandardCharsets.UTF_8));

    assertThatThrownBy(() -> userService.importFavorites(1L, file))
        .isInstanceOf(BusinessException.class)
        .hasMessageContaining("200");
  }

  @Test
  void importFavoritesReturnsSuccessSkippedAndErrorCounts() {
    when(userMapper.selectById(1L)).thenReturn(buildUser());
    Favorite existing = new Favorite();
    existing.setStockCode("600519");
    when(favoriteMapper.selectList(any())).thenReturn(List.of(existing));
    when(favoriteMapper.selectOne(any())).thenReturn(null);

    MockMultipartFile file =
        new MockMultipartFile(
            "file",
            "favorites.csv",
            "text/csv",
            String.join(
                    "\n",
                    "stockCode,stockName",
                    "600519,Maotai",
                    "000001,Pingan",
                    "ABC123,Invalid",
                    "000001,Pingan Duplicate")
                .getBytes(StandardCharsets.UTF_8));

    Map<String, Object> result = userService.importFavorites(1L, file);

    assertThat(result.get("total")).isEqualTo(4);
    assertThat(result.get("success")).isEqualTo(1);
    assertThat(result.get("skipped")).isEqualTo(2);
    assertThat((List<?>) result.get("errors")).hasSize(1);
    verify(favoriteMapper).insert(any(Favorite.class));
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
