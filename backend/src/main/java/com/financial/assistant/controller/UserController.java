package com.financial.assistant.controller;

import com.financial.assistant.common.AuthMessages;
import com.financial.assistant.common.BusinessException;
import com.financial.assistant.common.ErrorKeys;
import com.financial.assistant.common.Result;
import com.financial.assistant.dto.FavoriteRequest;
import com.financial.assistant.dto.FavoriteView;
import com.financial.assistant.dto.LoginRequest;
import com.financial.assistant.dto.MembershipUpgradeRequest;
import com.financial.assistant.dto.MembershipUpgradeView;
import com.financial.assistant.dto.PageResult;
import com.financial.assistant.dto.SearchHistoryView;
import com.financial.assistant.dto.UserPreferenceRequest;
import com.financial.assistant.dto.UserPreferenceView;
import com.financial.assistant.entity.User;
import com.financial.assistant.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import java.util.Map;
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
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/user")
@RequiredArgsConstructor
@Validated
@Tag(name = "用户管理")
public class UserController {

  private final UserService userService;

  @PostMapping("/register")
  @Operation(summary = "用户注册")
  public Result<Void> register(@Valid @RequestBody LoginRequest request) {
    userService.register(request.getUsername(), request.getPassword());
    return Result.success(null);
  }

  @PostMapping("/login")
  @Operation(summary = "用户登录")
  public Result<Map<String, String>> login(@Valid @RequestBody LoginRequest request) {
    return Result.success(userService.login(request.getUsername(), request.getPassword()));
  }

  @GetMapping("/info")
  @Operation(summary = "获取当前用户信息")
  public Result<User> getUserInfo(HttpServletRequest request) {
    Long userId = (Long) request.getAttribute("userId");
    return Result.success(userService.getUserInfo(userId));
  }

  @GetMapping("/preferences")
  @Operation(summary = "Get user preferences")
  public Result<UserPreferenceView> getPreferences(HttpServletRequest request) {
    Long userId = (Long) request.getAttribute("userId");
    return Result.success(userService.getPreferences(userId));
  }

  @PutMapping("/preferences")
  @Operation(summary = "Update user preferences")
  public Result<Void> updatePreferences(
      @Valid @RequestBody UserPreferenceRequest request, HttpServletRequest servletRequest) {
    Long userId = (Long) servletRequest.getAttribute("userId");
    userService.updatePreferences(userId, request);
    return Result.success(null);
  }

  @PostMapping("/membership/upgrade")
  @Operation(summary = "Create membership upgrade order")
  public Result<MembershipUpgradeView> createMembershipUpgrade(
      @Valid @RequestBody MembershipUpgradeRequest request, HttpServletRequest servletRequest) {
    Long userId = (Long) servletRequest.getAttribute("userId");
    return Result.success(userService.createMembershipUpgrade(userId, request));
  }

  @PostMapping("/import")
  @Operation(summary = "导入用户数据")
  public Result<Map<String, Object>> importData(
      @RequestParam("file") MultipartFile file,
      @RequestParam(defaultValue = "favorites") String type,
      HttpServletRequest request) {
    Long userId = (Long) request.getAttribute("userId");
    if (!"favorites".equalsIgnoreCase(type)) {
      throw new BusinessException(400, ErrorKeys.VALIDATION_ERROR, "当前仅支持 favorites 类型导入");
    }
    return Result.success(userService.importFavorites(userId, file));
  }

  @PostMapping("/favorite")
  @Operation(summary = "添加收藏")
  public Result<Void> addFavorite(
      HttpServletRequest request, @Valid @RequestBody FavoriteRequest favoriteRequest) {
    Long userId = (Long) request.getAttribute("userId");
    userService.addFavorite(userId, favoriteRequest.getStockCode(), favoriteRequest.getStockName());
    return Result.success(null);
  }

  @DeleteMapping("/favorite/{stockCode}")
  @Operation(summary = "取消收藏")
  public Result<Void> removeFavorite(
      HttpServletRequest request,
      @PathVariable
          @Pattern(regexp = "^\\d{6}$", message = AuthMessages.STOCK_CODE_INVALID)
          @Parameter(description = "股票代码")
          String stockCode) {
    Long userId = (Long) request.getAttribute("userId");
    userService.removeFavorite(userId, stockCode);
    return Result.success(null);
  }

  @GetMapping("/favorites")
  @Operation(summary = "分页获取收藏列表")
  public Result<PageResult<FavoriteView>> getFavorites(
      HttpServletRequest request,
      @RequestParam(defaultValue = "1") @Parameter(description = "页码") int page,
      @RequestParam(defaultValue = "20") @Parameter(description = "每页数量") int size) {
    validatePageParams(page, size);
    Long userId = (Long) request.getAttribute("userId");
    return Result.success(userService.getFavorites(userId, page, size));
  }

  @GetMapping("/history")
  @Operation(summary = "分页获取搜索历史")
  public Result<PageResult<SearchHistoryView>> getHistory(
      HttpServletRequest request,
      @RequestParam(defaultValue = "1") @Parameter(description = "页码") int page,
      @RequestParam(defaultValue = "20") @Parameter(description = "每页数量") int size) {
    validatePageParams(page, size);
    Long userId = (Long) request.getAttribute("userId");
    return Result.success(userService.getHistory(userId, page, size));
  }

  private void validatePageParams(int page, int size) {
    if (page < 1 || size < 1) {
      throw new BusinessException(400, ErrorKeys.VALIDATION_ERROR, "分页参数不合法");
    }
  }
}
