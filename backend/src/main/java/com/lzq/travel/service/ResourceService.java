package com.lzq.travel.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lzq.travel.common.BusinessException;
import com.lzq.travel.common.PageResult;
import com.lzq.travel.entity.*;
import com.lzq.travel.mapper.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
public class ResourceService {
    @Autowired private DestinationMapper destinationMapper;
    @Autowired private ScenicSpotMapper spotMapper;
    @Autowired private SpotImageMapper spotImageMapper;
    @Autowired private ProductMapper productMapper;
    @Autowired private OrderItemMapper orderItemMapper;
    @Autowired private GuideMapper guideMapper;
    @Autowired private UserMapper userMapper;

    /** 目的地列表（公开） */
    public List<Destination> destinations() {
        return destinationMapper.selectList(new LambdaQueryWrapper<Destination>()
                .eq(Destination::getStatus, 1).orderByDesc(Destination::getHotLevel));
    }

    /** 景点检索（公开） */
    public PageResult<Map<String,Object>> spots(Integer current, Integer size, Long destinationId, String keyword, String sort) {
        Page<ScenicSpot> page = new Page<>(current == null ? 1 : current, size == null ? 10 : size);
        LambdaQueryWrapper<ScenicSpot> qw = new LambdaQueryWrapper<>();
        qw.eq(ScenicSpot::getStatus, 1);
        qw.eq(destinationId != null, ScenicSpot::getDestinationId, destinationId);
        qw.and(keyword != null && !keyword.isBlank(), w -> w.like(ScenicSpot::getName, keyword)
                .or().like(ScenicSpot::getDescription, keyword));
        if ("rating".equals(sort)) {
            // 先比评分，再比评价数：同分时有更多人评价的更可信；零评价景点 rating=0 自然沉底
            qw.orderByDesc(ScenicSpot::getRating).orderByDesc(ScenicSpot::getReviewCount);
        }
        else if ("hot".equals(sort)) qw.orderByDesc(ScenicSpot::getViewCount);
        else qw.orderByDesc(ScenicSpot::getId);
        IPage<ScenicSpot> p = spotMapper.selectPage(page, qw);
        PageResult<Map<String,Object>> r = new PageResult<>();
        List<Map<String,Object>> list = new ArrayList<>();
        for (ScenicSpot s : p.getRecords()) list.add(spotCard(s));
        r.setRecords(list); r.setTotal(p.getTotal()); r.setSize(p.getSize()); r.setCurrent(p.getCurrent());
        return r;
    }

    private Map<String,Object> spotCard(ScenicSpot s) {
        Map<String,Object> m = new HashMap<>();
        m.put("id", s.getId()); m.put("name", s.getName()); m.put("address", s.getAddress());
        m.put("coverImage", s.getCoverImage()); m.put("ticketPrice", s.getTicketPrice());
        m.put("rating", s.getRating()); m.put("description", s.getDescription());
        m.put("reviewCount", s.getReviewCount());
        m.put("viewCount", s.getViewCount()); m.put("destinationId", s.getDestinationId());
        return m;
    }

    /** 景点详情：浏览量+1，含图集与该景点可售票种 */
    @Transactional
    public Map<String,Object> spotDetail(Long id) {
        ScenicSpot s = spotMapper.selectById(id);
        if (s == null || s.getStatus() != 1) throw new BusinessException("景点不存在或已下架");
        s.setViewCount((s.getViewCount() == null ? 0 : s.getViewCount()) + 1);
        spotMapper.updateById(s);
        Map<String,Object> m = spotCard(s);
        m.put("openTime", s.getOpenTime()); m.put("longitude", s.getLongitude()); m.put("latitude", s.getLatitude());
        m.put("images", spotImageMapper.selectList(new LambdaQueryWrapper<SpotImage>()
                .eq(SpotImage::getSpotId, id).orderByAsc(SpotImage::getSortOrder)).stream().map(SpotImage::getImageUrl).toList());
        m.put("products", productMapper.selectList(new LambdaQueryWrapper<Product>()
                .eq(Product::getSpotId, id).eq(Product::getStatus, 1)));
        Destination d = destinationMapper.selectById(s.getDestinationId());
        m.put("destinationName", d == null ? null : d.getName());
        return m;
    }

    /** ---------- 后台维护 ---------- */
    public List<Destination> adminDestinations() {
        return destinationMapper.selectList(new LambdaQueryWrapper<Destination>().orderByDesc(Destination::getHotLevel));
    }
    public Long saveDestination(Destination d) {
        if (d.getId() != null) { destinationMapper.updateById(d); return d.getId(); }
        destinationMapper.insert(d); return d.getId();
    }
    public void deleteDestination(Long id) {
        if (spotMapper.selectCount(new LambdaQueryWrapper<ScenicSpot>().eq(ScenicSpot::getDestinationId, id)) > 0)
            throw new BusinessException("该目的地还有景点，不能删除");
        destinationMapper.deleteById(id);
    }

    public List<ScenicSpot> adminSpots() {
        return spotMapper.selectList(new LambdaQueryWrapper<ScenicSpot>().orderByDesc(ScenicSpot::getId));
    }
    @Transactional
    public Long saveSpot(ScenicSpot s, List<String> images) {
        if (s.getId() != null) { spotMapper.updateById(s); }
        else { s.setViewCount(0); s.setStatus(s.getStatus() == null ? 1 : s.getStatus()); spotMapper.insert(s); }
        if (images != null) {
            spotImageMapper.delete(new LambdaQueryWrapper<SpotImage>().eq(SpotImage::getSpotId, s.getId()));
            int i = 0;
            for (String url : images) if (url != null && !url.isBlank()) spotImageMapper.insert(new SpotImage(null, s.getId(), url, i++));
        }
        return s.getId();
    }
    public void deleteSpot(Long id) {
        if (productMapper.selectCount(new LambdaQueryWrapper<Product>().eq(Product::getSpotId, id)) > 0)
            throw new BusinessException("该景点还有票种产品，不能删除");
        spotMapper.deleteById(id);
        spotImageMapper.delete(new LambdaQueryWrapper<SpotImage>().eq(SpotImage::getSpotId, id));
    }

    /** ---------- 票种与库存 ---------- */
    public List<Product> products(Long spotId, Integer current, Integer size) {
        Page<Product> page = new Page<>(current == null ? 1 : current, size == null ? 20 : size);
        IPage<Product> p = productMapper.selectPage(page, new LambdaQueryWrapper<Product>()
                .eq(Product::getStatus, 1).eq(spotId != null, Product::getSpotId, spotId));
        return p.getRecords();
    }
    public List<Product> adminProducts() {
        return productMapper.selectList(new LambdaQueryWrapper<Product>().orderByDesc(Product::getId));
    }
    public Long saveProduct(Product p) {
        if (p.getId() != null) { productMapper.updateById(p); return p.getId(); }
        p.setSales(0); p.setCreateTime(new Date().toInstant().atZone(java.time.ZoneId.systemDefault()).toLocalDateTime());
        productMapper.insert(p); return p.getId();
    }
    /**
     * 删除票种。
     * order_item.product_id 上建有 RESTRICT 外键，且订单明细保存了商品快照，
     * 一旦该票种产生过订单就不能物理删除（否则历史订单失去追溯依据），
     * 这里提前拦截并给出业务提示，避免直接抛数据库异常。
     */
    public void deleteProduct(Long id) {
        if (orderItemMapper.selectCount(new LambdaQueryWrapper<OrderItem>().eq(OrderItem::getProductId, id)) > 0)
            throw new BusinessException("该票种已产生订单记录，不能删除；如停止售卖请将状态改为下架");
        productMapper.deleteById(id);
    }

    /** ---------- 目的地详情 ---------- */

    /**
     * 目的地详情：目的地本体 + 下属景点（带最低票价）+ 该目的地的攻略 + 汇总统计。
     * 景点与攻略都只取对外可见的（status=1 / status=2），避免把待审内容漏到前台。
     */
    public Map<String,Object> destinationDetail(Long id) {
        Destination d = destinationMapper.selectById(id);
        if (d == null || d.getStatus() == null || d.getStatus() != 1)
            throw new BusinessException("目的地不存在或已下线");

        Map<String,Object> m = new HashMap<>();
        m.put("id", d.getId()); m.put("name", d.getName());
        m.put("province", d.getProvince()); m.put("city", d.getCity());
        m.put("description", d.getDescription()); m.put("coverImage", d.getCoverImage());
        m.put("hotLevel", d.getHotLevel());

        List<ScenicSpot> spots = spotMapper.selectList(new LambdaQueryWrapper<ScenicSpot>()
                .eq(ScenicSpot::getDestinationId, id).eq(ScenicSpot::getStatus, 1)
                .orderByDesc(ScenicSpot::getRating).orderByDesc(ScenicSpot::getViewCount));

        List<Map<String,Object>> spotCards = new ArrayList<>();
        java.math.BigDecimal minPrice = null;
        long productTotal = 0;
        for (ScenicSpot s : spots) {
            Map<String,Object> c = spotCard(s);
            List<Product> ps = productMapper.selectList(new LambdaQueryWrapper<Product>()
                    .eq(Product::getSpotId, s.getId()).eq(Product::getStatus, 1));
            java.math.BigDecimal low = ps.stream().map(Product::getPrice)
                    .filter(Objects::nonNull).min(java.math.BigDecimal::compareTo).orElse(null);
            c.put("lowPrice", low);
            c.put("productCount", ps.size());
            productTotal += ps.size();
            if (low != null && low.compareTo(java.math.BigDecimal.ZERO) > 0
                    && (minPrice == null || low.compareTo(minPrice) < 0)) minPrice = low;
            spotCards.add(c);
        }
        m.put("spots", spotCards);
        m.put("spotCount", spotCards.size());
        m.put("productCount", productTotal);
        m.put("minPrice", minPrice);

        List<Guide> guides = guideMapper.selectList(new LambdaQueryWrapper<Guide>()
                .eq(Guide::getDestinationId, id).eq(Guide::getStatus, 2)
                .orderByDesc(Guide::getIsTop).orderByDesc(Guide::getIsEssence)
                .orderByDesc(Guide::getCreateTime).last("LIMIT 6"));
        m.put("guides", guides.stream().map(this::guideMiniCard).toList());
        m.put("guideCount", guideMapper.selectCount(new LambdaQueryWrapper<Guide>()
                .eq(Guide::getDestinationId, id).eq(Guide::getStatus, 2)));
        return m;
    }

    private Map<String,Object> guideMiniCard(Guide g) {
        Map<String,Object> m = new HashMap<>();
        m.put("id", g.getId()); m.put("title", g.getTitle()); m.put("summary", g.getSummary());
        m.put("coverImage", g.getCoverImage()); m.put("viewCount", g.getViewCount());
        m.put("likeCount", g.getLikeCount()); m.put("isTop", g.getIsTop()); m.put("isEssence", g.getIsEssence());
        User u = userMapper.selectById(g.getUserId());
        m.put("authorId", g.getUserId());
        m.put("authorName", u == null ? "匿名" : (u.getNickname() == null ? u.getUsername() : u.getNickname()));
        return m;
    }

    /** ---------- 统一搜索 ---------- */

    /** 每类结果的展示上限，前端做分组 Tab，不需要一次给太多 */
    private static final int SEARCH_LIMIT = 8;

    /**
     * 统一搜索：一次请求同时检索景点、攻略、目的地。
     * 关键词为空时直接返回空结果，不返回全表（避免无意义的整库兜底）。
     */
    public Map<String,Object> search(String keyword) {
        Map<String,Object> m = new HashMap<>();
        String kw = keyword == null ? "" : keyword.trim();
        m.put("keyword", kw);
        if (kw.isEmpty()) {
            m.put("spots", List.of()); m.put("guides", List.of()); m.put("destinations", List.of());
            m.put("spotTotal", 0L); m.put("guideTotal", 0L); m.put("destTotal", 0L); m.put("total", 0L);
            return m;
        }

        List<ScenicSpot> spots = spotMapper.selectList(new LambdaQueryWrapper<ScenicSpot>()
                .eq(ScenicSpot::getStatus, 1)
                .and(w -> w.like(ScenicSpot::getName, kw).or().like(ScenicSpot::getDescription, kw)
                        .or().like(ScenicSpot::getAddress, kw))
                .orderByDesc(ScenicSpot::getViewCount).last("LIMIT " + SEARCH_LIMIT));
        List<Guide> guides = guideMapper.selectList(new LambdaQueryWrapper<Guide>()
                .eq(Guide::getStatus, 2)
                .and(w -> w.like(Guide::getTitle, kw).or().like(Guide::getSummary, kw))
                .orderByDesc(Guide::getIsTop).orderByDesc(Guide::getIsEssence)
                .orderByDesc(Guide::getViewCount).last("LIMIT " + SEARCH_LIMIT));
        List<Destination> dests = destinationMapper.selectList(new LambdaQueryWrapper<Destination>()
                .eq(Destination::getStatus, 1)
                .and(w -> w.like(Destination::getName, kw).or().like(Destination::getProvince, kw)
                        .or().like(Destination::getCity, kw).or().like(Destination::getDescription, kw))
                .orderByDesc(Destination::getHotLevel).last("LIMIT 4"));

        long spotTotal = spotMapper.selectCount(new LambdaQueryWrapper<ScenicSpot>()
                .eq(ScenicSpot::getStatus, 1)
                .and(w -> w.like(ScenicSpot::getName, kw).or().like(ScenicSpot::getDescription, kw)
                        .or().like(ScenicSpot::getAddress, kw)));
        long guideTotal = guideMapper.selectCount(new LambdaQueryWrapper<Guide>()
                .eq(Guide::getStatus, 2)
                .and(w -> w.like(Guide::getTitle, kw).or().like(Guide::getSummary, kw)));

        m.put("spots", spots.stream().map(this::spotCard).toList());
        m.put("guides", guides.stream().map(this::guideMiniCard).toList());
        m.put("destinations", dests);
        m.put("spotTotal", spotTotal);
        m.put("guideTotal", guideTotal);
        m.put("destTotal", (long) dests.size());
        m.put("total", spotTotal + guideTotal + dests.size());
        return m;
    }
}
