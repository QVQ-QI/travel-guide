package com.lzq.travel.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.*;
import java.time.LocalDateTime;

/** 浏览足迹：一人一内容一条，重复访问累加次数 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("browse_history")
public class BrowseHistory {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private Integer targetType; // 1 攻略 2 景点
    private Long targetId;
    private LocalDateTime visitTime;
    private Integer visitCount;
}
