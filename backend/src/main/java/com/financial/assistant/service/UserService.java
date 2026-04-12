package com.financial.assistant.service;

import com.financial.assistant.entity.Favorite;
import com.financial.assistant.entity.SearchHistory;
import com.financial.assistant.entity.User;
import java.util.List;
import java.util.Map;

public interface UserService {

  void register(String username, String password);

  Map<String, String> login(String username, String password);

  User getUserInfo(Long userId);

  void addFavorite(Long userId, String stockCode, String stockName);

  void removeFavorite(Long userId, String stockCode);

  List<Favorite> getFavorites(Long userId);

  List<SearchHistory> getHistory(Long userId);
}
