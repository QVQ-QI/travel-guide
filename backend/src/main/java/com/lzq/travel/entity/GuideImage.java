package com.lzq.travel.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("guide_image")
public class GuideImage {
      @TableId(type = IdType.AUTO)
private Long id; // ID
    private Long guideId; // 攻略ID
    private String imageUrl; // 图片地址
    private Integer sortOrder; // 排序
}
