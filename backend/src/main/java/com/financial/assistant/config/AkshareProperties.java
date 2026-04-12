package com.financial.assistant.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "akshare")
public class AkshareProperties {

  private String pythonCommand = "python";

  private String scriptPath = "scripts/akshare_sync.py";

  private long timeoutMillis = 120000L;
}
