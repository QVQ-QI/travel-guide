package com.lzq.travel.controller;

import com.lzq.travel.common.PageResult;
import com.lzq.travel.common.Result;
import com.lzq.travel.security.AuthContext;
import com.lzq.travel.service.NotificationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/notification")
public class NotificationController {
    @Autowired private NotificationService notificationService;

    @GetMapping("/list")
    public Result<PageResult<Map<String, Object>>> list(@RequestParam(required = false) Integer isRead,
                                                        @RequestParam(required = false) Integer current,
                                                        @RequestParam(required = false) Integer size) {
        return Result.ok(notificationService.list(AuthContext.getUserId(), isRead, current, size));
    }

    /** 顶栏红点只轮询这个接口，返回一个数字 */
    @GetMapping("/unread")
    public Result<Map<String, Object>> unread() {
        return Result.ok(Map.of("count", notificationService.unread(AuthContext.getUserId())));
    }

    @PutMapping("/read/{id}")
    public Result<?> read(@PathVariable Long id) {
        notificationService.read(id, AuthContext.getUserId());
        return Result.ok();
    }

    @PutMapping("/read-all")
    public Result<?> readAll() {
        notificationService.readAll(AuthContext.getUserId());
        return Result.ok();
    }

    @DeleteMapping("/{id}")
    public Result<?> remove(@PathVariable Long id) {
        notificationService.remove(id, AuthContext.getUserId());
        return Result.ok();
    }
}
