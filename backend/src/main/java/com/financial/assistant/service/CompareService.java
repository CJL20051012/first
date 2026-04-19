package com.financial.assistant.service;

import com.financial.assistant.dto.CompareDataVO;
import com.financial.assistant.dto.ContentResponse;
import com.financial.assistant.dto.RadarDataVO;

public interface CompareService {

  CompareDataVO getCompareData(String codeA, String codeB, Integer year);

  RadarDataVO getRadarData(String codeA, String codeB, Integer year);

  ContentResponse getAICompareAnalysis(String codeA, String codeB, Integer year);

  ContentResponse getDetailedCompareReport(String codeA, String codeB, Integer year);
}
