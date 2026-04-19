package com.financial.assistant.service;

import com.financial.assistant.dto.NotificationView;
import com.financial.assistant.dto.PageResult;

public interface NotificationService {

  PageResult<NotificationView> list(Long userId, int page, int size, Boolean unreadOnly);

  void markAsRead(Long userId, Long notificationId);

  int getUnreadCount(Long userId);

  void createNotification(Long userId, String type, String title, String content);
}
