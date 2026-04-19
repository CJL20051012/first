package com.financial.assistant.controller;

import com.financial.assistant.common.Result;
import com.financial.assistant.dto.PageResult;
import com.financial.assistant.dto.SearchViewpointQuery;
import com.financial.assistant.dto.ViewpointView;
import com.financial.assistant.service.SearchService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/search")
@RequiredArgsConstructor
@Validated
@Tag(name = "搜索扩展")
public class SearchController {

  private final SearchService searchService;

  @GetMapping("/viewpoints")
  @Operation(summary = "搜索相关观点")
  public Result<PageResult<ViewpointView>> searchViewpoints(
      @Valid @ModelAttribute SearchViewpointQuery query, HttpServletRequest request) {
    Long userId = (Long) request.getAttribute("userId");
    return Result.success(searchService.searchViewpoints(query, userId));
  }
}
