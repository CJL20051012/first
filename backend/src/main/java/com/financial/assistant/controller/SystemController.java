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
@RequestMapping("/api/system")
@RequiredArgsConstructor
@Tag(name = "\u7cfb\u7edf\u72b6\u6001")
public class SystemController {

  private final SystemStatusService systemStatusService;
  private final UserService userService;

  @GetMapping("/sync-status")
  @Deprecated
  @Operation(summary = "\u83b7\u53d6\u540c\u6b65\u4efb\u52a1\u72b6\u6001\u4e0e\u7edf\u8ba1\u6458\u8981\uff08\u5df2\u5e9f\u5f03\uff0c\u8bf7\u4f7f\u7528 /api/admin/system/sync-status\uff09")
  public Result<SystemSyncStatusResponse> getSyncStatus(HttpServletRequest request) {
    userService.requireAdmin((Long) request.getAttribute("userId"));
    return Result.success(systemStatusService.getSyncStatus());
  }
}
