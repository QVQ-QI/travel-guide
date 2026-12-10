package com.lzq.travel.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.*;
import java.time.LocalDateTime;

/**
 * 关注关系。一行 = 一次关注，follower 关注 followee。
 * 唯一索引 uk_follow(follower_id, followee_id) 从数据库层杜绝重复关注。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("user_follow")
public class UserFollow {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long followerId; // 关注者（粉丝）
    private Long followeeId; // 被关注者（作者）
    private LocalDateTime createTime;
}
