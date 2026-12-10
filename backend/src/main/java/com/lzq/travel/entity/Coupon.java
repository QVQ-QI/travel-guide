package com.lzq.travel.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 优惠券模板。用户领到的是 user_coupon，一行一张。 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("coupon")
public class Coupon {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String name;            // 券名
    private Integer type;           // 1满减 2折扣
    private BigDecimal threshold;   // 门槛
    private BigDecimal discountValue; // 满减额 或 折扣率
    private BigDecimal maxDiscount; // 折扣券封顶
    private Integer scope;          // 0全场 1指定景点
    private Long scopeId;           // 景点ID
    private Integer total;          // 发行量，0不限
    private Integer taken;          // 已领取
    private Integer perUser;        // 每人限领
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private Integer status;         // 1可领 0停发
    private String remark;
    private LocalDateTime createTime;
}
