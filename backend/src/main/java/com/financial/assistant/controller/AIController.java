package com.financial.assistant.controller;

import com.financial.assistant.common.Result;
import com.financial.assistant.dto.AIInterpretRequest;
import com.financial.assistant.dto.AISignalView;
import com.financial.assistant.dto.ContentResponse;
import com.financial.assistant.service.AIService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
@Validated
public class AIController {

  private final AIService aiService;

  @GetMapping("/signals")
  public Result<List<AISignalView>> signals(
      @RequestParam(defaultValue = "4") @Min(1) @Max(10) Integer limit) {
    return Result.success(aiService.getSignals(limit));
  }

  @PostMapping("/interpret")
  public Result<ContentResponse> interpret(@Valid @RequestBody AIInterpretRequest request) {
    return Result.success(aiService.getInterpretation(request.getStockCode(), request.getYear()));
  }
}
