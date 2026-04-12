package com.financial.assistant.service.impl;

import com.financial.assistant.dto.CompareDataVO;
import com.financial.assistant.dto.ContentResponse;
import com.financial.assistant.dto.RadarDataVO;
import com.financial.assistant.provider.AIContentProvider;
import com.financial.assistant.provider.CompareDataProvider;
import com.financial.assistant.service.CompareService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class CompareServiceImpl implements CompareService {

  private final CompareDataProvider compareDataProvider;
  private final AIContentProvider aiContentProvider;

  @Override
  public CompareDataVO getCompareData(String codeA, String codeB) {
    return new CompareDataVO(
        compareDataProvider.getMetrics(codeA), compareDataProvider.getMetrics(codeB));
  }

  @Override
  public RadarDataVO getRadarData(String codeA, String codeB) {
    return new RadarDataVO(
        compareDataProvider.getRadarDimensions(),
        compareDataProvider.getRadarScores(codeA),
        compareDataProvider.getRadarScores(codeB));
  }

  @Override
  public ContentResponse getAICompareAnalysis(String codeA, String codeB) {
    return new ContentResponse(aiContentProvider.getCompareAnalysis(codeA, codeB));
  }
}
