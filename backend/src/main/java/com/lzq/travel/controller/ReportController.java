package com.lzq.travel.controller;

import com.lzq.travel.common.PageResult;
import com.lzq.travel.common.Result;
import com.lzq.travel.dto.ReportDTO;
import com.lzq.travel.security.AuthContext;
import com.lzq.travel.security.RequireRole;
import com.lzq.travel.service.ReportService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/report")
public class ReportController {
    @Autowired private ReportService reportService;

    /** 举报攻略 / 评论 / 用户 */
    @PostMapping("/submit")
    public Result<Long> submit(@RequestBody ReportDTO dto) {
        return Result.ok(reportService.submit(dto, AuthContext.getUserId()));
    }

    /** 对下架/屏蔽结果发起申诉（仅内容作者本人） */
    @PostMapping("/appeal")
    public Result<Long> appeal(@RequestBody ReportDTO dto) {
        return Result.ok(reportService.appeal(dto, AuthContext.getUserId()));
    }

    /** 我的举报与申诉，kind 不传则两类都返回 */
    @GetMapping("/mine")
    public Result<PageResult<Map<String, Object>>> mine(@RequestParam(required = false) Integer kind,
                                                        @RequestParam(required = false) Integer current,
                                                        @RequestParam(required = false) Integer size) {
        return Result.ok(reportService.mine(AuthContext.getUserId(), kind, current, size));
    }

    // ------------------------------------------------------------------
    // 后台
    // ------------------------------------------------------------------
    @RequireRole("ADMIN")
    @GetMapping("/admin/list")
    public Result<PageResult<Map<String, Object>>> adminList(@RequestParam(required = false) Integer kind,
                                                             @RequestParam(required = false) Integer status,
                                                             @RequestParam(required = false) String keyword,
                                                             @RequestParam(required = false) Integer current,
                                                             @RequestParam(required = false) Integer size) {
        return Result.ok(reportService.adminList(kind, status, keyword, current, size));
    }

    @RequireRole("ADMIN")
    @GetMapping("/admin/detail/{id}")
    public Result<Map<String, Object>> adminDetail(@PathVariable Long id) {
        return Result.ok(reportService.adminDetail(id));
    }

    @RequireRole("ADMIN")
    @PostMapping("/admin/handle")
    public Result<?> handle(@RequestParam Long id, @RequestParam boolean pass,
                            @RequestParam(required = false) String action,
                            @RequestParam(required = false) String remark) {
        reportService.handle(id, pass, action, remark, AuthContext.getUserId());
        return Result.ok();
    }

    @RequireRole("ADMIN")
    @GetMapping("/admin/stats")
    public Result<Map<String, Object>> stats() {
        return Result.ok(reportService.stats());
    }

    @RequireRole("ADMIN")
    @GetMapping("/admin/pending")
    public Result<Map<String, Object>> pending() {
        return Result.ok(Map.of("count", reportService.pendingCount()));
    }
}
