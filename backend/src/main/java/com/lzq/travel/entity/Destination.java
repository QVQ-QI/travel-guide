package com.lzq.travel.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("destination")
public class Destination {
      @TableId(type = IdType.AUTO)
private Long id; // ID
    private String name; // 名称
    private String province; // 省份
    private String city; // 城市
    private String description; // 介绍
    private String coverImage; // 封面
    private Integer hotLevel; // 热度
    private Integer status; // 状态
}
