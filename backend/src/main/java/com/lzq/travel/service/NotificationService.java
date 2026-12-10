package com.lzq.travel.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lzq.travel.common.BusinessException;
import com.lzq.travel.common.PageResult;
import com.lzq.travel.entity.*;
import com.lzq.travel.mapper.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;

/**
 * 站内消息。所有业务动作（点赞、评论、关注、审核）统一从这里发消息，
 * 调用方只管说"谁对谁做了什么"，不关心去重、自通知、字段填充。
 */
@Service
public class NotificationService {
    @Autowired private NotificationMapper notificationMapper;
    @Autowired private UserMapper userMapper;
    @Autowired private GuideMapper guideMapper;
    @Autowired private ScenicSpotMapper spotMapper;
    @Autowired private OrderMapper orderMapper;

    /**
     * 发一条消息。接收者为空、或接收者就是操作者本人时静默跳过——
     * 自己的评论不该给自己发通知，这个判断放在这里，避免每个调用点各写一遍。
     */
    public void notify(Long userId, Long actorId, String type, String title, String content,
                       String targetType, Long targetId) {
        if (userId == null) return;
        if (actorId != null && actorId.equals(userId)) return;
        Notification n = new Notification();
        n.setUserId(userId); n.setActorId(actorId); n.setType(type);
        n.setTitle(title); n.setContent(trim(content, 240));
        n.setTargetType(targetType); n.setTargetId(targetId);
        n.setIsRead(0); n.setCreateTime(LocalDateTime.now());
        notificationMapper.insert(n);
    }

    public long unread(Long userId) {
        return notificationMapper.selectCount(new LambdaQueryWrapper<Notification>()
                .eq(Notification::getUserId, userId).eq(Notification::getIsRead, 0));
    }

    public PageResult<Map<String, Object>> list(Long userId, Integer isRead, Integer current, Integer size) {
        Page<Notification> page = new Page<>(current == null ? 1 : current, size == null ? 15 : size);
        LambdaQueryWrapper<Notification> qw = new LambdaQueryWrapper<Notification>()
                .eq(Notification::getUserId, userId)
                .eq(isRead != null, Notification::getIsRead, isRead)
                .orderByDesc(Notification::getCreateTime).orderByDesc(Notification::getId);
        IPage<Notification> p = notificationMapper.selectPage(page, qw);

        // 批量取触发者与目标标题，避免逐行查库
        Set<Long> actorIds = new HashSet<>();
        for (Notification n : p.getRecords()) if (n.getActorId() != null) actorIds.add(n.getActorId());
        Map<Long, User> actors = new HashMap<>();
        if (!actorIds.isEmpty()) for (User u : userMapper.selectBatchIds(actorIds)) actors.put(u.getId(), u);

        List<Map<String, Object>> list = new ArrayList<>();
        for (Notification n : p.getRecords()) {
            Map<String, Object> m = new HashMap<>();
            m.put("id", n.getId()); m.put("type", n.getType());
            m.put("title", n.getTitle()); m.put("content", n.getContent());
            m.put("targetType", n.getTargetType()); m.put("targetId", n.getTargetId());
            m.put("isRead", n.getIsRead()); m.put("createTime", n.getCreateTime());
            User a = n.getActorId() == null ? null : actors.get(n.getActorId());
            // 审核、官方回复、退款进度、举报申诉结果都是以平台身份发出的，不该暴露具体管理员是谁
            boolean systemMsg = "AUDIT".equals(n.getType()) || "REVIEW".equals(n.getType())
                    || "REFUND".equals(n.getType()) || "REPORT".equals(n.getType())
                    || "APPEAL".equals(n.getType()) || "VIOLATION".equals(n.getType());
            m.put("actorId", systemMsg ? null : n.getActorId());
            m.put("actorName", systemMsg || a == null ? null : displayName(a));
            m.put("actorAvatar", systemMsg || a == null ? null : a.getAvatar());
            m.put("targetTitle", targetTitle(n.getTargetType(), n.getTargetId()));
            list.add(m);
        }
        PageResult<Map<String, Object>> r = new PageResult<>();
        r.setRecords(list); r.setTotal(p.getTotal()); r.setSize(p.getSize()); r.setCurrent(p.getCurrent());
        return r;
    }

    /** 消息里的"去哪"要显示对象名字，攻略给标题、用户给昵称、景点给名称 */
    private String targetTitle(String targetType, Long targetId) {
        if (targetType == null || targetId == null) return null;
        switch (targetType) {
            case "GUIDE": {
                Guide g = guideMapper.selectById(targetId);
                return g == null ? null : g.getTitle();
            }
            case "USER": {
                User u = userMapper.selectById(targetId);
                return u == null ? null : displayName(u);
            }
            case "SPOT": {
                ScenicSpot s = spotMapper.selectById(targetId);
                return s == null ? null : s.getName();
            }
            case "ORDER": {
                Order o = orderMapper.selectById(targetId);
                return o == null ? null : o.getOrderNo();
            }
            default: return null;
        }
    }

    public void read(Long id, Long userId) {
        Notification n = notificationMapper.selectById(id);
        if (n == null || !Objects.equals(n.getUserId(), userId)) throw new BusinessException(403, "无权操作该消息");
        if (n.getIsRead() != null && n.getIsRead() == 1) return;
        n.setIsRead(1);
        notificationMapper.updateById(n);
    }

    public void readAll(Long userId) {
        notificationMapper.update(null, new LambdaUpdateWrapper<Notification>()
                .eq(Notification::getUserId, userId).eq(Notification::getIsRead, 0)
                .set(Notification::getIsRead, 1));
    }

    public void remove(Long id, Long userId) {
        Notification n = notificationMapper.selectById(id);
        if (n == null) return;
        if (!Objects.equals(n.getUserId(), userId)) throw new BusinessException(403, "无权操作该消息");
        notificationMapper.deleteById(id);
    }

    private String displayName(User u) {
        return u.getNickname() == null || u.getNickname().isBlank() ? u.getUsername() : u.getNickname();
    }

    private String trim(String s, int max) {
        if (s == null) return null;
        return s.length() <= max ? s : s.substring(0, max) + "…";
    }
}
