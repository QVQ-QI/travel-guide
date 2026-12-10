package com.lzq.travel.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("guide")
public class Guide {
      @TableId(type = IdType.AUTO)
private Long id; // ID
    private Long userId; // 作者ID
    private Long categoryId; // 分类ID
    private Long destinationId; // 目的地ID
    private String title; // 标题
    private String summary; // 摘要
    private String content; // 正文
    private String coverImage; // 封面
    private Integer status; // 状态
    private Integer isTop; // 置顶
    private Integer isEssence; // 加精
    private Integer viewCount; // 浏览数
    private Integer likeCount; // 点赞数
    private Integer collectCount; // 收藏数
    private Integer commentCount; // 评论数
    private Long auditBy; // 审核人
    private LocalDateTime auditTime; // 审核时间
    private String auditRemark; // 审核备注
    private LocalDateTime createTime; // 创建时间
    private LocalDateTime updateTime; // 更新时间
}
