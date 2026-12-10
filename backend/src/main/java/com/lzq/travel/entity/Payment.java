package com.lzq.travel.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("payment")
public class Payment {
      @TableId(type = IdType.AUTO)
private Long id; // ID
    private Long orderId; // 订单ID
    private String payNo; // 流水号
    private BigDecimal amount; // 金额
    private Integer payType; // 方式
    private Integer status; // 状态
    private LocalDateTime payTime; // 时间
}
