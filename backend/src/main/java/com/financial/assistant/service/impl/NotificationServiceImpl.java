package com.financial.assistant.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.financial.assistant.common.BusinessException;
import com.financial.assistant.common.ErrorKeys;
import com.financial.assistant.dto.NotificationView;
import com.financial.assistant.dto.PageResult;
import com.financial.assistant.entity.Notification;
import com.financial.assistant.mapper.NotificationMapper;
import com.financial.assistant.service.NotificationService;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class NotificationServiceImpl implements NotificationService {

  private static final int MAX_PAGE_SIZE = 100;

  private final NotificationMapper notificationMapper;

  @Override
  public PageResult<NotificationView> list(Long userId, int page, int size, Boolean unreadOnly) {
    Long requiredUserId = requireUserId(userId);
    int normalizedPage = Math.max(page, 1);
    int normalizedSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);

    LambdaQueryWrapper<Notification> wrapper =
        new LambdaQueryWrapper<Notification>()
            .eq(Notification::getUserId, requiredUserId)
            .orderByDesc(Notification::getCreateTime)
            .orderByDesc(Notification::getId);
    if (Boolean.TRUE.equals(unreadOnly)) {
      wrapper.eq(Notification::getIsRead, false);
    }

    Page<Notification> result =
        notificationMapper.selectPage(new Page<>(normalizedPage, normalizedSize), wrapper);

    return new PageResult<>(
        result.getRecords().stream().map(this::toView).toList(),
        result.getTotal(),
        normalizedPage,
        normalizedSize);
  }

  @Override
  @Transactional
  public void markAsRead(Long userId, Long notificationId) {
    Long requiredUserId = requireUserId(userId);
    Notification notification =
        notificationMapper.selectOne(
            new LambdaQueryWrapper<Notification>()
                .eq(Notification::getId, notificationId)
                .eq(Notification::getUserId, requiredUserId)
                .last("LIMIT 1"));
    if (notification == null) {
      throw new BusinessException(404, ErrorKeys.NOT_FOUND, "通知不存在");
    }

    if (Boolean.TRUE.equals(notification.getIsRead())) {
      return;
    }

    notification.setIsRead(true);
    notificationMapper.updateById(notification);
  }

  @Override
  public int getUnreadCount(Long userId) {
    Long requiredUserId = requireUserId(userId);
    return Math.toIntExact(
        notificationMapper.selectCount(
            new LambdaQueryWrapper<Notification>()
                .eq(Notification::getUserId, requiredUserId)
                .eq(Notification::getIsRead, false)));
  }

  @Override
  @Transactional
  public void createNotification(Long userId, String type, String title, String content) {
    if (userId == null || isBlank(type) || isBlank(title)) {
      return;
    }

    Notification notification = new Notification();
    notification.setUserId(userId);
    notification.setType(type.trim());
    notification.setTitle(title.trim());
    notification.setContent(isBlank(content) ? null : content.trim());
    notification.setIsRead(false);
    notification.setCreateTime(LocalDateTime.now());
    notificationMapper.insert(notification);
  }

  private NotificationView toView(Notification notification) {
    return new NotificationView(
        notification.getId(),
        notification.getType(),
        notification.getTitle(),
        notification.getContent(),
        Boolean.TRUE.equals(notification.getIsRead()),
        notification.getCreateTime());
  }

  private Long requireUserId(Long userId) {
    if (userId == null) {
      throw new BusinessException(401, ErrorKeys.UNAUTHORIZED, "请先登录");
    }
    return userId;
  }

  private boolean isBlank(String value) {
    return value == null || value.isBlank();
  }
}
