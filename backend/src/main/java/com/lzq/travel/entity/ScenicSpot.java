package com.lzq.travel.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.*;
import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("scenic_spot")
public class ScenicSpot {
      @TableId(type = IdType.AUTO)
private Long id; // ID
    private Long destinationId; // 目的地ID
    private String name; // 名称
    private String description; // 简介
    private String coverImage; // 封面
    private String address; // 地址
    private BigDecimal longitude; // 经度
    private BigDecimal latitude; // 纬度
    private String openTime; // 开放时间
    private BigDecimal ticketPrice; // 参考价
    private BigDecimal rating; // 评分
    private Integer reviewCount; // 评价数
    private Integer viewCount; // 浏览数
    private Integer status; // 状态
}
