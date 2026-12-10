package com.lzq.travel.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("tag")
public class Tag {
      @TableId(type = IdType.AUTO)
private Long id; // ID
    private String tagName; // 标签名
    private Integer status; // 状态
}
