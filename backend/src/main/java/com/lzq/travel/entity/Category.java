package com.lzq.travel.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("category")
public class Category {
      @TableId(type = IdType.AUTO)
private Long id; // ID
    private String categoryName; // 分类名
    private Long parentId; // 父ID
    private Integer sortOrder; // 排序
    private Integer status; // 状态
}
