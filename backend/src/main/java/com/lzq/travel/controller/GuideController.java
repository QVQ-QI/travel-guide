package com.lzq.travel.controller;

import com.lzq.travel.common.PageResult;
import com.lzq.travel.common.Result;
import com.lzq.travel.dto.CommentDTO;
import com.lzq.travel.dto.GuideDTO;
import com.lzq.travel.entity.Category;
import com.lzq.travel.security.AuthContext;
import com.lzq.travel.security.RequireRole;
import com.lzq.travel.service.GuideService;
import com.lzq.travel.service.InteractionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/guide")
public class GuideController {
    @Autowired private GuideService guideService;
    @Autowired private InteractionService interactionService;
    @Autowired private com.lzq.travel.security.JwtUtil jwtUtil;

    @GetMapping("/list")
    public Result<PageResult<Map<String,Object>>> list(
            @RequestParam(required=false) Integer current, @RequestParam(required=false) Integer size,
            @RequestParam(required=false) String keyword, @RequestParam(required=false) Long categoryId,
            @RequestParam(required=false) Long destinationId, @RequestParam(required=false) Long tagId) {
        return Result.ok(guideService.list(current, size, keyword, categoryId, destinationId, tagId));
    }

    @GetMapping("/detail/{id}")
    public Result<Map<String,Object>> detail(@PathVariable Long id,
            jakarta.servlet.http.HttpServletRequest request) {
        // 从 JWT 解析用户身份，不信任前端传参；公开浏览时 token 可缺省
        Long userId = null;
        String token = request.getHeader("Authorization");
        if (token != null && token.startsWith("Bearer ")) {
            try { userId = jwtUtil.getUserId(token.substring(7)); } catch (Exception ignored) {}
        }
        return Result.ok(guideService.detail(id, userId));
    }

    @GetMapping("/categories")
    public Result<List<Category>> categories() { return Result.ok(guideService.categories()); }

    @GetMapping("/tags")
    public Result<List<Map<String,Object>>> tags() { return Result.ok(guideService.tags()); }

    /** 标签聚合页：标签信息 + 该标签下的公开攻略 */
    @GetMapping("/tag/{id}")
    public Result<Map<String,Object>> tagDetail(@PathVariable Long id,
            @RequestParam(required=false) Integer current, @RequestParam(required=false) Integer size) {
        return Result.ok(guideService.tagDetail(id, current, size));
    }

    @PostMapping("/publish")
    public Result<Long> publish(@RequestBody GuideDTO dto) {
        return Result.ok(guideService.publish(dto, AuthContext.getUserId()));
    }

    @PutMapping("/update")
    public Result<?> update(@RequestBody GuideDTO dto) {
        guideService.update(dto, AuthContext.getUserId(), AuthContext.isAdmin());
        return Result.ok();
    }

    @DeleteMapping("/delete/{id}")
    public Result<?> delete(@PathVariable Long id) {
        guideService.delete(id, AuthContext.getUserId(), AuthContext.isAdmin());
        return Result.ok();
    }

    @GetMapping("/my")
    public Result<PageResult<Map<String,Object>>> my(@RequestParam(required=false) Integer status,
                                                     @RequestParam(required=false) Integer current,
                                                     @RequestParam(required=false) Integer size) {
        return Result.ok(guideService.myGuides(AuthContext.getUserId(), status, current, size));
    }

    /** 后台：待审/已审攻略 */
    @RequireRole("ADMIN")
    @GetMapping("/admin/list")
    public Result<PageResult<Map<String,Object>>> adminList(@RequestParam(required=false) Integer status,
                                                           @RequestParam(required=false) String keyword,
                                                           @RequestParam(required=false) Integer current,
                                                           @RequestParam(required=false) Integer size) {
        return Result.ok(guideService.adminList(status, keyword, current, size));
    }

    @RequireRole("ADMIN")
    @PostMapping("/admin/audit")
    public Result<?> audit(@RequestParam Long id, @RequestParam Integer status,
                           @RequestParam(required=false) String remark) {
        guideService.audit(id, status, remark, AuthContext.getUserId());
        return Result.ok();
    }

    @RequireRole("ADMIN")
    @PostMapping("/admin/mark")
    public Result<?> mark(@RequestParam Long id, @RequestParam String type, @RequestParam Integer value) {
        guideService.mark(id, type, value);
        return Result.ok();
    }

    /** 评论互动 */
    @PostMapping("/comment")
    public Result<Long> comment(@RequestBody CommentDTO dto) {
        return Result.ok(interactionService.comment(dto, AuthContext.getUserId()));
    }
    @GetMapping("/comments/{guideId}")
    public Result<List<Map<String,Object>>> comments(@PathVariable Long guideId) {
        return Result.ok(interactionService.comments(guideId));
    }
    @DeleteMapping("/comment/{id}")
    public Result<?> deleteComment(@PathVariable Long id) {
        interactionService.deleteComment(id, AuthContext.getUserId(), AuthContext.isAdmin());
        return Result.ok();
    }

    /** 点赞/收藏 targetType: 1攻略 2景点 */
    @PostMapping("/like")
    public Result<Boolean> like(@RequestParam Integer targetType, @RequestParam Long targetId) {
        return Result.ok(interactionService.toggle(AuthContext.getUserId(), targetType, targetId, false));
    }
    @PostMapping("/collect")
    public Result<Boolean> collect(@RequestParam Integer targetType, @RequestParam Long targetId) {
        return Result.ok(interactionService.toggle(AuthContext.getUserId(), targetType, targetId, true));
    }
    @GetMapping("/my-collects")
    public Result<List<Map<String,Object>>> myCollects(@RequestParam(required=false) Integer targetType) {
        return Result.ok(interactionService.myCollects(AuthContext.getUserId(), targetType));
    }
    @GetMapping("/my-likes")
    public Result<List<Map<String,Object>>> myLikes(@RequestParam(required=false) Integer targetType) {
        return Result.ok(interactionService.myLikes(AuthContext.getUserId(), targetType));
    }
}
