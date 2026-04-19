package com.financial.assistant.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.financial.assistant.dto.NotificationView;
import com.financial.assistant.dto.PageResult;
import com.financial.assistant.entity.Notification;
import com.financial.assistant.mapper.NotificationMapper;
import com.financial.assistant.service.impl.NotificationServiceImpl;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class NotificationServiceImplTest {

  @Mock private NotificationMapper notificationMapper;

  @InjectMocks private NotificationServiceImpl notificationService;

  @Test
  void listShouldReturnPagedNotifications() {
    Page<Notification> page = new Page<>(1, 10);
    page.setRecords(
        List.of(
            buildNotification(
                1L,
                7001L,
                "report_ready",
                "贵州茅台 研报已保存",
                "您的研报快照已成功保存",
                false,
                LocalDateTime.of(2026, 4, 17, 11, 5))));
    page.setTotal(1);

    when(notificationMapper.selectPage(any(Page.class), any())).thenReturn(page);

    PageResult<NotificationView> result = notificationService.list(7001L, 1, 10, false);

    assertEquals(1, result.getRecords().size());
    assertEquals(1L, result.getTotal());
    assertEquals("report_ready", result.getRecords().get(0).getType());
    assertFalse(result.getRecords().get(0).getIsRead());
  }

  @Test
  void markAsReadShouldUpdateNotificationStatus() {
    Notification notification =
        buildNotification(
            8L,
            7002L,
            "system",
            "系统提示",
            "内容",
            false,
            LocalDateTime.of(2026, 4, 17, 9, 30));

    when(notificationMapper.selectOne(any())).thenReturn(notification);

    notificationService.markAsRead(7002L, 8L);

    ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
    verify(notificationMapper).updateById(captor.capture());
    assertTrue(captor.getValue().getIsRead());
  }

  @Test
  void createNotificationAndUnreadCountShouldUseMapper() {
    when(notificationMapper.selectCount(any())).thenReturn(3L);

    notificationService.createNotification(7003L, "sync_complete", "同步完成", "数据已更新");
    int unreadCount = notificationService.getUnreadCount(7003L);

    ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
    verify(notificationMapper).insert(captor.capture());
    assertEquals(7003L, captor.getValue().getUserId());
    assertEquals("sync_complete", captor.getValue().getType());
    assertEquals("同步完成", captor.getValue().getTitle());
    assertFalse(captor.getValue().getIsRead());
    assertEquals(3, unreadCount);
  }

  private Notification buildNotification(
      Long id,
      Long userId,
      String type,
      String title,
      String content,
      boolean isRead,
      LocalDateTime createTime) {
    Notification notification = new Notification();
    notification.setId(id);
    notification.setUserId(userId);
    notification.setType(type);
    notification.setTitle(title);
    notification.setContent(content);
    notification.setIsRead(isRead);
    notification.setCreateTime(createTime);
    return notification;
  }
}
