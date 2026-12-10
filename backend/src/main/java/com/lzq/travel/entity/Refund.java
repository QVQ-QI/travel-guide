package com.lzq.travel.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 退款申请。一笔订单同时只允许一条进行中或已通过的记录。 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("refund")
public class Refund {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String refundNo;
    private Long orderId;
    private Long userId;
    private BigDecimal amount;
    private String reason;
    private Integer status;         // 0待审核 1已退款 2已驳回
    private String rejectReason;
    private LocalDateTime applyTime;
    private LocalDateTime auditTime;
    private Long auditBy;
    private LocalDateTime refundTime;
}
