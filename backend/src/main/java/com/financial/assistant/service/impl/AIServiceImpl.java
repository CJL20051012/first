package com.financial.assistant.service.impl;

import com.financial.assistant.dto.ContentResponse;
import com.financial.assistant.provider.AIContentProvider;
import com.financial.assistant.service.AIService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AIServiceImpl implements AIService {

  private final AIContentProvider aiContentProvider;

  @Override
  public ContentResponse getInterpretation(String stockCode, Integer year) {
    return new ContentResponse(aiContentProvider.getInterpretation(stockCode, year));
  }
}
