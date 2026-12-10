package com.lzq.travel.controller;

import com.lzq.travel.common.PageResult;
import com.lzq.travel.common.Result;
import com.lzq.travel.security.AuthContext;
import com.lzq.travel.service.BrowseHistoryService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/** 浏览足迹：打开攻略/景点详情时上报，个人中心按时间倒序回看 */
@RestController
@RequestMapping("/api/history")
public class HistoryController {

    @Autowired private BrowseHistoryService historyService;

    @PostMapping("/record")
    public Result<?> record(@RequestParam Integer targetType, @RequestParam Long targetId) {
        historyService.record(AuthContext.getUserId(), targetType, targetId);
        return Result.ok();
    }

    @GetMapping
    public Result<PageResult<Map<String, Object>>> list(
            @RequestParam(defaultValue = "1") Integer current,
            @RequestParam(defaultValue = "20") Integer size,
            @RequestParam(required = false) Integer targetType) {
        return Result.ok(historyService.list(AuthContext.getUserId(), targetType, current, size));
    }

    @DeleteMapping("/{id}")
    public Result<?> remove(@PathVariable Long id) {
        historyService.remove(AuthContext.getUserId(), id);
        return Result.ok();
    }

    /** 清空足迹，可按类型清；返回实际删除条数 */
    @DeleteMapping
    public Result<Integer> clear(@RequestParam(required = false) Integer targetType) {
        return Result.ok(historyService.clear(AuthContext.getUserId(), targetType));
    }
}
