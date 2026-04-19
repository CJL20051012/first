package com.financial.assistant.service;

import com.financial.assistant.dto.PageResult;
import com.financial.assistant.dto.ReportSnapshotDetailView;
import com.financial.assistant.dto.ReportSnapshotView;
import com.financial.assistant.dto.ResearchDraftRequest;
import com.financial.assistant.dto.ResearchDraftView;
import com.financial.assistant.dto.ResearchReport;

public interface ResearchService {

  ResearchReport getResearchReport(String stockCode, Integer year);

  void saveReport(Long userId, String stockCode, Integer year, ResearchReport report);

  PageResult<ReportSnapshotView> getSavedReports(Long userId, int page, int size);

  PageResult<ReportSnapshotView> getSavedReports(Long userId, int page, int size, String keyword);

  PageResult<ReportSnapshotView> getSavedReports(
      Long userId, int page, int size, String keyword, Integer year);

  PageResult<ReportSnapshotView> getSavedReports(
      Long userId, int page, int size, String keyword, Integer year, String sort);

  PageResult<ReportSnapshotView> getSavedReports(
      Long userId, int page, int size, String keyword, Integer year, String sort, Integer recentDays);

  ReportSnapshotDetailView getSavedReport(Long userId, Long reportId);

  ResearchDraftView createDraft(Long userId, ResearchDraftRequest request);

  PageResult<ResearchDraftView> getDrafts(Long userId, int page, int size);

  ResearchDraftView getDraft(Long userId, Long draftId);

  void updateDraft(Long userId, Long draftId, ResearchDraftRequest request);

  void deleteDraft(Long userId, Long draftId);
}
