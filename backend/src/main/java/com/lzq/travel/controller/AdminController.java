package com.lzq.travel.controller;

import com.lzq.travel.common.PageResult;
import com.lzq.travel.common.Result;
import com.lzq.travel.security.RequireRole;
import com.lzq.travel.service.InteractionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * 后台运营数据与内容治理接口。
 * 统计全部走聚合 SQL，不做全表捞回内存再算，数据量涨上去也不用改。
 */
@RestController
@RequestMapping("/api/admin")
@RequireRole("ADMIN")
public class AdminController {

    private static final String[] GUIDE_STATUS_NAME = {"草稿", "待审核", "已通过", "已驳回", "已下架"};
    private static final String[] ORDER_STATUS_NAME = {"待支付", "已支付", "已取消", "已完成"};
    private static final String[] PAY_TYPE_NAME = {"未支付", "支付宝", "微信支付", "银行卡"};

    private final JdbcTemplate jdbc;
    @Autowired private InteractionService interactionService;

    public AdminController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    // ------------------------------------------------------------------
    // 数据看板
    // ------------------------------------------------------------------
    @GetMapping("/overview")
    public Result<Map<String, Object>> overview() {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("cards", cards());
        out.put("trend", trend(14));
        out.put("guideStatus", distribution(
                "SELECT status, COUNT(*) c FROM guide GROUP BY status", GUIDE_STATUS_NAME));
        out.put("orderStatus", distribution(
                "SELECT status, COUNT(*) c FROM orders GROUP BY status", ORDER_STATUS_NAME));
        out.put("payType", distribution(
                "SELECT pay_type, COUNT(*) c FROM payment WHERE status = 1 GROUP BY pay_type", PAY_TYPE_NAME));
        out.put("topSpots", topSpots());
        out.put("hotGuides", hotGuides());
        return Result.ok(out);
    }

    private Map<String, Object> cards() {
        long orders = count("SELECT COUNT(*) FROM orders");
        long paid = count("SELECT COUNT(*) FROM orders WHERE status IN (1,3)");
        Map<String, Object> c = new LinkedHashMap<>();
        c.put("orders", orders);
        c.put("paidOrder", paid);
        c.put("payRate", orders == 0 ? 0 : Math.round(paid * 100.0 / orders));
        c.put("revenue", money("SELECT COALESCE(SUM(pay_amount),0) FROM orders WHERE status IN (1,3)"));
        c.put("users", count("SELECT COUNT(*) FROM user"));
        // 草稿是作者的半成品，不计入平台内容量
        c.put("guides", count("SELECT COUNT(*) FROM guide WHERE status <> 0"));
        c.put("pendingGuides", count("SELECT COUNT(*) FROM guide WHERE status = 1"));
        c.put("spots", count("SELECT COUNT(*) FROM scenic_spot"));
        c.put("products", count("SELECT COUNT(*) FROM product"));
        c.put("comments", count("SELECT COUNT(*) FROM comment WHERE status = 0"));
        c.put("weekOrders", count("SELECT COUNT(*) FROM orders WHERE create_time >= DATE_SUB(CURDATE(), INTERVAL 6 DAY)"));
        c.put("prevWeekOrders", count("SELECT COUNT(*) FROM orders WHERE create_time >= DATE_SUB(CURDATE(), INTERVAL 13 DAY) " +
                "AND create_time < DATE_SUB(CURDATE(), INTERVAL 6 DAY)"));
        c.put("weekRevenue", money("SELECT COALESCE(SUM(pay_amount),0) FROM orders WHERE status IN (1,3) " +
                "AND create_time >= DATE_SUB(CURDATE(), INTERVAL 6 DAY)"));
        return c;
    }

    /** 近 n 天：下单数、成交额、新增用户，日期补零保证折线不断点 */
    private Map<String, Object> trend(int days) {
        LocalDate from = LocalDate.now().minusDays(days - 1L);
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        DateTimeFormatter label = DateTimeFormatter.ofPattern("MM-dd");

        List<String> dates = new ArrayList<>();
        for (int i = 0; i < days; i++) dates.add(from.plusDays(i).format(fmt));

        Map<String, Long> orderMap = new HashMap<>();
        Map<String, BigDecimal> revenueMap = new HashMap<>();
        for (Map<String, Object> r : jdbc.queryForList(
                "SELECT DATE_FORMAT(create_time,'%Y-%m-%d') d, COUNT(*) c, " +
                        "SUM(CASE WHEN status IN (1,3) THEN pay_amount ELSE 0 END) amt " +
                        "FROM orders WHERE create_time >= ? GROUP BY d", from)) {
            String d = (String) r.get("d");
            orderMap.put(d, ((Number) r.get("c")).longValue());
            revenueMap.put(d, r.get("amt") == null ? BigDecimal.ZERO : new BigDecimal(r.get("amt").toString()));
        }

        Map<String, Long> userMap = new HashMap<>();
        for (Map<String, Object> r : jdbc.queryForList(
                "SELECT DATE_FORMAT(create_time,'%Y-%m-%d') d, COUNT(*) c " +
                        "FROM user WHERE create_time >= ? GROUP BY d", from)) {
            userMap.put((String) r.get("d"), ((Number) r.get("c")).longValue());
        }

        List<String> labels = new ArrayList<>();
        List<Long> orders = new ArrayList<>();
        List<BigDecimal> revenue = new ArrayList<>();
        List<Long> users = new ArrayList<>();
        for (String d : dates) {
            labels.add(LocalDate.parse(d).format(label));
            orders.add(orderMap.getOrDefault(d, 0L));
            revenue.add(revenueMap.getOrDefault(d, BigDecimal.ZERO));
            users.add(userMap.getOrDefault(d, 0L));
        }

        Map<String, Object> m = new LinkedHashMap<>();
        m.put("labels", labels);
        m.put("orders", orders);
        m.put("revenue", revenue);
        m.put("users", users);
        return m;
    }

    /** 把 GROUP BY 结果翻译成 [{name, value}]，零值也保留，图例才稳定 */
    private List<Map<String, Object>> distribution(String sql, String[] names) {
        Map<Integer, Long> map = new LinkedHashMap<>();
        for (int i = 0; i < names.length; i++) map.put(i, 0L);
        for (Map<String, Object> r : jdbc.queryForList(sql)) {
            Object k = r.get("status") != null ? r.get("status") : r.get("pay_type");
            if (k == null) continue;
            int idx = ((Number) k).intValue();
            if (idx < 0) continue;
            long c = ((Number) r.get("c")).longValue();
            map.merge(idx, c, Long::sum);
        }
        List<Map<String, Object>> list = new ArrayList<>();
        map.forEach((k, v) -> {
            if (k >= names.length) return;
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("name", names[k]);
            item.put("value", v);
            list.add(item);
        });
        return list;
    }

    private List<Map<String, Object>> topSpots() {
        List<Map<String, Object>> list = jdbc.queryForList(
                "SELECT s.name name, COALESCE(SUM(oi.quantity),0) qty, COALESCE(SUM(oi.subtotal),0) amt " +
                        "FROM order_item oi " +
                        "JOIN orders o ON o.id = oi.order_id AND o.status IN (1,3) " +
                        "JOIN product p ON p.id = oi.product_id " +
                        "JOIN scenic_spot s ON s.id = p.spot_id " +
                        "GROUP BY s.name ORDER BY qty DESC LIMIT 6");
        List<Map<String, Object>> out = new ArrayList<>();
        for (Map<String, Object> r : list) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("name", r.get("name"));
            m.put("qty", ((Number) r.get("qty")).intValue());
            m.put("amount", new BigDecimal(r.get("amt").toString()));
            out.add(m);
        }
        return out;
    }

    private List<Map<String, Object>> hotGuides() {
        List<Map<String, Object>> list = jdbc.queryForList(
                "SELECT g.id, g.title, g.view_count, g.like_count, g.comment_count, g.collect_count, " +
                        "COALESCE(u.nickname, u.username) author " +
                        "FROM guide g LEFT JOIN user u ON u.id = g.user_id " +
                        "WHERE g.status = 2 " +
                        "ORDER BY (g.view_count + g.like_count * 3 + g.collect_count * 4) DESC LIMIT 5");
        List<Map<String, Object>> out = new ArrayList<>();
        for (Map<String, Object> r : list) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", ((Number) r.get("id")).longValue());
            m.put("title", r.get("title"));
            m.put("author", r.get("author"));
            m.put("viewCount", ((Number) r.get("view_count")).intValue());
            m.put("likeCount", ((Number) r.get("like_count")).intValue());
            m.put("collectCount", ((Number) r.get("collect_count")).intValue());
            m.put("commentCount", ((Number) r.get("comment_count")).intValue());
            out.add(m);
        }
        return out;
    }

    // ------------------------------------------------------------------
    // 评论治理
    // ------------------------------------------------------------------
    @GetMapping("/comments")
    public Result<PageResult<Map<String, Object>>> comments(
            @RequestParam(defaultValue = "1") int current,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String keyword) {

        int page = Math.max(1, current);
        int limit = Math.min(Math.max(1, size), 100);
        String kw = keyword == null ? null : keyword.trim();
        boolean hasKw = kw != null && !kw.isEmpty();
        String like = hasKw ? "%" + kw + "%" : null;

        String where = " FROM comment c LEFT JOIN guide g ON g.id = c.guide_id " +
                "LEFT JOIN user u ON u.id = c.user_id " +
                (hasKw ? "WHERE c.content LIKE ? OR g.title LIKE ? OR u.nickname LIKE ? " : "");

        long total;
        Long cnt = hasKw
                ? jdbc.queryForObject("SELECT COUNT(*) " + where, Long.class, like, like, like)
                : jdbc.queryForObject("SELECT COUNT(*) " + where, Long.class);
        total = cnt == null ? 0 : cnt;

        String sql = "SELECT c.id, c.guide_id, c.user_id, c.content, c.status, " +
                "DATE_FORMAT(c.create_time,'%Y-%m-%d %H:%i:%s') create_time, " +
                "g.title guide_title, COALESCE(u.nickname, u.username) user_name, u.avatar " +
                where + "ORDER BY c.id DESC LIMIT ? OFFSET ?";
        Object[] args = hasKw
                ? new Object[]{like, like, like, limit, (page - 1) * limit}
                : new Object[]{limit, (page - 1) * limit};
        List<Map<String, Object>> rows = jdbc.queryForList(sql, args);

        List<Map<String, Object>> records = new ArrayList<>();
        for (Map<String, Object> r : rows) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", ((Number) r.get("id")).longValue());
            m.put("guideId", ((Number) r.get("guide_id")).longValue());
            m.put("userId", ((Number) r.get("user_id")).longValue());
            m.put("content", r.get("content"));
            m.put("status", ((Number) r.get("status")).intValue());
            m.put("createTime", r.get("create_time"));
            m.put("guideTitle", r.get("guide_title"));
            m.put("userName", r.get("user_name"));
            m.put("avatar", r.get("avatar"));
            records.add(m);
        }

        PageResult<Map<String, Object>> pr = new PageResult<>();
        pr.setRecords(records);
        pr.setTotal(total);
        pr.setSize(limit);
        pr.setCurrent(page);
        return Result.ok(pr);
    }

    @DeleteMapping("/comment/{id}")
    public Result<?> deleteComment(@PathVariable Long id) {
        interactionService.adminDeleteComment(id);
        return Result.ok();
    }

    /** 屏蔽 / 恢复一条评论，比直接删更符合审核习惯 */
    @PutMapping("/comment/{id}/status")
    public Result<?> commentStatus(@PathVariable Long id, @RequestParam Integer status) {
        interactionService.setCommentStatus(id, status);
        return Result.ok();
    }

    // ------------------------------------------------------------------
    // 小工具
    // ------------------------------------------------------------------
    private long count(String sql) {
        Long n = jdbc.queryForObject(sql, Long.class);
        return n == null ? 0 : n;
    }

    private BigDecimal money(String sql) {
        BigDecimal v = jdbc.queryForObject(sql, BigDecimal.class);
        return v == null ? BigDecimal.ZERO : v;
    }
}
