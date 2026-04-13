package com.financial.assistant.service;

import com.financial.assistant.dto.PageResult;
import com.financial.assistant.dto.ReportSnapshotDetailView;
import com.financial.assistant.dto.ReportSnapshotView;
import com.financial.assistant.dto.ResearchReport;

public interface ResearchService {

  ResearchReport getResearchReport(String stockCode, Integer year);

  void saveReport(Long userId, String stockCode, Integer year, ResearchReport report);

  PageResult<ReportSnapshotView> getSavedReports(Long userId, int page, int size);

  PageResult<ReportSnapshotView> getSavedReports(Long userId, int page, int size, String keyword);

  ReportSnapshotDetailView getSavedReport(Long userId, Long reportId);
}
