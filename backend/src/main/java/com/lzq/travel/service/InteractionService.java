package com.lzq.travel.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lzq.travel.common.BusinessException;
import com.lzq.travel.dto.CommentDTO;
import com.lzq.travel.entity.*;
import com.lzq.travel.mapper.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

@Service
public class InteractionService {
    @Autowired private CommentMapper commentMapper;
    @Autowired private GuideMapper guideMapper;
    @Autowired private ScenicSpotMapper spotMapper;
    @Autowired private LikeRecordMapper likeRecordMapper;
    @Autowired private CollectRecordMapper collectRecordMapper;
    @Autowired private UserMapper userMapper;
    @Autowired private NotificationService notificationService;

    /** 发表评论/回复 */
    @Transactional
    public Long comment(CommentDTO dto, Long userId) {
        if (dto.getContent() == null || dto.getContent().isBlank()) throw new BusinessException("评论内容不能为空");
        Guide g = guideMapper.selectById(dto.getGuideId());
        if (g == null || g.getStatus() != 2) throw new BusinessException("攻略不存在或未发布");
        Comment c = new Comment();
        c.setGuideId(dto.getGuideId()); c.setUserId(userId);
        c.setParentId(dto.getParentId() == null ? 0L : dto.getParentId());
        // 只支持一级回复：回复「回复」时挂回它所属的主评论，
        // 否则这条评论在列表里找不到父级、永远显示不出来
        if (c.getParentId() > 0) {
            Comment parent = commentMapper.selectById(c.getParentId());
            if (parent == null || parent.getStatus() == null || parent.getStatus() != 0)
                throw new BusinessException("要回复的评论不存在或已删除");
            if (parent.getParentId() != null && parent.getParentId() > 0) c.setParentId(parent.getParentId());
        }
        c.setContent(dto.getContent()); c.setStatus(0); c.setCreateTime(LocalDateTime.now());
        commentMapper.insert(c);
        g.setCommentCount((g.getCommentCount() == null ? 0 : g.getCommentCount()) + 1);
        guideMapper.updateById(g);

        // ---- 站内消息：回复优先通知被回复者，评论通知攻略作者 ----
        String who = displayName(userId);
        boolean notifyAuthor = true;
        if (c.getParentId() != null && c.getParentId() > 0) {
            Comment parent = commentMapper.selectById(c.getParentId());
            if (parent != null) {
                notificationService.notify(parent.getUserId(), userId, "REPLY", who + " 回复了你的评论",
                        c.getContent(), "GUIDE", dto.getGuideId());
                // 被回复者恰好就是作者时只发一条，免得作者收两条重复提醒
                notifyAuthor = !Objects.equals(parent.getUserId(), g.getUserId());
            }
        }
        if (notifyAuthor) {
            notificationService.notify(g.getUserId(), userId, "COMMENT", who + " 评论了你的攻略",
                    c.getContent(), "GUIDE", dto.getGuideId());
        }
        return c.getId();
    }

    private String displayName(Long userId) {
        User u = userMapper.selectById(userId);
        if (u == null) return "有人";
        return u.getNickname() == null || u.getNickname().isBlank() ? u.getUsername() : u.getNickname();
    }

    /** 评论列表（含回复） */
    public List<Map<String,Object>> comments(Long guideId) {
        List<Comment> list = commentMapper.selectList(new LambdaQueryWrapper<Comment>()
                .eq(Comment::getGuideId, guideId).eq(Comment::getStatus, 0).orderByAsc(Comment::getCreateTime));
        // 评论要显示昵称头像：一次性把人捞回来，别在循环里逐条查
        Set<Long> userIds = new HashSet<>();
        for (Comment c : list) userIds.add(c.getUserId());
        Map<Long, User> users = new HashMap<>();
        if (!userIds.isEmpty()) for (User u : userMapper.selectBatchIds(userIds)) users.put(u.getId(), u);

        List<Map<String,Object>> result = new ArrayList<>();
        for (Comment c : list) {
            if (c.getParentId() != null && c.getParentId() > 0) continue;
            Map<String,Object> m = toComment(c, users);
            List<Map<String,Object>> replies = new ArrayList<>();
            for (Comment r : list) if (Objects.equals(r.getParentId(), c.getId())) replies.add(toComment(r, users));
            m.put("replies", replies);
            result.add(m);
        }
        return result;
    }

    private Map<String,Object> toComment(Comment c, Map<Long,User> users) {
        Map<String,Object> m = new HashMap<>();
        m.put("id", c.getId()); m.put("content", c.getContent());
        m.put("createTime", c.getCreateTime()); m.put("likeCount", c.getLikeCount());
        m.put("parentId", c.getParentId());
        m.put("userId", c.getUserId());
        User u = users.get(c.getUserId());
        m.put("userName", u == null ? "已注销用户"
                : (u.getNickname() == null || u.getNickname().isBlank() ? u.getUsername() : u.getNickname()));
        m.put("avatar", u == null ? null : u.getAvatar());
        return m;
    }

    /** 删除评论：本人或管理员（软删除，保留记录便于申诉复核） */
    @Transactional
    public void deleteComment(Long id, Long userId, boolean admin) {
        Comment c = commentMapper.selectById(id);
        if (c == null) throw new BusinessException("评论不存在");
        if (!admin && !Objects.equals(c.getUserId(), userId)) throw new BusinessException(403, "只能删除自己的评论");
        // 主评论隐藏后，它下面的回复没有父级可挂、在列表里也会消失，
        // 所以必须一起隐藏，并按实际隐藏条数扣减计数，否则页面上「N 条评论」会对不上
        adjustCommentCount(c.getGuideId(), -hideWithReplies(c));
    }

    /** 后台屏蔽 / 恢复评论，级联规则与作者删除保持一致 */
    @Transactional
    public void setCommentStatus(Long id, Integer status) {
        if (status == null || (status != 0 && status != 1)) throw new BusinessException("评论状态不合法");
        Comment c = commentMapper.selectById(id);
        if (c == null) throw new BusinessException("评论不存在");
        if (status == 0) adjustCommentCount(c.getGuideId(), restoreWithReplies(c));
        else adjustCommentCount(c.getGuideId(), -hideWithReplies(c));
    }

    /** 后台物理删除：连回复一起删，计数按实际删除条数扣减 */
    @Transactional
    public void adminDeleteComment(Long id) {
        Comment c = commentMapper.selectById(id);
        if (c == null) throw new BusinessException("评论不存在");
        List<Comment> replies = commentMapper.selectList(new LambdaQueryWrapper<Comment>()
                .eq(Comment::getParentId, id));
        int removed = replies.size();
        if (!replies.isEmpty()) commentMapper.deleteBatchIds(replies.stream().map(Comment::getId).toList());
        commentMapper.deleteById(id);
        if (c.getStatus() != null && c.getStatus() == 0) removed++;
        adjustCommentCount(c.getGuideId(), -removed);
    }

    /** 隐藏评论及其回复，返回本次真正从「可见」变成「隐藏」的条数 */
    private int hideWithReplies(Comment c) {
        int n = 0;
        if (c.getStatus() == null || c.getStatus() == 0) {
            c.setStatus(1); commentMapper.updateById(c); n++;
        }
        for (Comment r : commentMapper.selectList(new LambdaQueryWrapper<Comment>()
                .eq(Comment::getParentId, c.getId()).eq(Comment::getStatus, 0))) {
            r.setStatus(1); commentMapper.updateById(r); n++;
        }
        return n;
    }

    /** 恢复评论及其回复，返回本次真正恢复可见的条数 */
    private int restoreWithReplies(Comment c) {
        int n = 0;
        if (c.getStatus() != null && c.getStatus() == 1) {
            c.setStatus(0); commentMapper.updateById(c); n++;
        }
        for (Comment r : commentMapper.selectList(new LambdaQueryWrapper<Comment>()
                .eq(Comment::getParentId, c.getId()).eq(Comment::getStatus, 1))) {
            r.setStatus(0); commentMapper.updateById(r); n++;
        }
        return n;
    }

    /** delta 为负表示减少；调用方保证不会把计数减成负数 */
    private void adjustCommentCount(Long guideId, int delta) {
        if (delta == 0) return;
        Guide g = guideMapper.selectById(guideId);
        if (g == null) return;
        int now = (g.getCommentCount() == null ? 0 : g.getCommentCount()) + delta;
        g.setCommentCount(Math.max(0, now));
        guideMapper.updateById(g);
    }

    /** 点赞/收藏切换：返回 true=已点赞(收藏) */
    @Transactional
    public boolean toggle(Long userId, Integer targetType, Long targetId, boolean collect) {
        if (targetType == null || targetId == null) throw new BusinessException("参数不完整");
        if (targetType != 1 && targetType != 2) throw new BusinessException("不支持的内容类型");
        if (targetType == 1 && guideMapper.selectById(targetId) == null) throw new BusinessException("攻略不存在");
        if (targetType == 2 && spotMapper.selectById(targetId) == null) throw new BusinessException("景点不存在");
        if (collect) {
            var qw = new LambdaQueryWrapper<CollectRecord>().eq(CollectRecord::getUserId, userId)
                    .eq(CollectRecord::getTargetType, targetType).eq(CollectRecord::getTargetId, targetId);
            var exist = collectRecordMapper.selectOne(qw);
            if (exist != null) { collectRecordMapper.deleteById(exist.getId()); updateCount(targetType, targetId, false, true); return false; }
            collectRecordMapper.insert(new CollectRecord(null, userId, targetType, targetId, LocalDateTime.now()));
            updateCount(targetType, targetId, true, true); return true;
        } else {
            var qw = new LambdaQueryWrapper<LikeRecord>().eq(LikeRecord::getUserId, userId)
                    .eq(LikeRecord::getTargetType, targetType).eq(LikeRecord::getTargetId, targetId);
            var exist = likeRecordMapper.selectOne(qw);
            if (exist != null) { likeRecordMapper.deleteById(exist.getId()); updateCount(targetType, targetId, false, false); return false; }
            likeRecordMapper.insert(new LikeRecord(null, userId, targetType, targetId, LocalDateTime.now()));
            updateCount(targetType, targetId, true, false);
            // 只在"新点赞"时发消息，取消点赞不打扰作者
            if (targetType == 1) {
                Guide g = guideMapper.selectById(targetId);
                // content 留空：标题已说明"赞了你的攻略"，正文位置交给右下角的目标攻略名，避免同一句话出现两遍
                if (g != null) notificationService.notify(g.getUserId(), userId, "LIKE",
                        displayName(userId) + " 赞了你的攻略", null, "GUIDE", targetId);
            }
            return true;
        }
    }

    private void updateCount(Integer type, Long id, boolean add, boolean collect) {
        int d = add ? 1 : -1;
        if (type == 1) {
            Guide g = guideMapper.selectById(id);
            if (g != null) {
                if (collect) g.setCollectCount(Math.max(0, (g.getCollectCount() == null ? 0 : g.getCollectCount()) + d));
                else g.setLikeCount(Math.max(0, (g.getLikeCount() == null ? 0 : g.getLikeCount()) + d));
                guideMapper.updateById(g);
            }
        } else if (type == 2 && !collect) {
            ScenicSpot s = spotMapper.selectById(id);
            // 景点点赞数暂不设独立字段，仅记录关系
        }
    }

    /** 我的收藏列表 */
    public List<Map<String,Object>> myCollects(Long userId, Integer targetType) {
        List<CollectRecord> records = collectRecordMapper.selectList(new LambdaQueryWrapper<CollectRecord>()
                .eq(CollectRecord::getUserId, userId)
                .eq(targetType != null, CollectRecord::getTargetType, targetType)
                .orderByDesc(CollectRecord::getCreateTime));
        List<Map<String,Object>> result = new ArrayList<>();
        for (CollectRecord r : records) {
            Map<String,Object> m = new HashMap<>();
            m.put("id", r.getId()); m.put("targetType", r.getTargetType()); m.put("targetId", r.getTargetId());
            if (r.getTargetType() == 1) {
                Guide g = guideMapper.selectById(r.getTargetId());
                if (g != null) { m.put("title", g.getTitle()); m.put("coverImage", g.getCoverImage()); m.put("summary", g.getSummary()); }
            } else if (r.getTargetType() == 2) {
                ScenicSpot s = spotMapper.selectById(r.getTargetId());
                if (s != null) { m.put("title", s.getName()); m.put("coverImage", s.getCoverImage()); m.put("summary", s.getAddress()); }
            }
            result.add(m);
        }
        return result;
    }

    /**
     * 我的点赞列表。
     * 和收藏的区别：点赞是「认可」，所以顺带把作者和热度带回来，列表里能直接看出这条内容还值不值得看。
     * 目标已删除或攻略已下架时把 available 置 false，前端标记而不是给一个点进去 404 的卡片。
     */
    public List<Map<String,Object>> myLikes(Long userId, Integer targetType) {
        List<LikeRecord> records = likeRecordMapper.selectList(new LambdaQueryWrapper<LikeRecord>()
                .eq(LikeRecord::getUserId, userId)
                .eq(targetType != null, LikeRecord::getTargetType, targetType)
                .orderByDesc(LikeRecord::getCreateTime));
        List<Map<String,Object>> result = new ArrayList<>();
        for (LikeRecord r : records) {
            Map<String,Object> m = new HashMap<>();
            m.put("id", r.getId()); m.put("targetType", r.getTargetType());
            m.put("targetId", r.getTargetId()); m.put("createTime", r.getCreateTime());
            boolean available = false;
            if (r.getTargetType() == 1) {
                Guide g = guideMapper.selectById(r.getTargetId());
                if (g != null) {
                    available = g.getStatus() != null && g.getStatus() == 2;
                    m.put("title", g.getTitle());
                    m.put("coverImage", g.getCoverImage());
                    m.put("summary", g.getSummary());
                    m.put("likeCount", g.getLikeCount());
                    m.put("viewCount", g.getViewCount());
                    m.put("authorId", g.getUserId());
                    m.put("authorName", displayName(g.getUserId()));
                }
            } else if (r.getTargetType() == 2) {
                ScenicSpot s = spotMapper.selectById(r.getTargetId());
                if (s != null) {
                    available = true;
                    m.put("title", s.getName());
                    m.put("coverImage", s.getCoverImage());
                    m.put("summary", s.getAddress());
                }
            }
            if (m.get("title") == null) m.put("title", "内容已删除");
            m.put("available", available);
            result.add(m);
        }
        return result;
    }
}
