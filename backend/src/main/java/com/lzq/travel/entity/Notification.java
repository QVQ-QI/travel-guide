package com.lzq.travel.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.*;
import java.time.LocalDateTime;

/**
 * 站内消息。type 取值：
 * LIKE 点赞攻略 / COMMENT 评论攻略 / REPLY 回复评论 /
 * FOLLOW 新粉丝 / AUDIT 攻略审核结果 / REVIEW 评价被回复
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("notification")
public class Notification {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;      // 接收者
    private Long actorId;     // 触发者，系统消息为 null
    private String type;
    private String title;
    private String content;
    private String targetType; // GUIDE / SPOT / USER / REVIEW
    private Long targetId;
    private Integer isRead;
    private LocalDateTime createTime;
}
