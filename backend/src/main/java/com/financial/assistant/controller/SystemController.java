package com.financial.assistant.controller;

import com.financial.assistant.common.Result;
import com.financial.assistant.dto.SystemSyncStatusResponse;
import com.financial.assistant.service.SystemStatusService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/system")
@RequiredArgsConstructor
@Tag(name = "系统状态")
public class SystemController {

  private final SystemStatusService systemStatusService;

  @GetMapping("/sync-status")
  @Operation(summary = "获取同步任务状态与统计摘要")
  public Result<SystemSyncStatusResponse> getSyncStatus() {
    return Result.success(systemStatusService.getSyncStatus());
  }
}
