package com.financial.assistant.controller;

import com.financial.assistant.common.Result;
import com.financial.assistant.dto.CompareDataVO;
import com.financial.assistant.dto.CompareRequest;
import com.financial.assistant.dto.ContentResponse;
import com.financial.assistant.dto.RadarDataVO;
import com.financial.assistant.service.CompareService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/compare")
@RequiredArgsConstructor
public class CompareController {

  private final CompareService compareService;

  @PostMapping("/analyze")
  public Result<CompareDataVO> analyze(@Valid @RequestBody CompareRequest request) {
    return Result.success(compareService.getCompareData(request.getCodeA(), request.getCodeB()));
  }

  @PostMapping("/radar")
  public Result<RadarDataVO> radar(@Valid @RequestBody CompareRequest request) {
    return Result.success(compareService.getRadarData(request.getCodeA(), request.getCodeB()));
  }

  @PostMapping("/ai-analysis")
  public Result<ContentResponse> aiAnalysis(@Valid @RequestBody CompareRequest request) {
    return Result.success(
        compareService.getAICompareAnalysis(request.getCodeA(), request.getCodeB()));
  }
}
