package com.lzq.travel.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("role")
public class Role {
      @TableId(type = IdType.AUTO)
private Long id; // ID
    private String roleName; // 角色名
    private String roleCode; // 编码
    private String description; // 描述
    private Integer status; // 状态
}
