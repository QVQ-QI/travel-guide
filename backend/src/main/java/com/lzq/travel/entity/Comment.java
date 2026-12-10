package com.lzq.travel.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("comment")
public class Comment {
      @TableId(type = IdType.AUTO)
private Long id; // ID
    private Long guideId; // 攻略ID
    private Long userId; // 用户ID
    private Long parentId; // 父评论
    private String content; // 内容
    private Integer likeCount; // 点赞数
    private Integer status; // 状态
    private LocalDateTime createTime; // 创建时间
}
