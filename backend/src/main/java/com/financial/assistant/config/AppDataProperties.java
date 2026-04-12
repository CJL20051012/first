package com.financial.assistant.config;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "app.data")
public class AppDataProperties {

  private String mode = "mock";

  private List<String> watchlist = new ArrayList<>(List.of("600519", "000858", "601318", "600036"));

  public boolean isRealMode() {
    return "real".equalsIgnoreCase(mode);
  }

  public List<String> getNormalizedWatchlist() {
    return watchlist.stream()
        .map(code -> code == null ? "" : code.trim())
        .filter(code -> code.matches("^\\d{6}$"))
        .distinct()
        .collect(Collectors.toList());
  }
}
