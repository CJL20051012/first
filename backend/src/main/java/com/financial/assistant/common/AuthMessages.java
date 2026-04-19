package com.financial.assistant.common;

public final class AuthMessages {

  public static final String USERNAME_ALREADY_REGISTERED = "该用户名已被注册";
  public static final String INVALID_USERNAME_OR_PASSWORD = "用户名或密码错误";
  public static final String USER_NOT_FOUND = "未找到用户信息";
  public static final String MISSING_TOKEN = "未提供认证令牌";
  public static final String INVALID_TOKEN_FORMAT = "认证令牌格式无效";
  public static final String TOKEN_EXPIRED = "登录已过期，请重新登录";
  public static final String AUTH_FAILED = "认证失败，请重新登录";
  public static final String REQUEST_VALIDATION_FAILED = "请求参数校验失败";
  public static final String INVALID_REQUEST_BODY = "请求体格式错误";
  public static final String INTERNAL_SERVER_ERROR = "服务器内部错误";
  public static final String USERNAME_REQUIRED = "用户名不能为空";
  public static final String USERNAME_TOO_LONG = "用户名长度不能超过 50 个字符";
  public static final String PASSWORD_REQUIRED = "密码不能为空";
  public static final String PASSWORD_TOO_LONG = "密码长度不能超过 100 个字符";
  public static final String STOCK_CODE_REQUIRED = "股票代码不能为空";
  public static final String STOCK_CODE_INVALID = "股票代码必须是 6 位数字";
  public static final String STOCK_CODE_TOO_LONG = "股票代码长度不能超过 20 个字符";
  public static final String STOCK_NAME_REQUIRED = "股票名称不能为空";
  public static final String STOCK_NAME_TOO_LONG = "股票名称长度不能超过 100 个字符";

  public static final String ACCESS_DENIED = "当前账号没有管理员权限";

  private AuthMessages() {}
}
