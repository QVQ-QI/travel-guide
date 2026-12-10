package com.lzq.travel.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.*;
import java.time.LocalDateTime;

/**
 * 票种评价：一条订单明细只允许评价一次（order_item_id 唯一索引兜底）。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("review")
public class Review {
    @TableId(type = IdType.AUTO)
    private Long id; // ID
    private Long orderId; // 订单ID
    private Long orderItemId; // 订单明细ID
    private Long userId; // 用户ID
    private Long spotId; // 景点ID
    private Long productId; // 票种ID
    private String productName; // 票种名称快照
    private Integer rating; // 总评 1-5
    private Integer scoreService; // 服务评分 1-5
    private Integer scoreValue; // 性价比评分 1-5
    private String content; // 评价内容
    private String images; // 图片，逗号分隔
    private Integer anonymous; // 是否匿名 0/1
    private Integer status; // 1 显示 / 2 已隐藏
    private String reply; // 官方回复
    private LocalDateTime replyTime; // 回复时间
    private LocalDateTime createTime; // 评价时间
}
