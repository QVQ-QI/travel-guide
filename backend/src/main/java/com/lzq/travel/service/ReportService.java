package com.lzq.travel.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lzq.travel.common.BusinessException;
import com.lzq.travel.common.PageResult;
import com.lzq.travel.dto.ReportDTO;
import com.lzq.travel.entity.*;
import com.lzq.travel.mapper.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

/**
 * 举报与申诉。
 *
 * 一条治理链路：用户举报 → 后台审核 → 成立则处置内容（下架/屏蔽/封禁）→ 通知作者并告知可申诉
 * → 作者申诉 → 后台复核 → 通过则恢复内容。举报人和申诉人都会收到处理结果，闭环不留死角。
 *
 * 并发保护：处理动作统一走 `WHERE status = 0` 条件更新，两个管理员同时点只有一个能生效。
 */
@Service
public class ReportService {
    public static final int MAX_REASON = 500;
    public static final int MAX_REMARK = 300;

    private static final Set<String> TYPES = Set.of("GUIDE", "COMMENT", "USER");
    private static final Set<String> ACTIONS = Set.of("NONE", "OFFLINE", "HIDE", "DISABLE");
    private static final Map<String, String> DEFAULT_ACTION = Map.of(
            "GUIDE", "OFFLINE", "COMMENT", "HIDE", "USER", "DISABLE");

    @Autowired private ReportMapper reportMapper;
    @Autowired private GuideMapper guideMapper;
    @Autowired private CommentMapper commentMapper;
    @Autowired private UserMapper userMapper;
    @Autowired private UserRoleMapper userRoleMapper;
    @Autowired private NotificationService notificationService;

    // ============================================================
    // 用户侧
    // ============================================================
    /** 提交举报：对象必须存在、不能举报自己、同一对象不能重复提交待处理的举报 */
    @Transactional
    public Long submit(ReportDTO dto, Long userId) {
        String type = type(dto.getTargetType());
        Long targetId = dto.getTargetId();
        if (targetId == null) throw new BusinessException("举报对象不能为空");
        Target t = load(type, targetId);

        if (Objects.equals(t.ownerId, userId)) throw new BusinessException("不能举报自己的内容");
        if ("GUIDE".equals(type) && !Integer.valueOf(2).equals(t.state))
            throw new BusinessException("该攻略当前不是公开状态，无法举报");
        if ("COMMENT".equals(type) && !Integer.valueOf(0).equals(t.state))
            throw new BusinessException("该评论已被处理，无需重复举报");
        if ("USER".equals(type) && !Integer.valueOf(1).equals(t.state))
            throw new BusinessException("该账号已被封禁");
        // 管理员账号不接受举报，避免"举报 → 封禁管理员"这条越权路径
        if ("USER".equals(type) && isAdmin(targetId))
            throw new BusinessException("平台管理员账号不受理举报，如有问题请联系站点负责人");

        long dup = reportMapper.selectCount(new LambdaQueryWrapper<Report>()
                .eq(Report::getKind, 1).eq(Report::getReporterId, userId)
                .eq(Report::getTargetType, type).eq(Report::getTargetId, targetId)
                .eq(Report::getStatus, 0));
        if (dup > 0) throw new BusinessException("你已经举报过了，平台正在处理中");

        return insert(1, userId, type, targetId, dto, t);
    }

    /**
     * 提交申诉：只有内容作者本人、且内容确实处于被处置状态才能发起。
     * 攻略「已下架(4)」「已驳回(3)」、评论「已屏蔽(1)」都可申诉。
     */
    @Transactional
    public Long appeal(ReportDTO dto, Long userId) {
        String type = type(dto.getTargetType());
        if ("USER".equals(type)) throw new BusinessException("账号处罚申诉请联系管理员");
        Long targetId = dto.getTargetId();
        if (targetId == null) throw new BusinessException("申诉对象不能为空");
        Target t = load(type, targetId);

        if (!Objects.equals(t.ownerId, userId)) throw new BusinessException(403, "只能对自己的内容发起申诉");
        boolean punished = ("GUIDE".equals(type) && (Integer.valueOf(3).equals(t.state) || Integer.valueOf(4).equals(t.state)))
                || ("COMMENT".equals(type) && Integer.valueOf(1).equals(t.state));
        if (!punished) throw new BusinessException("该内容当前没有被处置，无需申诉");

        long dup = reportMapper.selectCount(new LambdaQueryWrapper<Report>()
                .eq(Report::getKind, 2).eq(Report::getReporterId, userId)
                .eq(Report::getTargetType, type).eq(Report::getTargetId, targetId)
                .eq(Report::getStatus, 0));
        if (dup > 0) throw new BusinessException("申诉已提交，平台正在复核");

        return insert(2, userId, type, targetId, dto, t);
    }

    private Long insert(int kind, Long userId, String type, Long targetId, ReportDTO dto, Target t) {
        String reasonType = trim(dto.getReasonType());
        if (reasonType.isEmpty()) throw new BusinessException(kind == 1 ? "请选择举报原因" : "请选择申诉类型");
        String reason = trim(dto.getReason());
        if (reason.length() > MAX_REASON) throw new BusinessException("补充说明最多 " + MAX_REASON + " 字");

        Report r = new Report();
        r.setKind(kind);
        r.setReporterId(userId);
        r.setTargetType(type);
        r.setTargetId(targetId);
        r.setReasonType(reasonType);
        r.setReason(reason.isEmpty() ? null : reason);
        r.setSnapshot(ellipsis(t.snapshot, 500));
        r.setStatus(0);
        r.setCreateTime(LocalDateTime.now());
        reportMapper.insert(r);
        return r.getId();
    }

    /** 我的举报 / 我的申诉 */
    public PageResult<Map<String, Object>> mine(Long userId, Integer kind, Integer current, Integer size) {
        Page<Report> page = new Page<>(current == null ? 1 : current, size == null ? 10 : size);
        IPage<Report> p = reportMapper.selectPage(page, new LambdaQueryWrapper<Report>()
                .eq(Report::getReporterId, userId)
                .eq(kind != null, Report::getKind, kind)
                .orderByDesc(Report::getCreateTime));
        List<Map<String, Object>> list = mapList(p.getRecords());
        PageResult<Map<String, Object>> r = new PageResult<>();
        r.setRecords(list); r.setTotal(p.getTotal()); r.setSize(p.getSize()); r.setCurrent(p.getCurrent());
        return r;
    }

    // ============================================================
    // 后台
    // ============================================================
    public PageResult<Map<String, Object>> adminList(Integer kind, Integer status, String keyword,
                                                     Integer current, Integer size) {
        Page<Report> page = new Page<>(current == null ? 1 : current, size == null ? 10 : size);
        String kw = trim(keyword);
        LambdaQueryWrapper<Report> qw = new LambdaQueryWrapper<Report>()
                .eq(kind != null, Report::getKind, kind)
                .eq(status != null, Report::getStatus, status)
                .orderByAsc(Report::getStatus).orderByDesc(Report::getCreateTime);

        if (!kw.isEmpty()) {
            // 关键词可能是对象标题、理由，也可能是举报人昵称：先把人捞出来再下推
            List<Long> userIds = new ArrayList<>();
            for (User u : userMapper.selectList(new LambdaQueryWrapper<User>()
                    .like(User::getNickname, kw).or().like(User::getUsername, kw)
                    .select(User::getId).last("LIMIT 200"))) {
                userIds.add(u.getId());
            }
            qw.and(w -> {
                w.like(Report::getSnapshot, kw).or().like(Report::getReason, kw)
                        .or().like(Report::getReasonType, kw);
                if (!userIds.isEmpty()) w.or().in(Report::getReporterId, userIds);
            });
        }

        IPage<Report> p = reportMapper.selectPage(page, qw);
        PageResult<Map<String, Object>> r = new PageResult<>();
        r.setRecords(mapList(p.getRecords()));
        r.setTotal(p.getTotal()); r.setSize(p.getSize()); r.setCurrent(p.getCurrent());
        return r;
    }

    /** 处理弹窗要看到对象原文，不能只看快照 */
    public Map<String, Object> adminDetail(Long id) {
        Report r = reportMapper.selectById(id);
        if (r == null) throw new BusinessException("单据不存在");
        Map<String, Object> m = mapList(List.of(r)).get(0);
        switch (r.getTargetType()) {
            case "GUIDE": {
                Guide g = guideMapper.selectById(r.getTargetId());
                if (g != null) {
                    m.put("targetContent", g.getContent());
                    m.put("targetSummary", g.getSummary());
                    m.put("targetStatus", g.getStatus());
                    m.put("targetAuthorId", g.getUserId());
                    m.put("targetAuditRemark", g.getAuditRemark());
                    m.put("targetDeleted", false);
                } else m.put("targetDeleted", true);
                break;
            }
            case "COMMENT": {
                Comment c = commentMapper.selectById(r.getTargetId());
                if (c != null) {
                    m.put("targetContent", c.getContent());
                    m.put("targetStatus", c.getStatus());
                    m.put("targetGuideId", c.getGuideId());
                    m.put("targetDeleted", false);
                } else m.put("targetDeleted", true);
                break;
            }
            case "USER": {
                User u = userMapper.selectById(r.getTargetId());
                if (u != null) {
                    m.put("targetContent", u.getSignature());
                    m.put("targetStatus", u.getStatus());
                    m.put("targetDeleted", false);
                } else m.put("targetDeleted", true);
                break;
            }
            default: m.put("targetDeleted", true);
        }
        return m;
    }

    public Map<String, Object> stats() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("pendingReport", count(1, 0));
        m.put("pendingAppeal", count(2, 0));
        m.put("today", reportMapper.selectCount(new LambdaQueryWrapper<Report>()
                .ge(Report::getCreateTime, LocalDate.now().atStartOfDay())));
        m.put("handled", reportMapper.selectCount(new LambdaQueryWrapper<Report>().ne(Report::getStatus, 0)));
        return m;
    }

    /** 侧栏徽标：待处理举报 + 待处理申诉 */
    public long pendingCount() {
        return reportMapper.selectCount(new LambdaQueryWrapper<Report>().eq(Report::getStatus, 0));
    }

    /**
     * 处理一条单据。
     * 举报成立 → 按对象类型处置（攻略下架 / 评论屏蔽 / 账号封禁），并通知作者可以申诉；
     * 申诉通过 → 恢复内容（攻略重新公开、评论重新显示）。
     */
    @Transactional
    public void handle(Long id, boolean pass, String action, String remark, Long adminId) {
        Report r = reportMapper.selectById(id);
        if (r == null) throw new BusinessException("单据不存在");
        if (r.getStatus() == null || r.getStatus() != 0) throw new BusinessException("该单据已处理，请刷新");

        String rm = trim(remark);
        if (rm.length() > MAX_REMARK) throw new BusinessException("处理备注最多 " + MAX_REMARK + " 字");
        if (!pass && rm.isEmpty()) throw new BusinessException("请填写驳回理由，让用户知道为什么");

        String act = "NONE";
        if (pass) {
            act = action == null || action.isBlank()
                    ? DEFAULT_ACTION.getOrDefault(r.getTargetType(), "NONE")
                    : action.trim().toUpperCase();
            if (!ACTIONS.contains(act)) act = DEFAULT_ACTION.getOrDefault(r.getTargetType(), "NONE");
        }

        LocalDateTime now = LocalDateTime.now();
        int rows = reportMapper.update(null, new LambdaUpdateWrapper<Report>()
                .eq(Report::getId, id).eq(Report::getStatus, 0)
                .set(Report::getStatus, pass ? 1 : 2)
                .set(Report::getAction, act)
                .set(Report::getHandleRemark, rm.isEmpty() ? null : rm)
                .set(Report::getHandlerId, adminId)
                .set(Report::getHandleTime, now));
        if (rows == 0) throw new BusinessException("该单据已处理，请刷新");

        if (r.getKind() == 1) {
            if (pass) punish(r, act, rm, adminId, now);
            notifyReporter(r, pass, act, rm);
        } else {
            // 申诉结果只发一条消息：恢复动作返回"恢复成了什么"，拼进正文里一起说
            String result = pass ? restore(r, rm, adminId, now) : null;
            String content;
            if (!pass) content = rm;
            else content = (result == null ? "已复核完毕" : result) + (rm.isEmpty() ? "" : "。" + rm);
            notificationService.notify(r.getReporterId(), null, "APPEAL",
                    pass ? "申诉已通过" : "申诉未通过", content,
                    targetNotifyType(r), targetNotifyId(r));
        }
    }

    // ============================================================
    // 处置与恢复
    // ============================================================
    private void punish(Report r, String act, String rm, Long adminId, LocalDateTime now) {
        String why = rm.isEmpty() ? "内容违反社区规范" : rm;
        if ("GUIDE".equals(r.getTargetType())) {
            Guide g = guideMapper.selectById(r.getTargetId());
            if (g == null) return;
            if (!"OFFLINE".equals(act)) {
                // 仅警告：内容不动，但要让作者知道被举报且已核实
                notificationService.notify(g.getUserId(), null, "VIOLATION", "你的攻略被举报并核实",
                        why + "。本次仅作提醒，内容暂未下架，请后续注意。", "GUIDE", g.getId());
                return;
            }
            g.setStatus(4);
            g.setAuditBy(adminId);
            g.setAuditTime(now);
            g.setAuditRemark("举报成立下架：" + why);
            g.setUpdateTime(now);
            guideMapper.updateById(g);
            notificationService.notify(g.getUserId(), null, "VIOLATION", "你的攻略已被下架",
                    why + "。如有异议，可在「我的攻略」中对该攻略发起申诉。", "GUIDE", g.getId());
        } else if ("COMMENT".equals(r.getTargetType())) {
            Comment c = commentMapper.selectById(r.getTargetId());
            if (c == null) return;
            if (!"HIDE".equals(act)) {
                notificationService.notify(c.getUserId(), null, "VIOLATION", "你的评论被举报并核实",
                        why + "。本次仅作提醒，评论暂未屏蔽，请注意文明发言。", "GUIDE", c.getGuideId());
                return;
            }
            if (Integer.valueOf(0).equals(c.getStatus())) {
                commentMapper.update(null, new LambdaUpdateWrapper<Comment>()
                        .eq(Comment::getId, c.getId()).eq(Comment::getStatus, 0)
                        .set(Comment::getStatus, 1));
                guideMapper.update(null, new LambdaUpdateWrapper<Guide>()
                        .eq(Guide::getId, c.getGuideId()).gt(Guide::getCommentCount, 0)
                        .setSql("comment_count = comment_count - 1"));
            }
            notificationService.notify(c.getUserId(), null, "VIOLATION", "你的评论已被屏蔽",
                    why + "。如有异议，可在「我的举报与申诉」中发起申诉。", "GUIDE", c.getGuideId());
        } else if ("USER".equals(r.getTargetType())) {
            User u = userMapper.selectById(r.getTargetId());
            if (u == null || isAdmin(u.getId())) return;
            if (!"DISABLE".equals(act)) {
                notificationService.notify(u.getId(), null, "VIOLATION", "你的账号被举报并核实",
                        why + "。本次仅作提醒，账号暂未封禁。", "USER", u.getId());
                return;
            }
            u.setStatus(0);
            userMapper.updateById(u);
            notificationService.notify(u.getId(), null, "VIOLATION", "你的账号已被封禁",
                    why + "。如有异议，请联系平台管理员。", null, null);
        }
    }

    /** 恢复被处置的内容，返回一句人话描述结果，交给调用方拼消息 */
    private String restore(Report r, String rm, Long adminId, LocalDateTime now) {
        if ("GUIDE".equals(r.getTargetType())) {
            Guide g = guideMapper.selectById(r.getTargetId());
            if (g == null) return "原攻略已被删除，无法恢复";
            // 下架的直接恢复公开；驳回的重新进审核队列，由人工再看一眼，避免申诉成为绕过审核的口子
            int from = g.getStatus() == null ? 0 : g.getStatus();
            int to = from == 4 ? 2 : from == 3 ? 1 : from;
            if (to == from) return "攻略当前状态无需恢复";
            g.setStatus(to);
            g.setAuditBy(adminId);
            g.setAuditTime(now);
            g.setAuditRemark("申诉通过：" + (rm.isEmpty() ? "复核后恢复" : rm));
            g.setUpdateTime(now);
            guideMapper.updateById(g);
            return to == 2 ? "攻略已恢复公开" : "攻略已重新提交审核";
        }
        if ("COMMENT".equals(r.getTargetType())) {
            Comment c = commentMapper.selectById(r.getTargetId());
            if (c == null) return "原评论已被删除，无法恢复";
            if (Integer.valueOf(1).equals(c.getStatus())) {
                commentMapper.update(null, new LambdaUpdateWrapper<Comment>()
                        .eq(Comment::getId, c.getId()).eq(Comment::getStatus, 1)
                        .set(Comment::getStatus, 0));
                guideMapper.update(null, new LambdaUpdateWrapper<Guide>()
                        .eq(Guide::getId, c.getGuideId())
                        .setSql("comment_count = comment_count + 1"));
                return "评论已恢复显示";
            }
            return "评论当前状态无需恢复";
        }
        return null;
    }

    private void notifyReporter(Report r, boolean pass, String act, String rm) {
        String title = pass ? "你的举报已处理" : "你的举报未通过审核";
        String content;
        if (!pass) {
            content = rm;
        } else {
            String actionText = switch (act) {
                case "OFFLINE" -> "相关内容已下架";
                case "HIDE" -> "相关评论已屏蔽";
                case "DISABLE" -> "相关账号已封禁";
                default -> "已核实并向对方发出警告";
            };
            content = rm.isEmpty() ? actionText : actionText + "：" + rm;
        }
        notificationService.notify(r.getReporterId(), null, "REPORT", title, content,
                targetNotifyType(r), targetNotifyId(r));
    }

    /** 通知里的跳转对象：评论跳它所在的攻略，比跳一个不存在的评论实在 */
    private String targetNotifyType(Report r) {
        return switch (r.getTargetType()) {
            case "GUIDE" -> "GUIDE";
            case "USER" -> "USER";
            case "COMMENT" -> "GUIDE";
            default -> null;
        };
    }

    private Long targetNotifyId(Report r) {
        if ("COMMENT".equals(r.getTargetType())) {
            Comment c = commentMapper.selectById(r.getTargetId());
            return c == null ? null : c.getGuideId();
        }
        return r.getTargetId();
    }

    // ============================================================
    // 工具
    // ============================================================
    private record Target(Long ownerId, String snapshot, Integer state) {}

    private Target load(String type, Long id) {
        switch (type) {
            case "GUIDE": {
                Guide g = guideMapper.selectById(id);
                if (g == null) throw new BusinessException("攻略不存在或已删除");
                return new Target(g.getUserId(), "《" + g.getTitle() + "》", g.getStatus());
            }
            case "COMMENT": {
                Comment c = commentMapper.selectById(id);
                if (c == null) throw new BusinessException("评论不存在或已删除");
                return new Target(c.getUserId(), c.getContent(), c.getStatus());
            }
            case "USER": {
                User u = userMapper.selectById(id);
                if (u == null) throw new BusinessException("用户不存在");
                return new Target(u.getId(), displayName(u), u.getStatus());
            }
            default: throw new BusinessException("举报对象类型不支持");
        }
    }

    private boolean isAdmin(Long userId) {
        return userRoleMapper.selectCount(new LambdaQueryWrapper<UserRole>()
                .eq(UserRole::getUserId, userId).eq(UserRole::getRoleId, 2L)) > 0;
    }

    private String type(String raw) {
        String t = raw == null ? "" : raw.trim().toUpperCase();
        if (!TYPES.contains(t)) throw new BusinessException("对象类型不支持");
        return t;
    }

    private long count(int kind, int status) {
        return reportMapper.selectCount(new LambdaQueryWrapper<Report>()
                .eq(Report::getKind, kind).eq(Report::getStatus, status));
    }

    private List<Map<String, Object>> mapList(List<Report> list) {
        if (list == null || list.isEmpty()) return new ArrayList<>();

        Set<Long> userIds = new HashSet<>();
        Set<Long> guideIds = new HashSet<>();
        Set<Long> commentIds = new HashSet<>();
        for (Report r : list) {
            userIds.add(r.getReporterId());
            if (r.getHandlerId() != null) userIds.add(r.getHandlerId());
            if ("USER".equals(r.getTargetType())) userIds.add(r.getTargetId());
            if ("GUIDE".equals(r.getTargetType())) guideIds.add(r.getTargetId());
            if ("COMMENT".equals(r.getTargetType())) commentIds.add(r.getTargetId());
        }
        Map<Long, User> users = new HashMap<>();
        if (!userIds.isEmpty()) for (User u : userMapper.selectBatchIds(userIds)) users.put(u.getId(), u);
        Map<Long, Guide> guides = new HashMap<>();
        if (!guideIds.isEmpty()) for (Guide g : guideMapper.selectBatchIds(guideIds)) guides.put(g.getId(), g);
        Map<Long, Comment> comments = new HashMap<>();
        if (!commentIds.isEmpty()) for (Comment c : commentMapper.selectBatchIds(commentIds)) comments.put(c.getId(), c);

        List<Map<String, Object>> out = new ArrayList<>();
        for (Report r : list) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", r.getId());
            m.put("kind", r.getKind());
            m.put("reporterId", r.getReporterId());
            User reporter = users.get(r.getReporterId());
            m.put("reporterName", reporter == null ? null : displayName(reporter));
            m.put("reporterAvatar", reporter == null ? null : reporter.getAvatar());
            m.put("targetType", r.getTargetType());
            m.put("targetId", r.getTargetId());
            m.put("reasonType", r.getReasonType());
            m.put("reason", r.getReason());
            m.put("snapshot", r.getSnapshot());
            m.put("status", r.getStatus());
            m.put("action", r.getAction());
            m.put("actionText", actionText(r.getAction()));
            m.put("handleRemark", r.getHandleRemark());
            User handler = r.getHandlerId() == null ? null : users.get(r.getHandlerId());
            m.put("handlerName", handler == null ? null : displayName(handler));
            m.put("handleTime", r.getHandleTime());
            m.put("createTime", r.getCreateTime());

            // 对象当前实况：标题 + 状态，方便管理员判断这条举报是否还成立
            if ("GUIDE".equals(r.getTargetType())) {
                Guide g = guides.get(r.getTargetId());
                m.put("targetTitle", g == null ? r.getSnapshot() : g.getTitle());
                m.put("targetState", g == null ? null : g.getStatus());
                m.put("targetGuideId", g == null ? null : g.getId());
                m.put("targetDeleted", g == null);
            } else if ("COMMENT".equals(r.getTargetType())) {
                Comment c = comments.get(r.getTargetId());
                m.put("targetTitle", c == null ? r.getSnapshot() : ellipsis(c.getContent(), 60));
                m.put("targetState", c == null ? null : c.getStatus());
                m.put("targetGuideId", c == null ? null : c.getGuideId());
                m.put("targetDeleted", c == null);
            } else {
                User u = users.get(r.getTargetId());
                m.put("targetTitle", u == null ? r.getSnapshot() : displayName(u));
                m.put("targetState", u == null ? null : u.getStatus());
                m.put("targetDeleted", u == null);
            }
            out.add(m);
        }
        return out;
    }

    private String actionText(String action) {
        if (action == null) return null;
        return switch (action) {
            case "OFFLINE" -> "已下架";
            case "HIDE" -> "已屏蔽";
            case "DISABLE" -> "已封禁";
            case "NONE" -> "仅警告";
            default -> null;
        };
    }

    private String displayName(User u) {
        return u.getNickname() == null || u.getNickname().isBlank() ? u.getUsername() : u.getNickname();
    }

    private String trim(String s) {
        return s == null ? "" : s.trim();
    }

    private String ellipsis(String s, int max) {
        if (s == null) return null;
        String t = s.replaceAll("\\s+", " ").trim();
        return t.length() <= max ? t : t.substring(0, max) + "…";
    }
}
