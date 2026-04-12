package com.financial.assistant.service;

import com.financial.assistant.dto.ContentResponse;

public interface AIService {

  ContentResponse getInterpretation(String stockCode, Integer year);
}
