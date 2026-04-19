package com.financial.assistant.config;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.financial.assistant.entity.User;
import com.financial.assistant.mapper.UserMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

class AdminAccountInitializerTest {

  @Mock private UserMapper userMapper;

  private AppAdminProperties properties;
  private AdminAccountInitializer initializer;

  @BeforeEach
  void setUp() {
    MockitoAnnotations.openMocks(this);
    properties = new AppAdminProperties();
    initializer = new AdminAccountInitializer(properties, userMapper);
  }

  @Test
  void createsSeedAdminWhenEnabledAndMissing() throws Exception {
    properties.setEnabled(true);
    properties.setUsername("admin");
    properties.setPassword("VerySecureAdminPass123!");
    properties.setNickname("系统管理员");
    when(userMapper.selectOne(any())).thenReturn(null);

    initializer.run(null);

    verify(userMapper).insert(any(User.class));
  }

  @Test
  void updatesSeedAdminWhenUserAlreadyExists() throws Exception {
    properties.setEnabled(true);
    properties.setUsername("admin");
    properties.setPassword("VerySecureAdminPass123!");
    properties.setNickname("系统管理员");
    User existing = new User();
    existing.setId(7L);
    existing.setUsername("admin");
    when(userMapper.selectOne(any())).thenReturn(existing);

    initializer.run(null);

    verify(userMapper).updateById(any(User.class));
    verify(userMapper, never()).insert(any(User.class));
  }

  @Test
  void rejectsPlaceholderPassword() {
    properties.setEnabled(true);
    properties.setUsername("admin");
    properties.setPassword("change-me");

    assertThatThrownBy(() -> initializer.run(null)).isInstanceOf(IllegalStateException.class);
  }
}
