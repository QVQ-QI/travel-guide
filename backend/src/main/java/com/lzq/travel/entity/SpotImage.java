package com.lzq.travel.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("spot_image")
public class SpotImage {
      @TableId(type = IdType.AUTO)
private Long id; // ID
    private Long spotId; // 景点ID
    private String imageUrl; // 图片
    private Integer sortOrder; // 排序
}
