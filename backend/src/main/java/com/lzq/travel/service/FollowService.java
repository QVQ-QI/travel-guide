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
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

/**
 * 关注关系 + 作者主页聚合。
 * 粉丝数/关注数是 user 表上的冗余计数，用 SQL 自增自减而不是"查全表再写回"，
 * 避免两个用户同时关注时后写覆盖先写。
 */
@Service
public class FollowService {
    @Autowired private UserFollowMapper followMapper;
    @Autowired private UserMapper userMapper;
    @Autowired private GuideMapper guideMapper;
    @Autowired private CollectRecordMapper collectRecordMapper;
    @Autowired private NotificationMapper notificationMapper;
    @Autowired private NotificationService notificationService;

    /** 关注 / 取关，返回 true 表示当前已关注 */
    @Transactional
    public boolean toggle(Long meId, Long targetId) {
        if (meId == null) throw new BusinessException(401, "请先登录");
        if (targetId == null) throw new BusinessException("参数不完整");
        if (Objects.equals(meId, targetId)) throw new BusinessException("不能关注自己");
        User target = userMapper.selectById(targetId);
        if (target == null) throw new BusinessException("用户不存在");

        UserFollow exist = followMapper.selectOne(new LambdaQueryWrapper<UserFollow>()
                .eq(UserFollow::getFollowerId, meId).eq(UserFollow::getFolloweeId, targetId));
        if (exist != null) {
            followMapper.deleteById(exist.getId());
            bump(targetId, "follower_count", -1);
            bump(meId, "following_count", -1);
            // 撤回还没看的「XX 关注了你」：否则取关后对方点进去会发现并没有这位粉丝
            notificationMapper.delete(new LambdaQueryWrapper<Notification>()
                    .eq(Notification::getUserId, targetId).eq(Notification::getActorId, meId)
                    .eq(Notification::getType, "FOLLOW").eq(Notification::getIsRead, 0));
            return false;
        }

        UserFollow f = new UserFollow();
        f.setFollowerId(meId); f.setFolloweeId(targetId); f.setCreateTime(LocalDateTime.now());
        try {
            followMapper.insert(f);
        } catch (DuplicateKeyException e) {
            // 并发重复点击：唯一索引兜底，当成已关注直接返回，计数不再加
            return true;
        }
        bump(targetId, "follower_count", 1);
        bump(meId, "following_count", 1);

        User me = userMapper.selectById(meId);
        String name = me == null ? "有人" : (me.getNickname() == null || me.getNickname().isBlank() ? me.getUsername() : me.getNickname());
        notificationService.notify(targetId, meId, "FOLLOW", name + " 关注了你",
                "去看看 TA 主页里的旅行攻略", "USER", meId);
        return true;
    }

    /** 计数字段名是拼接进来的，只允许这两个值，杜绝外部传入 */
    private void bump(Long userId, String column, int delta) {
        if (!"follower_count".equals(column) && !"following_count".equals(column)) return;
        userMapper.update(null, new LambdaUpdateWrapper<User>()
                .eq(User::getId, userId)
                .setSql(column + " = GREATEST(" + column + " + (" + delta + "), 0)"));
    }

    public boolean isFollowing(Long meId, Long targetId) {
        if (meId == null || targetId == null) return false;
        return followMapper.selectCount(new LambdaQueryWrapper<UserFollow>()
                .eq(UserFollow::getFollowerId, meId).eq(UserFollow::getFolloweeId, targetId)) > 0;
    }

    /** 作者主页：资料 + 三项统计 + 攻略列表 + 收藏，一次请求拿全 */
    public Map<String, Object> profile(Long id, Long viewerId) {
        User u = userMapper.selectById(id);
        if (u == null) throw new BusinessException("用户不存在");
        boolean self = Objects.equals(viewerId, id);

        Map<String, Object> m = new HashMap<>();
        m.put("id", u.getId()); m.put("username", u.getUsername()); m.put("nickname", displayName(u));
        m.put("avatar", u.getAvatar()); m.put("signature", u.getSignature());
        m.put("createTime", u.getCreateTime()); m.put("status", u.getStatus());
        m.put("followerCount", nz(u.getFollowerCount())); m.put("followingCount", nz(u.getFollowingCount()));
        m.put("followed", isFollowing(viewerId, id)); m.put("isSelf", self);

        // 攻略：本人看全部状态（含待审/驳回），别人只看已发布
        LambdaQueryWrapper<Guide> gq = new LambdaQueryWrapper<Guide>().eq(Guide::getUserId, id)
                .eq(!self, Guide::getStatus, 2)
                .orderByDesc(Guide::getCreateTime);
        List<Guide> guides = guideMapper.selectList(gq);
        int likes = 0, views = 0;
        for (Guide g : guides) { likes += nz(g.getLikeCount()); views += nz(g.getViewCount()); }
        m.put("guideCount", guides.size());
        m.put("likeCount", likes);
        m.put("viewCount", views);
        m.put("guides", guides.stream().limit(20).map(this::guideCard).toList());

        // 收藏：只取攻略类，最多 12 条，够铺满一行卡片
        List<CollectRecord> crs = collectRecordMapper.selectList(new LambdaQueryWrapper<CollectRecord>()
                .eq(CollectRecord::getUserId, id).eq(CollectRecord::getTargetType, 1)
                .orderByDesc(CollectRecord::getCreateTime).last("LIMIT 12"));
        List<Map<String, Object>> collects = new ArrayList<>();
        for (CollectRecord c : crs) {
            Guide g = guideMapper.selectById(c.getTargetId());
            if (g != null && g.getStatus() == 2) collects.add(guideCard(g));
        }
        m.put("collects", collects);
        return m;
    }

    private Map<String, Object> guideCard(Guide g) {
        Map<String, Object> m = new HashMap<>();
        m.put("id", g.getId()); m.put("title", g.getTitle()); m.put("summary", g.getSummary());
        m.put("coverImage", g.getCoverImage()); m.put("viewCount", g.getViewCount());
        m.put("likeCount", g.getLikeCount()); m.put("commentCount", g.getCommentCount());
        m.put("status", g.getStatus()); m.put("createTime", g.getCreateTime());
        return m;
    }

    /** 粉丝 / 关注列表，每行带"我是否关注了他"，前端按钮可直接切换 */
    public PageResult<Map<String, Object>> relations(Long id, Long viewerId, String type, Integer current, Integer size) {
        boolean followers = !"following".equalsIgnoreCase(type);
        Page<UserFollow> page = new Page<>(current == null ? 1 : current, size == null ? 20 : size);
        LambdaQueryWrapper<UserFollow> qw = new LambdaQueryWrapper<UserFollow>()
                .eq(followers ? UserFollow::getFolloweeId : UserFollow::getFollowerId, id)
                .orderByDesc(UserFollow::getCreateTime);
        IPage<UserFollow> p = followMapper.selectPage(page, qw);

        List<Long> ids = p.getRecords().stream()
                .map(f -> followers ? f.getFollowerId() : f.getFolloweeId()).toList();
        Map<Long, User> users = new HashMap<>();
        if (!ids.isEmpty()) for (User u : userMapper.selectBatchIds(ids)) users.put(u.getId(), u);

        Set<Long> myFollows = new HashSet<>();
        if (viewerId != null && !ids.isEmpty()) {
            for (UserFollow f : followMapper.selectList(new LambdaQueryWrapper<UserFollow>()
                    .eq(UserFollow::getFollowerId, viewerId).in(UserFollow::getFolloweeId, ids))) {
                myFollows.add(f.getFolloweeId());
            }
        }

        // 按关系表顺序输出，selectBatchIds 不保证顺序
        List<Map<String, Object>> records = new ArrayList<>();
        for (Long uid : ids) {
            User u = users.get(uid);
            if (u == null) continue;
            Map<String, Object> m = new HashMap<>();
            m.put("id", u.getId()); m.put("nickname", displayName(u)); m.put("avatar", u.getAvatar());
            m.put("signature", u.getSignature()); m.put("followerCount", nz(u.getFollowerCount()));
            m.put("followed", myFollows.contains(u.getId()));
            m.put("isSelf", Objects.equals(viewerId, u.getId()));
            records.add(m);
        }
        PageResult<Map<String, Object>> r = new PageResult<>();
        r.setRecords(records); r.setTotal(p.getTotal()); r.setSize(p.getSize()); r.setCurrent(p.getCurrent());
        return r;
    }

    private String displayName(User u) {
        return u.getNickname() == null || u.getNickname().isBlank() ? u.getUsername() : u.getNickname();
    }

    private int nz(Integer v) { return v == null ? 0 : v; }
}
