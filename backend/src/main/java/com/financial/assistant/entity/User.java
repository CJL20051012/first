package com.financial.assistant.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("t_user")
public class User {

  @TableId(type = IdType.AUTO)
  private Long id;

  private String username;

  private String password;

  private String nickname;

  private String avatar;

  private String role;

  private LocalDateTime createTime;

  private LocalDateTime updateTime;
}
