package com.financial.assistant.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.financial.assistant.common.BusinessException;
import com.financial.assistant.common.ErrorKeys;
import com.financial.assistant.entity.Favorite;
import com.financial.assistant.entity.SearchHistory;
import com.financial.assistant.entity.User;
import com.financial.assistant.interceptor.RateLimitInterceptor;
import com.financial.assistant.mapper.FavoriteMapper;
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
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

  private final UserMapper userMapper;
  private final FavoriteMapper favoriteMapper;
  private final SearchHistoryMapper searchHistoryMapper;
  private final JwtUtil jwtUtil;
  private final RedisTemplate<String, Object> redisTemplate;

  private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

  @Override
  public void register(String username, String password) {
    QueryWrapper<User> queryWrapper = new QueryWrapper<>();
    queryWrapper.eq("username", username);
    User existing = userMapper.selectOne(queryWrapper);
    if (existing != null) {
      throw new BusinessException(409, ErrorKeys.BUSINESS_ERROR, "该用户名已被注册");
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

    QueryWrapper<User> queryWrapper = new QueryWrapper<>();
    queryWrapper.eq("username", username);
    User user = userMapper.selectOne(queryWrapper);
    if (user == null || !passwordEncoder.matches(password, user.getPassword())) {
      incrementLoginFailCount(ip);
      throw new BusinessException(401, ErrorKeys.UNAUTHORIZED, "用户名或密码错误");
    }

    if (ip != null) {
      redisTemplate.delete(RateLimitInterceptor.KEY_PREFIX + ip);
    }

    String token = jwtUtil.generateToken(user.getId(), user.getUsername());
    Map<String, String> result = new HashMap<>();
    result.put("token", token);
    return result;
  }

  @Override
  public User getUserInfo(Long userId) {
    User user = userMapper.selectById(userId);
    if (user == null) {
      throw new BusinessException(404, ErrorKeys.NOT_FOUND, "未找到用户信息");
    }
    user.setPassword(null);
    return user;
  }

  @Override
  public void addFavorite(Long userId, String stockCode, String stockName) {
    QueryWrapper<Favorite> queryWrapper = new QueryWrapper<>();
    queryWrapper.eq("user_id", userId).eq("stock_code", stockCode);
    Favorite existing = favoriteMapper.selectOne(queryWrapper);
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
  public void removeFavorite(Long userId, String stockCode) {
    QueryWrapper<Favorite> queryWrapper = new QueryWrapper<>();
    queryWrapper.eq("user_id", userId).eq("stock_code", stockCode);
    favoriteMapper.delete(queryWrapper);
  }

  @Override
  public List<Favorite> getFavorites(Long userId) {
    QueryWrapper<Favorite> queryWrapper = new QueryWrapper<>();
    queryWrapper.eq("user_id", userId);
    return favoriteMapper.selectList(queryWrapper);
  }

  @Override
  public List<SearchHistory> getHistory(Long userId) {
    QueryWrapper<SearchHistory> queryWrapper = new QueryWrapper<>();
    queryWrapper.eq("user_id", userId).orderByDesc("create_time");
    return searchHistoryMapper.selectList(queryWrapper);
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
}
