package com.financial.assistant.service;

import com.financial.assistant.dto.CompareDataVO;
import com.financial.assistant.dto.ContentResponse;
import com.financial.assistant.dto.RadarDataVO;

public interface CompareService {

  CompareDataVO getCompareData(String codeA, String codeB);

  RadarDataVO getRadarData(String codeA, String codeB);

  ContentResponse getAICompareAnalysis(String codeA, String codeB);
}
