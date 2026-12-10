package com.lzq.travel.controller;

import com.lzq.travel.common.PageResult;
import com.lzq.travel.common.Result;
import com.lzq.travel.security.AuthContext;
import com.lzq.travel.security.RequireRole;
import com.lzq.travel.service.RefundService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/refund")
public class RefundController {
    @Autowired private RefundService refundService;

    /** 提交退款申请（只有已支付/已使用的订单可以申请） */
    @PostMapping("/apply")
    public Result<Long> apply(@RequestParam Long orderId, @RequestParam String reason) {
        return Result.ok(refundService.apply(orderId, reason, AuthContext.getUserId()));
    }

    @GetMapping("/my")
    public Result<PageResult<Map<String, Object>>> my(@RequestParam(required = false) Integer current,
                                                      @RequestParam(required = false) Integer size) {
        return Result.ok(refundService.myRefunds(AuthContext.getUserId(), current, size));
    }

    // ============================================================
    // 后台
    // ============================================================
    @RequireRole("ADMIN")
    @GetMapping("/admin/list")
    public Result<PageResult<Map<String, Object>>> adminList(@RequestParam(required = false) Integer status,
                                                             @RequestParam(required = false) String keyword,
                                                             @RequestParam(required = false) Integer current,
                                                             @RequestParam(required = false) Integer size) {
        return Result.ok(refundService.adminList(status, keyword, current, size));
    }

    @RequireRole("ADMIN")
    @GetMapping("/admin/pending")
    public Result<Map<String, Object>> pending() {
        return Result.ok(Map.of("count", refundService.pendingCount()));
    }

    /** 审核：pass=true 同意退款，false 驳回并必须填理由 */
    @RequireRole("ADMIN")
    @PostMapping("/admin/audit")
    public Result<?> audit(@RequestParam Long id, @RequestParam boolean pass,
                           @RequestParam(required = false) String rejectReason) {
        refundService.audit(id, pass, rejectReason, AuthContext.getUserId());
        return Result.ok();
    }
}
