package com.lzq.travel.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("cart_item")
public class CartItem {
      @TableId(type = IdType.AUTO)
private Long id; // ID
    private Long userId; // 用户ID
    private Long productId; // 产品ID
    private Integer quantity; // 数量
    private Integer selected; // 选中
    private LocalDateTime createTime; // 时间
}
