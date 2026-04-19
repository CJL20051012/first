package com.financial.assistant.controller;

import com.financial.assistant.common.Result;
import com.financial.assistant.dto.SystemSyncStatusResponse;
import com.financial.assistant.service.SystemStatusService;
import com.financial.assistant.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/system")
@RequiredArgsConstructor
@Tag(name = "管理员系统状态")
public class AdminSystemController {

  private final SystemStatusService systemStatusService;
  private final UserService userService;

  @GetMapping("/sync-status")
  @Operation(summary = "获取系统同步状态与统计摘要")
  public Result<SystemSyncStatusResponse> getSyncStatus(HttpServletRequest request) {
    userService.requireAdmin((Long) request.getAttribute("userId"));
    return Result.success(systemStatusService.getSyncStatus());
  }
}
