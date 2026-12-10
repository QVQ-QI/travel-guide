package com.lzq.travel.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("user_role")
public class UserRole {
      @TableId(type = IdType.AUTO)
private Long id; // ID
    private Long userId; // 用户ID
    private Long roleId; // 角色ID
}
