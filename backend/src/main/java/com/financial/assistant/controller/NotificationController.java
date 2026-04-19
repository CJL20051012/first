package com.financial.assistant.controller;

import com.financial.assistant.common.Result;
import com.financial.assistant.dto.NotificationView;
import com.financial.assistant.dto.PageResult;
import com.financial.assistant.service.NotificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
@Validated
@Tag(name = "通知系统")
public class NotificationController {

  private final NotificationService notificationService;

  @GetMapping
  @Operation(summary = "分页查询通知列表")
  public Result<PageResult<NotificationView>> list(
      @RequestParam(defaultValue = "1") @Min(value = 1, message = "page最小为1") Integer page,
      @RequestParam(defaultValue = "10")
          @Min(value = 1, message = "size最小为1")
          @Max(value = 100, message = "size最大为100")
          Integer size,
      @RequestParam(required = false) Boolean unreadOnly,
      HttpServletRequest request) {
    Long userId = (Long) request.getAttribute("userId");
    return Result.success(notificationService.list(userId, page, size, unreadOnly));
  }

  @PatchMapping("/{id}/read")
  @Operation(summary = "标记通知为已读")
  public Result<Void> markAsReadByPatch(
      @PathVariable @Min(value = 1, message = "通知ID必须大于等于1") Long id,
      HttpServletRequest request) {
    return markAsReadInternal(id, request);
  }

  @PostMapping("/{id}/read")
  @Operation(summary = "以 POST 方式标记通知为已读")
  public Result<Void> markAsReadByPost(
      @PathVariable @Min(value = 1, message = "通知ID必须大于等于1") Long id,
      HttpServletRequest request) {
    return markAsReadInternal(id, request);
  }

  private Result<Void> markAsReadInternal(Long id, HttpServletRequest request) {
    Long userId = (Long) request.getAttribute("userId");
    notificationService.markAsRead(userId, id);
    return Result.success(null);
  }

  @GetMapping("/unread-count")
  @Operation(summary = "获取未读通知数量")
  public Result<Integer> getUnreadCount(HttpServletRequest request) {
    Long userId = (Long) request.getAttribute("userId");
    return Result.success(notificationService.getUnreadCount(userId));
  }
}
