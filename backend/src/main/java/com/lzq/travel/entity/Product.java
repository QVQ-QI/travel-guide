package com.lzq.travel.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("product")
public class Product {
      @TableId(type = IdType.AUTO)
private Long id; // ID
    private Integer productType; // 类型
    private String name; // 名称
    private Long spotId; // 景点ID
    private String description; // 描述
    private String coverImage; // 封面
    private BigDecimal price; // 售价
    private BigDecimal originalPrice; // 原价
    private Integer stock; // 库存
    private Integer sales; // 销量
    private String useRule; // 使用说明
    private Integer status; // 状态
    private LocalDateTime createTime; // 创建时间
}
