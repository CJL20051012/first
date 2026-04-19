package com.financial.assistant.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.financial.assistant.common.AuthMessages;
import com.financial.assistant.common.BusinessException;
import com.financial.assistant.common.ErrorKeys;
import com.financial.assistant.dto.FavoriteView;
import com.financial.assistant.dto.MembershipUpgradeRequest;
import com.financial.assistant.dto.MembershipUpgradeView;
import com.financial.assistant.dto.PageResult;
import com.financial.assistant.dto.ResearchNoteView;
import com.financial.assistant.dto.SearchHistoryView;
import com.financial.assistant.dto.UserPreferenceRequest;
import com.financial.assistant.dto.UserPreferenceView;
import com.financial.assistant.entity.Favorite;
import com.financial.assistant.entity.QuoteSnapshot;
import com.financial.assistant.entity.ResearchNote;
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
import com.financial.assistant.service.UserService;
import com.financial.assistant.util.JwtUtil;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

  private static final String DEFAULT_CHART_PREFERENCE = "line";
  private static final String DEFAULT_PAYMENT_CHANNEL = "alipay";
  private static final long MAX_IMPORT_FILE_SIZE = 1024 * 1024;
  private static final int MAX_IMPORT_ROWS = 200;

  private final UserMapper userMapper;
  private final FavoriteMapper favoriteMapper;
  private final SearchHistoryMapper searchHistoryMapper;
  private final ResearchNoteMapper researchNoteMapper;
  private final StockBasicMapper stockBasicMapper;
  private final QuoteSnapshotMapper quoteSnapshotMapper;
  private final UserPreferenceMapper userPreferenceMapper;
  private final JwtUtil jwtUtil;
  private final RedisTemplate<String, Object> redisTemplate;

  private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

  @Override
  @Transactional
  public void register(String username, String password) {
    User existing =
        userMapper.selectOne(
            new LambdaQueryWrapper<User>().eq(User::getUsername, username).last("LIMIT 1"));
    if (existing != null) {
      log.warn("Registration rejected because username already exists: {}", username);
      throw new BusinessException(
          409, ErrorKeys.BUSINESS_ERROR, AuthMessages.USERNAME_ALREADY_REGISTERED);
    }

    User user = new User();
    user.setUsername(username);
    user.setPassword(passwordEncoder.encode(password));
    user.setNickname(username);
    user.setRole("USER");
    user.setCreateTime(LocalDateTime.now());
    user.setUpdateTime(LocalDateTime.now());
    userMapper.insert(user);
  }

  @Override
  public Map<String, String> login(String username, String password) {
    String ip = RateLimitInterceptor.CLIENT_IP.get();
    User user =
        userMapper.selectOne(
            new LambdaQueryWrapper<User>().eq(User::getUsername, username).last("LIMIT 1"));
    if (user == null || !passwordEncoder.matches(password, user.getPassword())) {
      incrementLoginFailCount(ip);
      log.warn("Login failed. username={} reason=invalid-credentials", username);
      throw new BusinessException(
          401, ErrorKeys.UNAUTHORIZED, AuthMessages.INVALID_USERNAME_OR_PASSWORD);
    }

    if (ip != null) {
      redisTemplate.delete(RateLimitInterceptor.KEY_PREFIX + ip);
    }

    Map<String, String> result = new HashMap<>();
    result.put("token", jwtUtil.generateToken(user.getId(), user.getUsername()));
    return result;
  }

  @Override
  public User getUserInfo(Long userId) {
    User user = userMapper.selectById(userId);
    if (user == null) {
      throw new BusinessException(404, ErrorKeys.NOT_FOUND, AuthMessages.USER_NOT_FOUND);
    }
    user.setPassword(null);
    return user;
  }

  @Override
  public boolean isAdmin(Long userId) {
    if (userId == null) {
      return false;
    }

    User user = userMapper.selectById(userId);
    return user != null && "ADMIN".equalsIgnoreCase(user.getRole());
  }

  @Override
  public void requireAdmin(Long userId) {
    if (!isAdmin(userId)) {
      throw new BusinessException(403, ErrorKeys.FORBIDDEN, AuthMessages.ACCESS_DENIED);
    }
  }

  @Override
  @Transactional
  public void addFavorite(Long userId, String stockCode, String stockName) {
    Favorite existing =
        favoriteMapper.selectOne(
            new LambdaQueryWrapper<Favorite>()
                .eq(Favorite::getUserId, userId)
                .eq(Favorite::getStockCode, stockCode)
                .last("LIMIT 1"));
    if (existing != null) {
      return;
    }

    Favorite favorite = new Favorite();
    favorite.setUserId(userId);
    favorite.setStockCode(stockCode);
    favorite.setStockName(stockName);
    favorite.setCreateTime(LocalDateTime.now());
    favoriteMapper.insert(favorite);
  }

  @Override
  @Transactional
  public void removeFavorite(Long userId, String stockCode) {
    favoriteMapper.delete(
        new LambdaQueryWrapper<Favorite>()
            .eq(Favorite::getUserId, userId)
            .eq(Favorite::getStockCode, stockCode));
  }

  @Override
  public PageResult<FavoriteView> getFavorites(Long userId, int page, int size) {
    int normalizedPage = Math.max(page, 1);
    int normalizedSize = Math.min(Math.max(size, 1), 100);
    Page<Favorite> favoritePage =
        favoriteMapper.selectPage(
            new Page<>(normalizedPage, normalizedSize),
            new LambdaQueryWrapper<Favorite>()
                .eq(Favorite::getUserId, userId)
                .orderByDesc(Favorite::getCreateTime));

    List<String> stockCodes = favoritePage.getRecords().stream().map(Favorite::getStockCode).toList();
    Map<String, ResearchNote> noteByCode = new HashMap<>();
    Map<String, StockBasic> basicByCode = loadStockBasics(stockCodes);
    Map<String, QuoteSnapshot> snapshotByCode = loadLatestQuoteSnapshots(stockCodes);
    if (!stockCodes.isEmpty()) {
      researchNoteMapper
          .selectList(
              new LambdaQueryWrapper<ResearchNote>()
                  .eq(ResearchNote::getUserId, userId)
                  .in(ResearchNote::getStockCode, stockCodes))
          .forEach(item -> noteByCode.put(item.getStockCode(), item));
    }

    List<FavoriteView> records =
        favoritePage.getRecords().stream()
            .map(
                favorite -> {
                  ResearchNote note = noteByCode.get(favorite.getStockCode());
                  StockBasic basic = basicByCode.get(favorite.getStockCode());
                  QuoteSnapshot snapshot = snapshotByCode.get(favorite.getStockCode());
                  return new FavoriteView(
                      favorite.getStockCode(),
                      favorite.getStockName(),
                      basic == null ? null : basic.getIndustry(),
                      snapshot == null ? null : snapshot.getClosePrice(),
                      snapshot == null ? null : snapshot.getChangePercent(),
                      snapshot == null ? null : formatMarketCap(snapshot.getMarketValue()),
                      note == null ? "" : blankFallback(note.getTags()),
                      note == null ? "" : blankFallback(note.getNote()),
                      note == null ? "watching" : blankFallback(note.getResearchStatus(), "watching"),
                      favorite.getCreateTime());
                })
            .toList();

    return new PageResult<>(records, favoritePage.getTotal(), normalizedPage, normalizedSize);
  }

  private Map<String, StockBasic> loadStockBasics(List<String> stockCodes) {
    if (stockCodes.isEmpty()) {
      return Map.of();
    }

    Map<String, StockBasic> basicByCode = new HashMap<>();
    stockBasicMapper
        .selectList(new LambdaQueryWrapper<StockBasic>().in(StockBasic::getCode, stockCodes))
        .forEach(item -> basicByCode.put(item.getCode(), item));
    return basicByCode;
  }

  private Map<String, QuoteSnapshot> loadLatestQuoteSnapshots(List<String> stockCodes) {
    if (stockCodes.isEmpty()) {
      return Map.of();
    }

    Map<String, QuoteSnapshot> snapshotByCode = new LinkedHashMap<>();
    quoteSnapshotMapper
        .selectList(
            new LambdaQueryWrapper<QuoteSnapshot>()
                .in(QuoteSnapshot::getCode, stockCodes)
                .orderByDesc(QuoteSnapshot::getTradeDate)
                .orderByDesc(QuoteSnapshot::getSyncTime))
        .forEach(item -> snapshotByCode.putIfAbsent(item.getCode(), item));
    return snapshotByCode;
  }

  private String formatMarketCap(Double marketValue) {
    if (marketValue == null) {
      return null;
    }
    return String.format(Locale.ROOT, "%.2f\u4ebf", marketValue);
  }

  @Override
  public PageResult<SearchHistoryView> getHistory(Long userId, int page, int size) {
    int normalizedPage = Math.max(page, 1);
    int normalizedSize = Math.min(Math.max(size, 1), 100);
    Page<SearchHistory> historyPage =
        searchHistoryMapper.selectPage(
            new Page<>(normalizedPage, normalizedSize),
            new LambdaQueryWrapper<SearchHistory>()
                .eq(SearchHistory::getUserId, userId)
                .orderByDesc(SearchHistory::getCreateTime));

    return new PageResult<>(
        historyPage.getRecords().stream()
            .map(
                item ->
                    new SearchHistoryView(
                        item.getStockCode(), item.getStockName(), item.getKeyword(), item.getCreateTime()))
            .toList(),
        historyPage.getTotal(),
        normalizedPage,
        normalizedSize);
  }

  @Override
  public UserPreferenceView getPreferences(Long userId) {
    requireExistingUser(userId);
    UserPreference preference =
        userPreferenceMapper.selectOne(
            new LambdaQueryWrapper<UserPreference>()
                .eq(UserPreference::getUserId, userId)
                .last("LIMIT 1"));
    if (preference == null) {
      return toUserPreferenceView(createDefaultPreference(userId));
    }
    return toUserPreferenceView(preference);
  }

  @Override
  @Transactional
  public void updatePreferences(Long userId, UserPreferenceRequest request) {
    requireExistingUser(userId);
    UserPreference existing =
        userPreferenceMapper.selectOne(
            new LambdaQueryWrapper<UserPreference>()
                .eq(UserPreference::getUserId, userId)
                .last("LIMIT 1"));
    UserPreference target = existing == null ? createDefaultPreference(userId) : existing;
    target.setCompactMode(Boolean.TRUE.equals(request.getCompactMode()));
    target.setChartPreference(blankFallback(request.getChartPreference(), DEFAULT_CHART_PREFERENCE));

    if (existing == null) {
      userPreferenceMapper.insert(target);
    } else {
      userPreferenceMapper.updateById(target);
    }
  }

  @Override
  public MembershipUpgradeView createMembershipUpgrade(
      Long userId, MembershipUpgradeRequest request) {
    requireExistingUser(userId);

    String planCode = blankFallback(request.getPlanCode()).trim();
    BigDecimal amount = resolveMembershipAmount(planCode);
    String paymentChannel =
        blankFallback(request.getPaymentChannel(), DEFAULT_PAYMENT_CHANNEL).trim().toLowerCase(Locale.ROOT);
    String orderNo = buildMembershipOrderNo(userId);
    LocalDateTime expiresAt = LocalDateTime.now().plusMinutes(30);

    return new MembershipUpgradeView(
        orderNo,
        planCode,
        resolveMembershipTitle(planCode),
        paymentChannel,
        amount,
        "CNY",
        "PENDING_PAYMENT",
        "升级订单已创建，请在 30 分钟内完成支付。",
        expiresAt);
  }

  @Override
  @Transactional
  public Map<String, Object> importFavorites(Long userId, MultipartFile file) {
    requireExistingUser(userId);
    validateImportFile(file);

    Set<String> seenCodes = new HashSet<>();
    favoriteMapper
        .selectList(new LambdaQueryWrapper<Favorite>().eq(Favorite::getUserId, userId))
        .forEach(item -> seenCodes.add(item.getStockCode()));

    List<Map<String, Object>> errors = new ArrayList<>();
    int total = 0;
    int success = 0;
    int skipped = 0;

    try (BufferedReader reader =
        new BufferedReader(
            new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {
      String headerLine = reader.readLine();
      if (headerLine == null) {
        throw new BusinessException(400, ErrorKeys.VALIDATION_ERROR, "CSV 文件不能为空");
      }
      validateImportHeader(headerLine);

      String line;
      int lineNumber = 1;
      while ((line = reader.readLine()) != null) {
        lineNumber++;
        if (line.isBlank()) {
          continue;
        }

        total++;
        if (total > MAX_IMPORT_ROWS) {
          throw new BusinessException(
              400, ErrorKeys.VALIDATION_ERROR, "CSV 数据行数不能超过 200 行");
        }

        List<String> columns = parseCsvLine(line);
        String stockCode = getCsvColumn(columns, 0);
        String stockName = getCsvColumn(columns, 1);

        if (!stockCode.matches("^\\d{6}$")) {
          errors.add(buildImportError(lineNumber, stockCode, "股票代码必须为 6 位数字"));
          continue;
        }
        if (seenCodes.contains(stockCode)) {
          skipped++;
          continue;
        }

        addFavorite(userId, stockCode, stockName);
        seenCodes.add(stockCode);
        success++;
      }
    } catch (IOException exception) {
      throw new BusinessException(400, ErrorKeys.VALIDATION_ERROR, "CSV 文件解析失败");
    }

    Map<String, Object> result = new LinkedHashMap<>();
    result.put("total", total);
    result.put("success", success);
    result.put("skipped", skipped);
    result.put("errors", errors);
    return result;
  }

  @Override
  public ResearchNoteView getResearchNote(Long userId, String stockCode) {
    if (userId == null) {
      throw new BusinessException(401, ErrorKeys.UNAUTHORIZED, "请先登录后查看观察池备注");
    }

    ResearchNote note =
        researchNoteMapper.selectOne(
            new LambdaQueryWrapper<ResearchNote>()
                .eq(ResearchNote::getUserId, userId)
                .eq(ResearchNote::getStockCode, stockCode)
                .last("LIMIT 1"));
    if (note == null) {
      return new ResearchNoteView(stockCode, "", "", "watching", null, null);
    }

    return new ResearchNoteView(
        note.getStockCode(),
        blankFallback(note.getTags()),
        blankFallback(note.getNote()),
        blankFallback(note.getResearchStatus(), "watching"),
        note.getCreateTime(),
        note.getUpdateTime());
  }

  @Override
  @Transactional
  public void saveResearchNote(
      Long userId, String stockCode, String tags, String note, String researchStatus) {
    if (userId == null) {
      throw new BusinessException(401, ErrorKeys.UNAUTHORIZED, "请先登录后维护观察池");
    }
    ResearchNote existing =
        researchNoteMapper.selectOne(
            new LambdaQueryWrapper<ResearchNote>()
                .eq(ResearchNote::getUserId, userId)
                .eq(ResearchNote::getStockCode, stockCode)
                .last("LIMIT 1"));
    ResearchNote target = existing == null ? new ResearchNote() : existing;
    if (target.getId() == null) {
      target.setUserId(userId);
      target.setStockCode(stockCode);
      target.setCreateTime(LocalDateTime.now());
    }
    target.setTags(blankFallback(tags));
    target.setNote(blankFallback(note));
    target.setResearchStatus(blankFallback(researchStatus, "watching"));
    target.setUpdateTime(LocalDateTime.now());

    if (existing == null) {
      researchNoteMapper.insert(target);
    } else {
      researchNoteMapper.updateById(target);
    }
  }

  private void requireExistingUser(Long userId) {
    if (userId == null) {
      throw new BusinessException(401, ErrorKeys.UNAUTHORIZED, AuthMessages.AUTH_FAILED);
    }
    if (userMapper.selectById(userId) == null) {
      throw new BusinessException(404, ErrorKeys.NOT_FOUND, AuthMessages.USER_NOT_FOUND);
    }
  }

  private void incrementLoginFailCount(String ip) {
    if (ip == null) {
      return;
    }

    String key = RateLimitInterceptor.KEY_PREFIX + ip;
    Long count = redisTemplate.opsForValue().increment(key, 1);
    if (count != null && count == 1) {
      redisTemplate.expire(key, 60L, TimeUnit.SECONDS);
    }
  }

  private String blankFallback(String value) {
    return blankFallback(value, "");
  }

  private String blankFallback(String value, String fallback) {
    return value == null || value.isBlank() ? fallback : value;
  }

  private void validateImportFile(MultipartFile file) {
    if (file == null || file.isEmpty()) {
      throw new BusinessException(400, ErrorKeys.VALIDATION_ERROR, "请上传 CSV 文件");
    }

    String fileName = blankFallback(file.getOriginalFilename()).toLowerCase(Locale.ROOT);
    if (!fileName.endsWith(".csv")) {
      throw new BusinessException(400, ErrorKeys.VALIDATION_ERROR, "仅支持导入 CSV 文件");
    }
    if (file.getSize() > MAX_IMPORT_FILE_SIZE) {
      throw new BusinessException(400, ErrorKeys.VALIDATION_ERROR, "导入文件大小不能超过 1MB");
    }
  }

  private void validateImportHeader(String headerLine) {
    List<String> headers = parseCsvLine(removeBom(headerLine));
    if (!"stockCode".equalsIgnoreCase(getCsvColumn(headers, 0))
        || !"stockName".equalsIgnoreCase(getCsvColumn(headers, 1))) {
      throw new BusinessException(
          400, ErrorKeys.VALIDATION_ERROR, "CSV 表头必须为 stockCode,stockName");
    }
  }

  private String getCsvColumn(List<String> columns, int index) {
    if (index >= columns.size()) {
      return "";
    }
    return blankFallback(columns.get(index)).trim();
  }

  private List<String> parseCsvLine(String line) {
    List<String> columns = new ArrayList<>();
    StringBuilder current = new StringBuilder();
    boolean inQuotes = false;

    for (int index = 0; index < line.length(); index++) {
      char currentChar = line.charAt(index);
      if (currentChar == '"') {
        if (inQuotes && index + 1 < line.length() && line.charAt(index + 1) == '"') {
          current.append('"');
          index++;
        } else {
          inQuotes = !inQuotes;
        }
      } else if (currentChar == ',' && !inQuotes) {
        columns.add(current.toString());
        current.setLength(0);
      } else {
        current.append(currentChar);
      }
    }

    columns.add(current.toString());
    return columns;
  }

  private String removeBom(String value) {
    if (value != null && !value.isEmpty() && value.charAt(0) == '\uFEFF') {
      return value.substring(1);
    }
    return value;
  }

  private Map<String, Object> buildImportError(int lineNumber, String stockCode, String message) {
    Map<String, Object> error = new LinkedHashMap<>();
    error.put("line", lineNumber);
    error.put("stockCode", stockCode);
    error.put("message", message);
    return error;
  }

  private BigDecimal resolveMembershipAmount(String planCode) {
    return switch (planCode) {
      case "pro_monthly" -> new BigDecimal("39.00");
      case "pro_quarterly" -> new BigDecimal("99.00");
      case "pro_yearly" -> new BigDecimal("299.00");
      default ->
          throw new BusinessException(400, ErrorKeys.VALIDATION_ERROR, "不支持的会员升级方案");
    };
  }

  private String resolveMembershipTitle(String planCode) {
    return switch (planCode) {
      case "pro_monthly" -> "会员月卡";
      case "pro_quarterly" -> "会员季卡";
      case "pro_yearly" -> "会员年卡";
      default -> "会员升级";
    };
  }

  private String buildMembershipOrderNo(Long userId) {
    return String.format(
        Locale.ROOT,
        "MEM%s%04d",
        System.currentTimeMillis(),
        userId == null ? 0 : Math.abs(userId.intValue() % 10000));
  }

  private UserPreferenceView toUserPreferenceView(UserPreference preference) {
    return new UserPreferenceView(
        Boolean.TRUE.equals(preference.getCompactMode()),
        blankFallback(preference.getChartPreference(), DEFAULT_CHART_PREFERENCE),
        preference.getUpdateTime());
  }

  private UserPreference createDefaultPreference(Long userId) {
    UserPreference preference = new UserPreference();
    preference.setUserId(userId);
    preference.setCompactMode(false);
    preference.setChartPreference(DEFAULT_CHART_PREFERENCE);
    return preference;
  }
}
