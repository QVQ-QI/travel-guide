package com.lzq.travel.controller;

import com.lzq.travel.common.PageResult;
import com.lzq.travel.common.Result;
import com.lzq.travel.security.AuthContext;
import com.lzq.travel.security.JwtUtil;
import com.lzq.travel.service.FollowService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
public class FollowController {
    @Autowired private FollowService followService;
    @Autowired private JwtUtil jwtUtil;

    /**
     * 作者主页与粉丝列表是公开页面，但登录后要能显示"我是否已关注"。
     * 这两个接口在拦截器白名单里，AuthContext 是空的，所以自己从 JWT 取一次身份：
     * token 缺失或过期都不报错，只是当作游客。
     */
    private Long viewer(HttpServletRequest request) {
        Long id = AuthContext.getUserId();
        if (id != null) return id;
        String token = request.getHeader("Authorization");
        if (token != null && token.startsWith("Bearer ")) {
            try { return jwtUtil.getUserId(token.substring(7)); } catch (Exception ignored) { }
        }
        return null;
    }

    /** 关注 / 取关（切换），返回 { followed: true/false } */
    @PostMapping("/api/follow/{userId}")
    public Result<Map<String, Object>> toggle(@PathVariable Long userId) {
        boolean followed = followService.toggle(AuthContext.getUserId(), userId);
        return Result.ok(Map.of("followed", followed));
    }

    @GetMapping("/api/user/{id}/profile")
    public Result<Map<String, Object>> profile(@PathVariable Long id, HttpServletRequest request) {
        return Result.ok(followService.profile(id, viewer(request)));
    }

    /** 粉丝 / 关注列表：type=followers|following */
    @GetMapping("/api/user/{id}/relations")
    public Result<PageResult<Map<String, Object>>> relations(@PathVariable Long id,
                                                             @RequestParam(defaultValue = "followers") String type,
                                                             @RequestParam(required = false) Integer current,
                                                             @RequestParam(required = false) Integer size,
                                                             HttpServletRequest request) {
        return Result.ok(followService.relations(id, viewer(request), type, current, size));
    }
}
