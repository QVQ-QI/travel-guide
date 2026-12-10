package com.lzq.travel.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.*;
import java.time.LocalDateTime;

/**
 * 举报 / 申诉单。kind=1 举报（用户举报别人的内容），kind=2 申诉（作者对处置结果有异议）。
 * 两种单据流程一样，合成一张表，后台一个池子处理完。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("report")
public class Report {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Integer kind;           // 1举报 2申诉
    private Long reporterId;        // 举报人/申诉人
    private String targetType;      // GUIDE / COMMENT / USER
    private Long targetId;
    private String reasonType;      // 原因分类
    private String reason;          // 补充说明
    private String snapshot;        // 提交时的内容快照
    private Integer status;         // 0待处理 1成立 2驳回
    private String action;          // NONE / OFFLINE / HIDE / DISABLE
    private String handleRemark;    // 处理备注
    private Long handlerId;
    private LocalDateTime handleTime;
    private LocalDateTime createTime;
}
