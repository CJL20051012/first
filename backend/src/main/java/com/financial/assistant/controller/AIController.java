package com.financial.assistant.controller;

import com.financial.assistant.common.Result;
import com.financial.assistant.dto.AIInterpretRequest;
import com.financial.assistant.dto.ContentResponse;
import com.financial.assistant.service.AIService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
public class AIController {

  private final AIService aiService;

  @PostMapping("/interpret")
  public Result<ContentResponse> interpret(@Valid @RequestBody AIInterpretRequest request) {
    return Result.success(aiService.getInterpretation(request.getStockCode(), request.getYear()));
  }
}
