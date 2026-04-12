package com.financial.assistant.provider;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.financial.assistant.provider.akshare.AshareCodeUtils;
import org.junit.jupiter.api.Test;

class AshareCodeUtilsTest {

  @Test
  void convertsAshareCodesToExchangeCode() {
    assertThat(AshareCodeUtils.toExchangeCode("600519")).isEqualTo("600519.SH");
    assertThat(AshareCodeUtils.toExchangeCode("000858")).isEqualTo("000858.SZ");
    assertThat(AshareCodeUtils.toExchangeCode("430047")).isEqualTo("430047.BJ");
  }

  @Test
  void convertsExchangeCodeBackToPlainCode() {
    assertThat(AshareCodeUtils.toCode("600519.SH")).isEqualTo("600519");
    assertThat(AshareCodeUtils.toCode("000858.SZ")).isEqualTo("000858");
  }

  @Test
  void derivesMarketMetadata() {
    assertThat(AshareCodeUtils.exchange("600519")).isEqualTo("SSE");
    assertThat(AshareCodeUtils.market("688001")).isEqualTo("科创板");
    assertThat(AshareCodeUtils.market("300750")).isEqualTo("创业板");
    assertThat(AshareCodeUtils.market("830799")).isEqualTo("北交所");
  }

  @Test
  void rejectsInvalidCodes() {
    assertThatThrownBy(() -> AshareCodeUtils.toExchangeCode("700"))
        .isInstanceOf(IllegalArgumentException.class);
  }
}
