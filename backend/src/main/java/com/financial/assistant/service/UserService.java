package com.financial.assistant.service;

import com.financial.assistant.dto.FavoriteView;
import com.financial.assistant.dto.PageResult;
import com.financial.assistant.dto.SearchHistoryView;
import com.financial.assistant.entity.User;
import java.util.Map;

public interface UserService {

  void register(String username, String password);

  Map<String, String> login(String username, String password);

  User getUserInfo(Long userId);

  void addFavorite(Long userId, String stockCode, String stockName);

  void removeFavorite(Long userId, String stockCode);

  PageResult<FavoriteView> getFavorites(Long userId, int page, int size);

  PageResult<SearchHistoryView> getHistory(Long userId, int page, int size);

  void saveResearchNote(Long userId, String stockCode, String tags, String note, String researchStatus);
}
