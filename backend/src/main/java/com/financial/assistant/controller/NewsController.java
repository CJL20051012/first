package com.financial.assistant.controller;

import com.financial.assistant.common.Result;
import com.financial.assistant.dto.FinancialNewsView;
import com.financial.assistant.dto.PageResult;
import com.financial.assistant.service.NewsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/news")
@RequiredArgsConstructor
@Validated
@Tag(name = "财经快讯")
public class NewsController {

  private final NewsService newsService;

  @GetMapping("/financial")
  @Operation(summary = "分页获取财经快讯")
  public Result<PageResult<FinancialNewsView>> getFinancialNews(
      @RequestParam(required = false) @Size(max = 100, message = "keyword长度不能超过100") String keyword,
      @RequestParam(defaultValue = "1") @Min(value = 1, message = "page最小为1") Integer page,
      @RequestParam(defaultValue = "10")
          @Min(value = 1, message = "size最小为1")
          @Max(value = 100, message = "size最大为100")
          Integer size) {
    return Result.success(newsService.getFinancialNews(keyword, page, size));
  }
}
