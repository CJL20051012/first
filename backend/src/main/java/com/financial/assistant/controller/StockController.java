package com.financial.assistant.controller;

import com.financial.assistant.common.Result;
import com.financial.assistant.dto.PageResult;
import com.financial.assistant.dto.StockFinancialDataResponse;
import com.financial.assistant.dto.StockFinancialTrendItem;
import com.financial.assistant.dto.StockScreenerQuery;
import com.financial.assistant.entity.StockBasic;
import com.financial.assistant.service.StockService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/stock")
@RequiredArgsConstructor
@Validated
@Tag(name = "股票数据")
public class StockController {

  private final StockService stockService;

  @GetMapping("/list")
  @Operation(summary = "获取股票列表")
  public Result<List<StockBasic>> getStockList() {
    return Result.success(stockService.getStockList());
  }

  @GetMapping("/detail/{code}")
  @Operation(summary = "获取股票详情")
  public Result<StockBasic> getStockDetail(
      @PathVariable @Pattern(regexp = "^\\d{6}$", message = "股票代码必须是 6 位数字") String code) {
    return Result.success(stockService.getStockDetail(code));
  }

  @GetMapping("/financial/{code}")
  @Operation(summary = "获取单年财务数据")
  public Result<StockFinancialDataResponse> getFinancialData(
      @PathVariable @Pattern(regexp = "^\\d{6}$", message = "股票代码必须是 6 位数字") String code,
      @RequestParam Integer year) {
    return Result.success(stockService.getFinancialData(code, year));
  }

  @GetMapping("/financial-trend/{code}")
  @Operation(summary = "获取财务趋势数据")
  public Result<List<StockFinancialTrendItem>> getFinancialTrend(
      @PathVariable @Pattern(regexp = "^\\d{6}$", message = "股票代码必须是 6 位数字") String code) {
    return Result.success(stockService.getFinancialTrend(code));
  }

  @GetMapping("/search")
  @Operation(summary = "搜索股票")
  public Result<List<StockBasic>> searchStocks(
      @RequestParam @Size(max = 50, message = "关键词长度不能超过 50 个字符") String keyword,
      HttpServletRequest request) {
    Long userId = (Long) request.getAttribute("userId");
    return Result.success(stockService.searchStocks(keyword, userId));
  }

  @GetMapping("/screener")
  @Operation(summary = "智能选股筛选")
  public Result<PageResult<StockBasic>> screenStocks(@Valid @ModelAttribute StockScreenerQuery query) {
    return Result.success(stockService.screenStocks(query));
  }
}
