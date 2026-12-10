package com.lzq.travel.dto;

import lombok.Data;

/** 举报与申诉共用：都是"对某个对象、给个理由" */
@Data
public class ReportDTO {
    private String targetType;   // GUIDE / COMMENT / USER
    private Long targetId;
    private String reasonType;   // 原因分类
    private String reason;       // 补充说明
}
