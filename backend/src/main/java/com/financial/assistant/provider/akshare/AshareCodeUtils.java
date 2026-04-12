package com.financial.assistant.provider.akshare;

public final class AshareCodeUtils {

  private AshareCodeUtils() {}

  public static String toSymbol(String code) {
    return normalizeCode(code);
  }

  public static String toExchangeCode(String code) {
    String normalized = normalizeCode(code);
    if (normalized.startsWith("6") || normalized.startsWith("9")) {
      return normalized + ".SH";
    }
    if (normalized.startsWith("0") || normalized.startsWith("2") || normalized.startsWith("3")) {
      return normalized + ".SZ";
    }
    if (normalized.startsWith("4") || normalized.startsWith("8")) {
      return normalized + ".BJ";
    }
    throw new IllegalArgumentException("Unsupported stock code: " + code);
  }

  public static String toCode(String exchangeCode) {
    if (exchangeCode == null || exchangeCode.isBlank()) {
      throw new IllegalArgumentException("exchangeCode must not be blank");
    }
    int separatorIndex = exchangeCode.indexOf('.');
    return separatorIndex > 0 ? exchangeCode.substring(0, separatorIndex) : normalizeCode(exchangeCode);
  }

  public static String exchange(String code) {
    String normalized = normalizeCode(code);
    if (normalized.startsWith("6") || normalized.startsWith("9")) {
      return "SSE";
    }
    if (normalized.startsWith("0") || normalized.startsWith("2") || normalized.startsWith("3")) {
      return "SZSE";
    }
    if (normalized.startsWith("4") || normalized.startsWith("8")) {
      return "BSE";
    }
    throw new IllegalArgumentException("Unsupported stock code: " + code);
  }

  public static String market(String code) {
    String normalized = normalizeCode(code);
    if (normalized.startsWith("688")) {
      return "科创板";
    }
    if (normalized.startsWith("300") || normalized.startsWith("301")) {
      return "创业板";
    }
    if (normalized.startsWith("8") || normalized.startsWith("4")) {
      return "北交所";
    }
    return "主板";
  }

  private static String normalizeCode(String code) {
    String normalized = code == null ? "" : code.trim();
    if (!normalized.matches("^\\d{6}$")) {
      throw new IllegalArgumentException("Stock code must be a 6-digit A-share code: " + code);
    }
    return normalized;
  }
}
