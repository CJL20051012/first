package com.financial.assistant.service;

import com.financial.assistant.dto.AISignalView;
import com.financial.assistant.dto.ContentResponse;
import java.util.List;

public interface AIService {

  ContentResponse getInterpretation(String stockCode, Integer year);

  List<AISignalView> getSignals(Integer limit);
}
