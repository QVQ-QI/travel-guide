package com.lzq.travel.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("like_record")
public class LikeRecord {
      @TableId(type = IdType.AUTO)
private Long id; // ID
    private Long userId; // 用户ID
    private Integer targetType; // 目标类型
    private Long targetId; // 目标ID
    private LocalDateTime createTime; // 时间
}
