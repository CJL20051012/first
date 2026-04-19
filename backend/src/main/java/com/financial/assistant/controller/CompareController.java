package com.financial.assistant.controller;

import com.financial.assistant.common.Result;
import com.financial.assistant.dto.CompareDataVO;
import com.financial.assistant.dto.CompareRequest;
import com.financial.assistant.dto.ContentResponse;
import com.financial.assistant.dto.RadarDataVO;
import com.financial.assistant.service.CompareService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/compare")
@RequiredArgsConstructor
@Tag(name = "财报对比")
public class CompareController {

  private final CompareService compareService;

  @PostMapping("/analyze")
  @Operation(summary = "获取双股对比核心指标")
  public Result<CompareDataVO> analyze(@Valid @RequestBody CompareRequest request) {
    return Result.success(
        compareService.getCompareData(request.getCodeA(), request.getCodeB(), request.getYear()));
  }

  @PostMapping("/radar")
  @Operation(summary = "获取双股对比雷达图")
  public Result<RadarDataVO> radar(@Valid @RequestBody CompareRequest request) {
    return Result.success(
        compareService.getRadarData(request.getCodeA(), request.getCodeB(), request.getYear()));
  }

  @PostMapping("/ai-analysis")
  @Operation(summary = "获取双股对比 AI 结论")
  public Result<ContentResponse> aiAnalysis(@Valid @RequestBody CompareRequest request) {
    return Result.success(
        compareService.getAICompareAnalysis(
            request.getCodeA(), request.getCodeB(), request.getYear()));
  }

  @PostMapping("/detailed-report")
  @Operation(summary = "鐢熸垚鍙岃偂瀵规瘮璇︾粏鎶ュ憡")
  public Result<ContentResponse> detailedReport(@Valid @RequestBody CompareRequest request) {
    return Result.success(
        compareService.getDetailedCompareReport(
            request.getCodeA(), request.getCodeB(), request.getYear()));
  }
}
