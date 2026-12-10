package com.lzq.travel.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("orders")
public class Order {
      @TableId(type = IdType.AUTO)
private Long id; // ID
    private String orderNo; // 订单号
    private Long userId; // 用户ID
    private BigDecimal totalAmount; // 总额
    private BigDecimal discountAmount; // 优惠
    private Long couponId; // 使用的用户券ID
    private BigDecimal payAmount; // 实付
    private Integer status; // 状态
    private String closeReason; // 关闭原因 USER/TIMEOUT/ADMIN
    private String receiverName; // 联系人
    private String receiverPhone; // 联系电话
    private LocalDate travelDate; // 出行日期
    private String remark; // 备注
    private Integer payType; // 支付方式
    private LocalDateTime payTime; // 支付时间
    private LocalDateTime createTime; // 创建时间
    private LocalDateTime updateTime; // 更新时间
}
