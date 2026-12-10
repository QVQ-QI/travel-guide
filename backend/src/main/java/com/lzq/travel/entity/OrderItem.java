package com.lzq.travel.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.*;
import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("order_item")
public class OrderItem {
      @TableId(type = IdType.AUTO)
private Long id; // ID
    private Long orderId; // 订单ID
    private Long productId; // 产品ID
    private String productName; // 快照名称
    private String productImage; // 快照图片
    private BigDecimal price; // 快照单价
    private Integer quantity; // 数量
    private BigDecimal subtotal; // 小计
}
