package com.financial.assistant.controller;

import com.financial.assistant.common.Result;
import com.financial.assistant.dto.MarketIndexView;
import com.financial.assistant.dto.SectorHotView;
import com.financial.assistant.service.MarketService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/market")
@RequiredArgsConstructor
@Validated
@Tag(name = "市场行情")
public class MarketController {

  private final MarketService marketService;

  @GetMapping("/indices")
  @Operation(summary = "获取市场指数行情")
  public Result<List<MarketIndexView>> getMarketIndices() {
    return Result.success(marketService.getMarketIndices());
  }

  @GetMapping("/sectors/hot")
  @Operation(summary = "获取热门板块")
  public Result<List<SectorHotView>> getHotSectors(
      @RequestParam(required = false)
          @Pattern(regexp = "^\\d{4}-\\d{2}-\\d{2}$", message = "date格式必须为yyyy-MM-dd")
          String date,
      @RequestParam(defaultValue = "5")
          @Min(value = 1, message = "limit最小为1")
          @Max(value = 20, message = "limit最大为20")
          Integer limit) {
    return Result.success(marketService.getHotSectors(date, limit));
  }
}
