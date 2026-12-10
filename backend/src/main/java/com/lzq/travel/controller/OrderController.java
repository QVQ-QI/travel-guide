package com.lzq.travel.controller;

import com.lzq.travel.common.PageResult;
import com.lzq.travel.common.Result;
import com.lzq.travel.dto.OrderDTO;
import com.lzq.travel.security.AuthContext;
import com.lzq.travel.security.RequireRole;
import com.lzq.travel.service.OrderService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/order")
public class OrderController {
    @Autowired private OrderService orderService;

    @GetMapping("/cart")
    public Result<List<Map<String,Object>>> cart() { return Result.ok(orderService.cart(AuthContext.getUserId())); }
    @PostMapping("/cart/add")
    public Result<?> addCart(@RequestParam Long productId, @RequestParam(required=false) Integer quantity) {
        orderService.addCart(AuthContext.getUserId(), productId, quantity); return Result.ok();
    }
    @PutMapping("/cart/update")
    public Result<?> updateCart(@RequestParam Long cartId, @RequestParam(required=false) Integer quantity,
                                @RequestParam(required=false) Integer selected) {
        orderService.updateCart(AuthContext.getUserId(), cartId, quantity, selected); return Result.ok();
    }
    @DeleteMapping("/cart/{id}")
    public Result<?> deleteCart(@PathVariable Long id) {
        orderService.deleteCart(AuthContext.getUserId(), id); return Result.ok();
    }

    @PostMapping("/submit")
    public Result<Long> submit(@RequestBody OrderDTO dto) {
        return Result.ok(orderService.submit(dto, AuthContext.getUserId()));
    }
    @PostMapping("/pay")
    public Result<?> pay(@RequestParam Long orderId, @RequestParam(required=false) Integer payType) {
        orderService.pay(orderId, payType, AuthContext.getUserId()); return Result.ok();
    }
    @PostMapping("/cancel")
    public Result<?> cancel(@RequestParam Long orderId) {
        orderService.cancel(orderId, AuthContext.getUserId(), AuthContext.isAdmin()); return Result.ok();
    }
    @GetMapping("/my")
    public Result<PageResult<Map<String,Object>>> my(@RequestParam(required=false) Integer status,
                                                     @RequestParam(required=false) Integer current,
                                                     @RequestParam(required=false) Integer size) {
        return Result.ok(orderService.myOrders(AuthContext.getUserId(), status, current, size));
    }

    @GetMapping("/{id}")
    public Result<Map<String,Object>> detail(@PathVariable Long id) {
        return Result.ok(orderService.detail(id, AuthContext.getUserId(), AuthContext.isAdmin()));
    }

    @RequireRole("ADMIN")
    @GetMapping("/admin/list")
    public Result<PageResult<Map<String,Object>>> adminList(@RequestParam(required=false) Integer status,
                                                           @RequestParam(required=false) String keyword,
                                                           @RequestParam(required=false) Integer current,
                                                           @RequestParam(required=false) Integer size) {
        return Result.ok(orderService.adminOrders(status, keyword, current, size));
    }
    @RequireRole("ADMIN")
    @PostMapping("/admin/used")
    public Result<?> markUsed(@RequestParam Long orderId) { orderService.markUsed(orderId); return Result.ok(); }

    @RequireRole("ADMIN")
    @GetMapping("/admin/stats")
    public Result<Map<String,Object>> stats() { return Result.ok(orderService.stats()); }
}
