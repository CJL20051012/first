package com.financial.assistant.service;

import com.financial.assistant.dto.FavoriteView;
import com.financial.assistant.dto.MembershipUpgradeRequest;
import com.financial.assistant.dto.MembershipUpgradeView;
import com.financial.assistant.dto.PageResult;
import com.financial.assistant.dto.ResearchNoteView;
import com.financial.assistant.dto.SearchHistoryView;
import com.financial.assistant.dto.UserPreferenceRequest;
import com.financial.assistant.dto.UserPreferenceView;
import com.financial.assistant.entity.User;
import java.util.Map;
import org.springframework.web.multipart.MultipartFile;

public interface UserService {

  void register(String username, String password);

  Map<String, String> login(String username, String password);

  User getUserInfo(Long userId);

  boolean isAdmin(Long userId);

  void requireAdmin(Long userId);

  void addFavorite(Long userId, String stockCode, String stockName);

  void removeFavorite(Long userId, String stockCode);

  PageResult<FavoriteView> getFavorites(Long userId, int page, int size);

  PageResult<SearchHistoryView> getHistory(Long userId, int page, int size);

  ResearchNoteView getResearchNote(Long userId, String stockCode);

  void saveResearchNote(Long userId, String stockCode, String tags, String note, String researchStatus);

  UserPreferenceView getPreferences(Long userId);

  void updatePreferences(Long userId, UserPreferenceRequest request);

  Map<String, Object> importFavorites(Long userId, MultipartFile file);

  MembershipUpgradeView createMembershipUpgrade(Long userId, MembershipUpgradeRequest request);
}
