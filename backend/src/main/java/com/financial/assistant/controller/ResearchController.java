package com.financial.assistant.controller;

import com.financial.assistant.common.Result;
import com.financial.assistant.dto.PageResult;
import com.financial.assistant.dto.ReportSnapshotDetailView;
import com.financial.assistant.dto.ReportSnapshotView;
import com.financial.assistant.dto.ResearchDraftRequest;
import com.financial.assistant.dto.ResearchDraftView;
import com.financial.assistant.dto.ResearchNoteRequest;
import com.financial.assistant.dto.ResearchNoteView;
import com.financial.assistant.dto.ResearchReport;
import com.financial.assistant.dto.SaveReportRequest;
import com.financial.assistant.service.ResearchService;
import com.financial.assistant.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/research")
@RequiredArgsConstructor
@Validated
@Tag(name = "研究工作台")
public class ResearchController {

  private final ResearchService researchService;
  private final UserService userService;

  @GetMapping("/report/{code}")
  @Operation(summary = "生成个股结构化研究报告")
  public Result<ResearchReport> getResearchReport(
      @PathVariable
          @Pattern(regexp = "^\\d{6}$", message = "股票代码必须是 6 位数字")
          @Parameter(description = "股票代码")
          String code,
      @RequestParam(required = false)
          @Min(value = 2000, message = "年份不能早于 2000")
          @Max(value = 2100, message = "年份不能晚于 2100")
          @Parameter(description = "年度")
          Integer year) {
    return Result.success(researchService.getResearchReport(code, year));
  }

  @PostMapping("/report/save")
  @Operation(summary = "保存研究报告快照")
  public Result<Void> saveReport(
      HttpServletRequest request, @Valid @RequestBody SaveReportRequest saveReportRequest) {
    Long userId = (Long) request.getAttribute("userId");
    researchService.saveReport(
        userId,
        saveReportRequest.getStockCode(),
        saveReportRequest.getYear(),
        saveReportRequest.getReport());
    return Result.success(null);
  }

  @GetMapping("/reports")
  @Operation(summary = "分页获取已保存的研究报告")
  public Result<PageResult<ReportSnapshotView>> getReports(
      HttpServletRequest request,
      @RequestParam(defaultValue = "1") @Parameter(description = "页码") int page,
      @RequestParam(defaultValue = "20") @Parameter(description = "每页数量") int size,
      @RequestParam(required = false) @Parameter(description = "股票代码、名称或摘要关键词") String keyword,
      @RequestParam(required = false)
          @Min(value = 2000, message = "年份不能早于 2000")
          @Max(value = 2100, message = "年份不能晚于 2100")
          @Parameter(description = "报告年份")
          Integer year,
      @RequestParam(defaultValue = "created_desc") @Parameter(description = "排序方式") String sort,
      @RequestParam(required = false)
          @Min(value = 1, message = "最近天数必须大于等于 1")
          @Max(value = 365, message = "最近天数不能超过 365")
          @Parameter(description = "只看最近 N 天")
          Integer recentDays) {
    Long userId = (Long) request.getAttribute("userId");
    return Result.success(
        researchService.getSavedReports(userId, page, size, keyword, year, sort, recentDays));
  }

  @GetMapping("/reports/{id}")
  @Operation(summary = "获取已保存研究报告快照详情")
  public Result<ReportSnapshotDetailView> getReportDetail(
      HttpServletRequest request,
      @PathVariable @Min(value = 1, message = "报告 ID 必须大于等于 1") Long id) {
    Long userId = (Long) request.getAttribute("userId");
    return Result.success(researchService.getSavedReport(userId, id));
  }

  @PostMapping("/drafts")
  @Operation(summary = "创建研报草稿")
  public Result<ResearchDraftView> createDraft(
      HttpServletRequest request, @Valid @RequestBody ResearchDraftRequest draftRequest) {
    Long userId = (Long) request.getAttribute("userId");
    return Result.success(researchService.createDraft(userId, draftRequest));
  }

  @GetMapping("/drafts")
  @Operation(summary = "分页获取研报草稿")
  public Result<PageResult<ResearchDraftView>> getDrafts(
      HttpServletRequest request,
      @RequestParam(defaultValue = "1") @Parameter(description = "页码") int page,
      @RequestParam(defaultValue = "20") @Parameter(description = "每页数量") int size) {
    Long userId = (Long) request.getAttribute("userId");
    return Result.success(researchService.getDrafts(userId, page, size));
  }

  @GetMapping("/drafts/{id}")
  @Operation(summary = "获取研报草稿详情")
  public Result<ResearchDraftView> getDraft(
      HttpServletRequest request,
      @PathVariable @Min(value = 1, message = "草稿 ID 必须大于等于 1") Long id) {
    Long userId = (Long) request.getAttribute("userId");
    return Result.success(researchService.getDraft(userId, id));
  }

  @PutMapping("/drafts/{id}")
  @Operation(summary = "更新研报草稿")
  public Result<Void> updateDraft(
      HttpServletRequest request,
      @PathVariable @Min(value = 1, message = "草稿 ID 必须大于等于 1") Long id,
      @Valid @RequestBody ResearchDraftRequest draftRequest) {
    Long userId = (Long) request.getAttribute("userId");
    researchService.updateDraft(userId, id, draftRequest);
    return Result.success(null);
  }

  @DeleteMapping("/drafts/{id}")
  @Operation(summary = "删除研报草稿")
  public Result<Void> deleteDraft(
      HttpServletRequest request,
      @PathVariable @Min(value = 1, message = "草稿 ID 必须大于等于 1") Long id) {
    Long userId = (Long) request.getAttribute("userId");
    researchService.deleteDraft(userId, id);
    return Result.success(null);
  }

  @GetMapping("/note/{stockCode}")
  @Operation(summary = "获取观察池备注、标签和研究状态")
  public Result<ResearchNoteView> getResearchNote(
      HttpServletRequest request,
      @PathVariable
          @Pattern(regexp = "^\\d{6}$", message = "股票代码必须是 6 位数字")
          @Parameter(description = "股票代码")
          String stockCode) {
    Long userId = (Long) request.getAttribute("userId");
    return Result.success(userService.getResearchNote(userId, stockCode));
  }

  @PostMapping("/note")
  @Operation(summary = "保存观察池备注、标签和研究状态")
  public Result<Void> saveResearchNote(
      HttpServletRequest request, @Valid @RequestBody ResearchNoteRequest noteRequest) {
    Long userId = (Long) request.getAttribute("userId");
    userService.saveResearchNote(
        userId,
        noteRequest.getStockCode(),
        noteRequest.getTags(),
        noteRequest.getNote(),
        noteRequest.getResearchStatus());
    return Result.success(null);
  }
}
