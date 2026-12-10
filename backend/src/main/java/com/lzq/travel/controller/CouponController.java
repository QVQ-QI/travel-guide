package com.lzq.travel.controller;

import com.lzq.travel.common.Result;
import com.lzq.travel.entity.Coupon;
import com.lzq.travel.security.AuthContext;
import com.lzq.travel.security.JwtUtil;
import com.lzq.travel.security.RequireRole;
import com.lzq.travel.service.CouponService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/coupon")
public class CouponController {
    @Autowired private CouponService couponService;
    @Autowired private JwtUtil jwtUtil;

    /** 领券中心在白名单里，AuthContext 是空的，登录用户自己从 JWT 取一次身份 */
    private Long viewer(HttpServletRequest request) {
        Long id = AuthContext.getUserId();
        if (id != null) return id;
        String token = request.getHeader("Authorization");
        if (token != null && token.startsWith("Bearer ")) {
            try { return jwtUtil.getUserId(token.substring(7)); } catch (Exception ignored) { }
        }
        return null;
    }

    /** 领券中心：游客可浏览，登录后额外返回「已领几张 / 还能不能领」 */
    @GetMapping("/center")
    public Result<List<Map<String, Object>>> center(HttpServletRequest request) {
        return Result.ok(couponService.center(viewer(request)));
    }

    @PostMapping("/receive/{couponId}")
    public Result<?> receive(@PathVariable Long couponId) {
        couponService.receive(couponId, AuthContext.getUserId());
        return Result.ok();
    }

    /** 我的券：status 0未使用 1已使用 2已过期，不传返回全部 */
    @GetMapping("/my")
    public Result<List<Map<String, Object>>> my(@RequestParam(required = false) Integer status) {
        return Result.ok(couponService.myCoupons(AuthContext.getUserId(), status));
    }

    /** 结算页可用券：金额门槛与景点范围都判好，前端直接置灰不可用的 */
    @GetMapping("/usable")
    public Result<List<Map<String, Object>>> usable(@RequestParam(required = false) BigDecimal amount,
                                                    @RequestParam(required = false) String cartIds) {
        return Result.ok(couponService.usable(AuthContext.getUserId(), amount, cartIds));
    }

    // ============================================================
    // 后台
    // ============================================================
    @RequireRole("ADMIN")
    @GetMapping("/admin/list")
    public Result<List<Map<String, Object>>> adminList() {
        return Result.ok(couponService.adminList());
    }

    @RequireRole("ADMIN")
    @PostMapping("/admin/save")
    public Result<?> save(@RequestBody Coupon coupon) {
        couponService.save(coupon);
        return Result.ok();
    }

    @RequireRole("ADMIN")
    @PutMapping("/admin/status")
    public Result<?> setStatus(@RequestParam Long id, @RequestParam Integer status) {
        couponService.setStatus(id, status);
        return Result.ok();
    }

    @RequireRole("ADMIN")
    @DeleteMapping("/admin/{id}")
    public Result<?> remove(@PathVariable Long id) {
        couponService.remove(id);
        return Result.ok();
    }
}
