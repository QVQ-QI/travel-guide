package com.lzq.travel.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lzq.travel.common.BusinessException;
import com.lzq.travel.common.PageResult;
import com.lzq.travel.dto.ReviewDTO;
import com.lzq.travel.entity.*;
import com.lzq.travel.mapper.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 票种评价。评价直接决定景点平均分，所以在提交 / 隐藏 / 删除后都要重算。
 */
@Service
public class ReviewService {

    private static final int MAX_IMAGES = 6;
    private static final int MAX_CONTENT = 1000;
    private static final int MAX_REPLY = 500;

    @Autowired private ReviewMapper reviewMapper;
    @Autowired private OrderMapper orderMapper;
    @Autowired private OrderItemMapper orderItemMapper;
    @Autowired private ProductMapper productMapper;
    @Autowired private ScenicSpotMapper spotMapper;
    @Autowired private UserMapper userMapper;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private NotificationService notificationService;

    // ------------------------------------------------------------------
    // 用户端
    // ------------------------------------------------------------------

    /** 提交评价：校验订单归属、订单状态、是否重复评价 */
    @Transactional
    public Map<String, Object> submit(ReviewDTO dto, Long userId) {
        if (dto == null || dto.getOrderItemId() == null) throw new BusinessException("请选择要评价的票种");
        OrderItem item = orderItemMapper.selectById(dto.getOrderItemId());
        if (item == null) throw new BusinessException("订单明细不存在");

        Order o = orderMapper.selectById(item.getOrderId());
        if (o == null) throw new BusinessException("订单不存在");
        if (!Objects.equals(o.getUserId(), userId)) throw new BusinessException(403, "只能评价自己的订单");
        // 只有已支付(1)与已完成(3)的订单能评价，未支付/已取消的不算真实消费
        if (o.getStatus() != 1 && o.getStatus() != 3) throw new BusinessException("订单尚未完成，暂不能评价");
        if (dto.getOrderId() != null && !Objects.equals(dto.getOrderId(), o.getId()))
            throw new BusinessException("订单信息不一致");

        if (reviewMapper.selectCount(new LambdaQueryWrapper<Review>()
                .eq(Review::getOrderItemId, item.getId())) > 0)
            throw new BusinessException("该票种已经评价过了");

        int rating = dto.getRating() == null ? 0 : dto.getRating();
        if (rating < 1 || rating > 5) throw new BusinessException("请选择 1-5 星评分");
        int service = clampScore(dto.getScoreService());
        int value = clampScore(dto.getScoreValue());

        String content = dto.getContent() == null ? "" : dto.getContent().trim();
        if (content.length() > MAX_CONTENT) throw new BusinessException("评价内容最多 " + MAX_CONTENT + " 字");

        List<String> images = new ArrayList<>();
        if (dto.getImages() != null) {
            for (String u : dto.getImages()) {
                if (u == null || u.isBlank()) continue;
                if (!u.startsWith("/uploads/")) throw new BusinessException("图片地址不合法");
                if (!images.contains(u)) images.add(u);
                if (images.size() > MAX_IMAGES) throw new BusinessException("最多上传 " + MAX_IMAGES + " 张图片");
            }
        }
        if (content.isEmpty() && images.isEmpty()) throw new BusinessException("至少写一句评价或上传一张图片");

        Product p = productMapper.selectById(item.getProductId());
        if (p == null || p.getSpotId() == null) throw new BusinessException("该票种未关联景点，暂不支持评价");

        Review r = new Review();
        r.setOrderId(o.getId());
        r.setOrderItemId(item.getId());
        r.setUserId(userId);
        r.setSpotId(p.getSpotId());
        r.setProductId(item.getProductId());
        r.setProductName(item.getProductName());
        r.setRating(rating);
        r.setScoreService(service);
        r.setScoreValue(value);
        r.setContent(content);
        r.setImages(images.isEmpty() ? null : String.join(",", images));
        r.setAnonymous(Boolean.TRUE.equals(dto.getAnonymous()) ? 1 : 0);
        r.setStatus(1); // 先展示后审核，后台可隐藏
        r.setCreateTime(LocalDateTime.now());
        reviewMapper.insert(r);

        refreshSpotRating(r.getSpotId());

        Map<String, Object> out = new HashMap<>();
        out.put("id", r.getId());
        out.put("rating", r.getRating());
        return out;
    }

    /** 景点评价列表 + 评分概览 */
    public Map<String, Object> listBySpot(Long spotId, String filter, Integer current, Integer size) {
        Page<Review> page = new Page<>(current == null ? 1 : current, size == null ? 10 : size);
        LambdaQueryWrapper<Review> qw = new LambdaQueryWrapper<Review>()
                .eq(Review::getSpotId, spotId).eq(Review::getStatus, 1);
        if ("good".equals(filter)) qw.ge(Review::getRating, 4);
        else if ("mid".equals(filter)) qw.eq(Review::getRating, 3);
        else if ("bad".equals(filter)) qw.le(Review::getRating, 2);
        else if ("image".equals(filter)) qw.isNotNull(Review::getImages).ne(Review::getImages, "");
        qw.orderByDesc(Review::getCreateTime).orderByDesc(Review::getId);

        IPage<Review> p = reviewMapper.selectPage(page, qw);
        Map<Long, User> users = loadUsers(p.getRecords());

        PageResult<Map<String, Object>> pr = new PageResult<>();
        pr.setRecords(p.getRecords().stream().map(r -> toClient(r, users.get(r.getUserId()))).toList());
        pr.setTotal(p.getTotal());
        pr.setSize(p.getSize());
        pr.setCurrent(p.getCurrent());

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("page", pr);
        out.put("summary", summary(spotId));
        return out;
    }

    /** 景点评分概览：均分、总数、星级分布、维度均分、有图数 */
    private Map<String, Object> summary(Long spotId) {
        Map<String, Object> row = jdbc.queryForMap(
                "SELECT COUNT(*) total, ROUND(AVG(rating),1) avg, " +
                "ROUND(AVG(score_service),1) serviceAvg, ROUND(AVG(score_value),1) valueAvg, " +
                "SUM(CASE WHEN images IS NOT NULL AND images <> '' THEN 1 ELSE 0 END) imageCount " +
                "FROM review WHERE spot_id = ? AND status = 1", spotId);

        int[] counts = new int[6];
        int total = 0;
        for (Map<String, Object> d : jdbc.queryForList(
                "SELECT rating, COUNT(*) c FROM review WHERE spot_id = ? AND status = 1 GROUP BY rating", spotId)) {
            int star = num(d.get("rating"));
            if (star >= 1 && star <= 5) { counts[star] = num(d.get("c")); total += counts[star]; }
        }

        List<Map<String, Object>> dist = new ArrayList<>();
        for (int star = 5; star >= 1; star--) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("star", star);
            m.put("count", counts[star]);
            m.put("percent", total == 0 ? 0 : Math.round(counts[star] * 100.0 / total));
            dist.add(m);
        }

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("total", total);
        out.put("avg", row.get("avg") == null ? 0 : new BigDecimal(row.get("avg").toString()).doubleValue());
        out.put("serviceAvg", row.get("serviceAvg") == null ? 0 : new BigDecimal(row.get("serviceAvg").toString()).doubleValue());
        out.put("valueAvg", row.get("valueAvg") == null ? 0 : new BigDecimal(row.get("valueAvg").toString()).doubleValue());
        out.put("imageCount", num(row.get("imageCount")));
        out.put("dist", dist);
        return out;
    }

    /** 我的评价 */
    public PageResult<Map<String, Object>> myReviews(Long userId, Integer current, Integer size) {
        Page<Review> page = new Page<>(current == null ? 1 : current, size == null ? 10 : size);
        IPage<Review> p = reviewMapper.selectPage(page, new LambdaQueryWrapper<Review>()
                .eq(Review::getUserId, userId).orderByDesc(Review::getCreateTime));

        Map<Long, ScenicSpot> spots = loadSpots(p.getRecords().stream()
                .map(Review::getSpotId).collect(Collectors.toSet()));

        PageResult<Map<String, Object>> r = new PageResult<>();
        r.setRecords(p.getRecords().stream().map(x -> {
            Map<String, Object> m = toClient(x, null);
            ScenicSpot s = spots.get(x.getSpotId());
            m.put("spotName", s == null ? "景点已下架" : s.getName());
            m.put("spotCover", s == null ? null : s.getCoverImage());
            m.put("status", x.getStatus());
            m.put("reply", x.getReply());
            m.put("replyTime", x.getReplyTime());
            m.put("orderId", x.getOrderId());
            return m;
        }).toList());
        r.setTotal(p.getTotal());
        r.setSize(p.getSize());
        r.setCurrent(p.getCurrent());
        return r;
    }

    /** 待评价：已支付/已完成的订单里还没评价的票种 */
    public List<Map<String, Object>> pending(Long userId) {
        return jdbc.queryForList(
                "SELECT oi.id itemId, oi.product_id productId, oi.product_name productName, " +
                "oi.product_image productImage, oi.price, oi.quantity, " +
                "o.id orderId, o.order_no orderNo, o.pay_time payTime, " +
                "p.spot_id spotId, s.name spotName, s.cover_image spotCover " +
                "FROM order_item oi " +
                "JOIN orders o ON o.id = oi.order_id " +
                "LEFT JOIN product p ON p.id = oi.product_id " +
                "LEFT JOIN scenic_spot s ON s.id = p.spot_id " +
                "WHERE o.user_id = ? AND o.status IN (1,3) " +
                "AND NOT EXISTS (SELECT 1 FROM review r WHERE r.order_item_id = oi.id) " +
                "ORDER BY o.pay_time DESC, oi.id", userId);
    }

    // ------------------------------------------------------------------
    // 后台
    // ------------------------------------------------------------------

    public PageResult<Map<String, Object>> adminList(String keyword, Integer rating, Integer status,
                                                     Integer current, Integer size) {
        int cur = current == null || current < 1 ? 1 : current;
        int sz = size == null || size < 1 ? 10 : size;

        StringBuilder where = new StringBuilder(" WHERE 1 = 1 ");
        List<Object> args = new ArrayList<>();
        if (rating != null && rating >= 1 && rating <= 5) { where.append(" AND r.rating = ? "); args.add(rating); }
        if (status != null) { where.append(" AND r.status = ? "); args.add(status); }
        if (keyword != null && !keyword.isBlank()) {
            where.append(" AND (r.content LIKE ? OR r.product_name LIKE ? OR s.name LIKE ? OR u.nickname LIKE ? OR u.username LIKE ?) ");
            String like = "%" + keyword.trim() + "%";
            for (int i = 0; i < 5; i++) args.add(like);
        }

        Long total = jdbc.queryForObject(
                "SELECT COUNT(*) FROM review r " +
                "LEFT JOIN user u ON u.id = r.user_id " +
                "LEFT JOIN scenic_spot s ON s.id = r.spot_id " + where,
                Long.class, args.toArray());

        List<Object> pageArgs = new ArrayList<>(args);
        pageArgs.add(sz);
        pageArgs.add((cur - 1) * sz);
        List<Map<String, Object>> rows = jdbc.queryForList(
                "SELECT r.id, r.order_id orderId, r.order_item_id orderItemId, r.user_id userId, " +
                "r.spot_id spotId, r.product_id productId, r.product_name productName, " +
                "r.rating, r.score_service scoreService, r.score_value scoreValue, " +
                "r.content, r.images, r.anonymous, r.status, r.reply, r.reply_time replyTime, " +
                "r.create_time createTime, " +
                "u.username, u.nickname, u.avatar, s.name spotName, s.cover_image spotCover " +
                "FROM review r " +
                "LEFT JOIN user u ON u.id = r.user_id " +
                "LEFT JOIN scenic_spot s ON s.id = r.spot_id " + where +
                " ORDER BY r.create_time DESC, r.id DESC LIMIT ? OFFSET ?", pageArgs.toArray());

        for (Map<String, Object> m : rows) {
            m.put("images", splitImages(m.get("images")));
            int anon = num(m.get("anonymous"));
            m.put("anonymous", anon);
            m.put("displayName", anon == 1 ? "匿名用户" : displayName(m.get("nickname"), m.get("username")));
            if (anon == 1) m.put("avatar", null);
        }

        PageResult<Map<String, Object>> pr = new PageResult<>();
        pr.setRecords(rows);
        pr.setTotal(total == null ? 0 : total);
        pr.setSize(sz);
        pr.setCurrent(cur);
        return pr;
    }

    /** 显示 / 隐藏，隐藏后要重算景点均分 */
    @Transactional
    public void setStatus(Long id, Integer status) {
        if (status == null || (status != 1 && status != 2)) throw new BusinessException("状态不合法");
        Review r = reviewMapper.selectById(id);
        if (r == null) throw new BusinessException("评价不存在");
        r.setStatus(status);
        reviewMapper.updateById(r);
        refreshSpotRating(r.getSpotId());
    }

    /** 官方回复；传空表示撤销回复 */
    @Transactional
    public void reply(Long id, String reply) {
        Review r = reviewMapper.selectById(id);
        if (r == null) throw new BusinessException("评价不存在");
        String txt = reply == null ? "" : reply.trim();
        if (txt.length() > MAX_REPLY) throw new BusinessException("回复最多 " + MAX_REPLY + " 字");
        boolean firstReply = (r.getReply() == null || r.getReply().isBlank()) && !txt.isEmpty();
        r.setReply(txt.isEmpty() ? null : txt);
        r.setReplyTime(txt.isEmpty() ? null : LocalDateTime.now());
        reviewMapper.updateById(r);

        // 只在第一次回复时通知，之后管理员反复修改回复不再重复打扰
        if (firstReply) {
            notificationService.notify(r.getUserId(), null, "REVIEW", "你的评价收到官方回复",
                    txt, "SPOT", r.getSpotId());
        }
    }

    @Transactional
    public void delete(Long id) {
        Review r = reviewMapper.selectById(id);
        if (r == null) throw new BusinessException("评价不存在");
        reviewMapper.deleteById(id);
        refreshSpotRating(r.getSpotId());
    }

    // ------------------------------------------------------------------
    // 内部工具
    // ------------------------------------------------------------------

    /** 重算景点均分与评价数；无有效评价时均分归零（显示层按 reviewCount 判断"暂无评价"） */
    private void refreshSpotRating(Long spotId) {
        if (spotId == null) return;
        ScenicSpot s = spotMapper.selectById(spotId);
        if (s == null) return;
        BigDecimal avg = reviewMapper.avgRating(spotId);
        int count = reviewMapper.countBySpot(spotId);
        // 不能用 5.0 兜底：零评价的景点会因此在"评分最高"排序里排到真实高分景点前面
        s.setRating(avg == null ? BigDecimal.ZERO : avg);
        s.setReviewCount(count);
        spotMapper.updateById(s);
    }

    private Map<String, Object> toClient(Review r, User u) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", r.getId());
        m.put("rating", r.getRating());
        m.put("scoreService", r.getScoreService());
        m.put("scoreValue", r.getScoreValue());
        m.put("content", r.getContent());
        m.put("images", splitImages(r.getImages()));
        m.put("productName", r.getProductName());
        m.put("createTime", r.getCreateTime());
        m.put("reply", r.getReply());
        m.put("replyTime", r.getReplyTime());
        int anon = r.getAnonymous() == null ? 0 : r.getAnonymous();
        m.put("anonymous", anon);
        m.put("userName", anon == 1 || u == null
                ? "匿名用户"
                : displayName(u.getNickname(), u.getUsername()));
        m.put("avatar", anon == 1 || u == null ? null : u.getAvatar());
        return m;
    }

    private Map<Long, User> loadUsers(List<Review> list) {
        Set<Long> ids = list.stream().map(Review::getUserId).filter(Objects::nonNull).collect(Collectors.toSet());
        if (ids.isEmpty()) return Collections.emptyMap();
        return userMapper.selectBatchIds(ids).stream().collect(Collectors.toMap(User::getId, x -> x));
    }

    private Map<Long, ScenicSpot> loadSpots(Set<Long> ids) {
        if (ids == null || ids.isEmpty()) return Collections.emptyMap();
        return spotMapper.selectBatchIds(ids).stream().collect(Collectors.toMap(ScenicSpot::getId, x -> x));
    }

    private static List<String> splitImages(Object raw) {
        if (raw == null) return new ArrayList<>();
        String s = raw.toString().trim();
        if (s.isEmpty()) return new ArrayList<>();
        return Arrays.stream(s.split(",")).map(String::trim).filter(x -> !x.isEmpty()).toList();
    }

    private static String displayName(Object nickname, Object username) {
        String n = nickname == null ? "" : nickname.toString().trim();
        if (!n.isEmpty()) return n;
        String u = username == null ? "" : username.toString().trim();
        return u.isEmpty() ? "旅行者" : u;
    }

    private static int num(Object o) {
        return o == null ? 0 : ((Number) o).intValue();
    }

    private static int clampScore(Integer v) {
        if (v == null) return 0;
        return Math.max(0, Math.min(5, v));
    }
}
