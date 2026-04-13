package com.financial.assistant.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.financial.assistant.common.AuthMessages;
import com.financial.assistant.common.BusinessException;
import com.financial.assistant.common.ErrorKeys;
import com.financial.assistant.dto.FavoriteView;
import com.financial.assistant.dto.PageResult;
import com.financial.assistant.dto.SearchHistoryView;
import com.financial.assistant.entity.Favorite;
import com.financial.assistant.entity.ResearchNote;
import com.financial.assistant.entity.SearchHistory;
import com.financial.assistant.entity.User;
import com.financial.assistant.interceptor.RateLimitInterceptor;
import com.financial.assistant.mapper.FavoriteMapper;
import com.financial.assistant.mapper.ResearchNoteMapper;
import com.financial.assistant.mapper.SearchHistoryMapper;
import com.financial.assistant.mapper.UserMapper;
import com.financial.assistant.service.UserService;
import com.financial.assistant.util.JwtUtil;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

  private final UserMapper userMapper;
  private final FavoriteMapper favoriteMapper;
  private final SearchHistoryMapper searchHistoryMapper;
  private final ResearchNoteMapper researchNoteMapper;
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
                  return new FavoriteView(
                      favorite.getStockCode(),
                      favorite.getStockName(),
                      note == null ? "" : blankFallback(note.getTags()),
                      note == null ? "" : blankFallback(note.getNote()),
                      note == null ? "watching" : blankFallback(note.getResearchStatus(), "watching"),
                      favorite.getCreateTime());
                })
            .toList();

    return new PageResult<>(records, favoritePage.getTotal(), normalizedPage, normalizedSize);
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
}
