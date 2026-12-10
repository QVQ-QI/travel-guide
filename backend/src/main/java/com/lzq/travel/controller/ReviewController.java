package com.lzq.travel.controller;

import com.lzq.travel.common.PageResult;
import com.lzq.travel.common.Result;
import com.lzq.travel.dto.ReviewDTO;
import com.lzq.travel.security.AuthContext;
import com.lzq.travel.security.RequireRole;
import com.lzq.travel.service.ReviewService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/review")
public class ReviewController {

    @Autowired private ReviewService reviewService;

    /** 提交评价（登录用户，只能评自己的订单） */
    @PostMapping("/submit")
    public Result<Map<String, Object>> submit(@RequestBody ReviewDTO dto) {
        return Result.ok(reviewService.submit(dto, AuthContext.getUserId()));
    }

    /** 景点评价列表 + 评分概览（公开） */
    @GetMapping("/spot/{spotId}")
    public Result<Map<String, Object>> bySpot(@PathVariable Long spotId,
                                              @RequestParam(required = false) String filter,
                                              @RequestParam(required = false) Integer current,
                                              @RequestParam(required = false) Integer size) {
        return Result.ok(reviewService.listBySpot(spotId, filter, current, size));
    }

    /** 我发表过的评价 */
    @GetMapping("/my")
    public Result<PageResult<Map<String, Object>>> my(@RequestParam(required = false) Integer current,
                                                      @RequestParam(required = false) Integer size) {
        return Result.ok(reviewService.myReviews(AuthContext.getUserId(), current, size));
    }

    /** 待评价票种 */
    @GetMapping("/pending")
    public Result<List<Map<String, Object>>> pending() {
        return Result.ok(reviewService.pending(AuthContext.getUserId()));
    }

    // ------------------------------------------------------------------
    // 后台
    // ------------------------------------------------------------------

    @GetMapping("/admin/list")
    @RequireRole("ADMIN")
    public Result<PageResult<Map<String, Object>>> adminList(@RequestParam(required = false) String keyword,
                                                             @RequestParam(required = false) Integer rating,
                                                             @RequestParam(required = false) Integer status,
                                                             @RequestParam(required = false) Integer current,
                                                             @RequestParam(required = false) Integer size) {
        return Result.ok(reviewService.adminList(keyword, rating, status, current, size));
    }

    @PutMapping("/admin/status")
    @RequireRole("ADMIN")
    public Result<?> setStatus(@RequestParam Long id, @RequestParam Integer status) {
        reviewService.setStatus(id, status);
        return Result.ok();
    }

    @PostMapping("/admin/reply")
    @RequireRole("ADMIN")
    public Result<?> reply(@RequestParam Long id, @RequestParam(required = false) String reply) {
        reviewService.reply(id, reply);
        return Result.ok();
    }

    @DeleteMapping("/admin/{id}")
    @RequireRole("ADMIN")
    public Result<?> delete(@PathVariable Long id) {
        reviewService.delete(id);
        return Result.ok();
    }
}
