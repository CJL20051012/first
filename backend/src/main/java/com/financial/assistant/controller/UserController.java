package com.financial.assistant.controller;

import com.financial.assistant.common.Result;
import com.financial.assistant.dto.FavoriteRequest;
import com.financial.assistant.dto.LoginRequest;
import com.financial.assistant.entity.Favorite;
import com.financial.assistant.entity.SearchHistory;
import com.financial.assistant.entity.User;
import com.financial.assistant.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/user")
@RequiredArgsConstructor
@Validated
public class UserController {

  private final UserService userService;

  @PostMapping("/register")
  public Result<Void> register(@Valid @RequestBody LoginRequest request) {
    userService.register(request.getUsername(), request.getPassword());
    return Result.success(null);
  }

  @PostMapping("/login")
  public Result<Map<String, String>> login(@Valid @RequestBody LoginRequest request) {
    return Result.success(userService.login(request.getUsername(), request.getPassword()));
  }

  @GetMapping("/info")
  public Result<User> getUserInfo(HttpServletRequest request) {
    Long userId = (Long) request.getAttribute("userId");
    return Result.success(userService.getUserInfo(userId));
  }

  @PostMapping("/favorite")
  public Result<Void> addFavorite(
      HttpServletRequest request, @Valid @RequestBody FavoriteRequest favoriteRequest) {
    Long userId = (Long) request.getAttribute("userId");
    userService.addFavorite(userId, favoriteRequest.getStockCode(), favoriteRequest.getStockName());
    return Result.success(null);
  }

  @DeleteMapping("/favorite/{stockCode}")
  public Result<Void> removeFavorite(
      HttpServletRequest request,
      @PathVariable @Pattern(regexp = "^\\d{6}$", message = "股票代码必须为 6 位数字") String stockCode) {
    Long userId = (Long) request.getAttribute("userId");
    userService.removeFavorite(userId, stockCode);
    return Result.success(null);
  }

  @GetMapping("/favorites")
  public Result<List<Favorite>> getFavorites(HttpServletRequest request) {
    Long userId = (Long) request.getAttribute("userId");
    return Result.success(userService.getFavorites(userId));
  }

  @GetMapping("/history")
  public Result<List<SearchHistory>> getHistory(HttpServletRequest request) {
    Long userId = (Long) request.getAttribute("userId");
    return Result.success(userService.getHistory(userId));
  }
}
