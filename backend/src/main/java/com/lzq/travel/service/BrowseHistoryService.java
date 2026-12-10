package com.lzq.travel.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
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
 * 浏览足迹。
 * 记录时机是打开详情页：同一内容重复打开只更新最近访问时间并累加次数，
 * 所以列表里不会出现「同一篇攻略出现 20 次」，但能看出反复回看的兴趣点。
 */
@Service
public class BrowseHistoryService {

    @Autowired private BrowseHistoryMapper historyMapper;
    @Autowired private GuideMapper guideMapper;
    @Autowired private ScenicSpotMapper spotMapper;
    @Autowired private UserMapper userMapper;

    /** 记录一次访问 */
    public void record(Long userId, Integer targetType, Long targetId) {
        if (userId == null) return;
        if (targetType == null || targetId == null) throw new BusinessException("参数不完整");
        // 目标存在才记，避免前端传错 id 在足迹里留下「内容已删除」的脏数据
        if (targetType == 1) {
            Guide g = guideMapper.selectById(targetId);
            if (g == null || g.getStatus() == null || g.getStatus() == 0) throw new BusinessException("攻略不存在");
        } else if (targetType == 2) {
            if (spotMapper.selectById(targetId) == null) throw new BusinessException("景点不存在");
        } else {
            throw new BusinessException("不支持的内容类型");
        }
        BrowseHistory exist = historyMapper.selectOne(new LambdaQueryWrapper<BrowseHistory>()
                .eq(BrowseHistory::getUserId, userId)
                .eq(BrowseHistory::getTargetType, targetType)
                .eq(BrowseHistory::getTargetId, targetId));
        if (exist == null) {
            historyMapper.insert(new BrowseHistory(null, userId, targetType, targetId, LocalDateTime.now(), 1));
        } else {
            exist.setVisitTime(LocalDateTime.now());
            exist.setVisitCount((exist.getVisitCount() == null ? 0 : exist.getVisitCount()) + 1);
            historyMapper.updateById(exist);
        }
    }

    /** 我的足迹，按最近访问倒序 */
    public PageResult<Map<String, Object>> list(Long userId, Integer targetType, Integer current, Integer size) {
        Page<BrowseHistory> page = new Page<>(current == null ? 1 : current, size == null ? 20 : size);
        Page<BrowseHistory> p = historyMapper.selectPage(page, new LambdaQueryWrapper<BrowseHistory>()
                .eq(BrowseHistory::getUserId, userId)
                .eq(targetType != null, BrowseHistory::getTargetType, targetType)
                .orderByDesc(BrowseHistory::getVisitTime));

        List<Map<String, Object>> records = new ArrayList<>();
        for (BrowseHistory h : p.getRecords()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", h.getId());
            m.put("targetType", h.getTargetType());
            m.put("targetId", h.getTargetId());
            m.put("visitTime", h.getVisitTime());
            m.put("visitCount", h.getVisitCount());
            boolean available = false;
            if (h.getTargetType() == 1) {
                Guide g = guideMapper.selectById(h.getTargetId());
                if (g != null) {
                    available = g.getStatus() != null && g.getStatus() == 2;
                    m.put("title", g.getTitle());
                    m.put("coverImage", g.getCoverImage());
                    m.put("summary", g.getSummary());
                    m.put("authorName", name(g.getUserId()));
                    m.put("status", g.getStatus());
                }
            } else if (h.getTargetType() == 2) {
                ScenicSpot s = spotMapper.selectById(h.getTargetId());
                if (s != null) {
                    available = true;
                    m.put("title", s.getName());
                    m.put("coverImage", s.getCoverImage());
                    m.put("summary", s.getAddress());
                }
            }
            if (m.get("title") == null) m.put("title", "内容已删除");
            m.put("available", available);
            records.add(m);
        }
        PageResult<Map<String, Object>> result = new PageResult<>();
        result.setRecords(records);
        result.setTotal(p.getTotal());
        result.setSize(p.getSize());
        result.setCurrent(p.getCurrent());
        return result;
    }

    /** 删单条：只能删自己的 */
    public void remove(Long userId, Long id) {
        BrowseHistory h = historyMapper.selectById(id);
        if (h == null) throw new BusinessException("记录不存在");
        if (!Objects.equals(h.getUserId(), userId)) throw new BusinessException(403, "只能删除自己的足迹");
        historyMapper.deleteById(id);
    }

    /** 清空，可按类型清 */
    public int clear(Long userId, Integer targetType) {
        return historyMapper.delete(new LambdaQueryWrapper<BrowseHistory>()
                .eq(BrowseHistory::getUserId, userId)
                .eq(targetType != null, BrowseHistory::getTargetType, targetType));
    }

    private String name(Long userId) {
        User u = userMapper.selectById(userId);
        if (u == null) return "已注销用户";
        return u.getNickname() == null || u.getNickname().isBlank() ? u.getUsername() : u.getNickname();
    }
}
