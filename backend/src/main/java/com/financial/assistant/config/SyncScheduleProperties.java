package com.financial.assistant.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "app.sync")
public class SyncScheduleProperties {

  private boolean startupEnabled = true;

  private String stockBasicsCron = "0 0 6 * * *";

  private String quoteCron = "0 0 18 * * MON-FRI";

  private String financialCron = "0 0 19 * * MON-FRI";

  private String marketIndexCron = "0 */30 9-15 * * MON-FRI";

  private String hotSectorCron = "0 30 15 * * MON-FRI";

  private String financialNewsCron = "0 0 9-17/2 * * MON-FRI";

  private int financialYears = 6;
}
