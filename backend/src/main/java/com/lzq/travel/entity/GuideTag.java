package com.lzq.travel.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("guide_tag")
public class GuideTag {
      @TableId(type = IdType.AUTO)
private Long id; // ID
    private Long guideId; // 攻略ID
    private Long tagId; // 标签ID
}
