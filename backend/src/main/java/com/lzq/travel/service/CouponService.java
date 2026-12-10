package com.lzq.travel.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.lzq.travel.common.BusinessException;
import com.lzq.travel.entity.*;
import com.lzq.travel.mapper.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.*;

/**
 * 优惠券。两条关键约束：
 * 1) 发行量用 UPDATE ... WHERE taken &lt; total 原子占用，杜绝并发超发；
 * 2) 下单即占用券（status 0→1），取消/超时/退款统一走 releaseByOrder 释放，
 *    保证券不会因为订单流程中断而永久锁死。
 */
@Service
public class CouponService {
    @Autowired private CouponMapper couponMapper;
    @Autowired private UserCouponMapper userCouponMapper;
    @Autowired private ScenicSpotMapper spotMapper;
    @Autowired private CartMapperHolder holder;
    @Autowired private ProductMapper productMapper;

    /** 下单时校验通过的券：订单只落 user_couponId，折扣金额由这里算出来 */
    public record AppliedCoupon(Long userCouponId, Long couponId, String name, BigDecimal discount) {}

    // ============================================================
    // 领券中心
    // ============================================================
    public List<Map<String, Object>> center(Long userId) {
        LocalDateTime now = LocalDateTime.now();
        List<Coupon> list = couponMapper.selectList(new LambdaQueryWrapper<Coupon>()
                .eq(Coupon::getStatus, 1).gt(Coupon::getEndTime, now)
                .orderByAsc(Coupon::getThreshold).orderByAsc(Coupon::getId));

        Map<Long, Long> mine = new HashMap<>();
        if (userId != null && !list.isEmpty()) {
            List<Long> ids = new ArrayList<>();
            list.forEach(c -> ids.add(c.getId()));
            for (UserCoupon uc : userCouponMapper.selectList(new LambdaQueryWrapper<UserCoupon>()
                    .eq(UserCoupon::getUserId, userId).in(UserCoupon::getCouponId, ids))) {
                mine.merge(uc.getCouponId(), 1L, Long::sum);
            }
        }
        List<Map<String, Object>> out = new ArrayList<>();
        for (Coupon c : list) {
            long my = mine.getOrDefault(c.getId(), 0L);
            Map<String, Object> m = base(c);
            m.put("myCount", my);
            String block = blockReason(c, my, now);
            m.put("canReceive", block == null);
            m.put("blockReason", block);
            out.add(m);
        }
        return out;
    }

    /** 还能不能领；null 表示可以领 */
    private String blockReason(Coupon c, long myCount, LocalDateTime now) {
        if (now.isBefore(c.getStartTime())) return "未开始";
        if (now.isAfter(c.getEndTime())) return "已结束";
        if (c.getTotal() != null && c.getTotal() > 0 && c.getTaken() != null && c.getTaken() >= c.getTotal()) return "已抢光";
        int per = c.getPerUser() == null || c.getPerUser() < 1 ? 1 : c.getPerUser();
        if (myCount >= per) return "已领取";
        return null;
    }

    @Transactional
    public void receive(Long couponId, Long userId) {
        Coupon c = couponMapper.selectById(couponId);
        if (c == null || c.getStatus() == null || c.getStatus() != 1) throw new BusinessException("优惠券不存在或已停发");
        long my = userCouponMapper.selectCount(new LambdaQueryWrapper<UserCoupon>()
                .eq(UserCoupon::getUserId, userId).eq(UserCoupon::getCouponId, couponId));
        String block = blockReason(c, my, LocalDateTime.now());
        if (block != null) {
            throw new BusinessException("已领取".equals(block)
                    ? "每人限领 " + (c.getPerUser() == null ? 1 : c.getPerUser()) + " 张" : "优惠券" + block);
        }
        // 先占发行量再插领取记录：占不到就直接失败，不会出现"记录插了但券超发"
        if (couponMapper.takeOne(couponId) == 0) throw new BusinessException("来晚了，这张券已经抢光");
        UserCoupon uc = new UserCoupon();
        uc.setUserId(userId); uc.setCouponId(couponId); uc.setStatus(0);
        uc.setReceiveTime(LocalDateTime.now());
        uc.setExpireTime(c.getEndTime());
        userCouponMapper.insert(uc);
    }

    // ============================================================
    // 我的券 / 下单可用券
    // ============================================================
    public List<Map<String, Object>> myCoupons(Long userId, Integer status) {
        expireStale(userId);
        List<UserCoupon> list = userCouponMapper.selectList(new LambdaQueryWrapper<UserCoupon>()
                .eq(UserCoupon::getUserId, userId)
                .eq(status != null, UserCoupon::getStatus, status)
                .orderByAsc(UserCoupon::getStatus).orderByAsc(UserCoupon::getExpireTime));
        Map<Long, Coupon> coupons = batchCoupon(list);
        List<Map<String, Object>> out = new ArrayList<>();
        for (UserCoupon uc : list) {
            Coupon c = coupons.get(uc.getCouponId());
            if (c == null) continue;
            Map<String, Object> m = base(c);
            m.put("userCouponId", uc.getId());
            m.put("status", uc.getStatus());
            m.put("receiveTime", uc.getReceiveTime());
            m.put("useTime", uc.getUseTime());
            m.put("expireTime", uc.getExpireTime());
            m.put("orderId", uc.getOrderId());
            out.add(m);
        }
        return out;
    }

    /**
     * 结算页可用券。金额门槛在这里判，景点范围也尽量判：
     * 传入 cartIds 就能反查票种所属景点，前端可以把"仅限西湖"的券置灰而不是等到提交才报错。
     */
    public List<Map<String, Object>> usable(Long userId, BigDecimal amount, String cartIds) {
        expireStale(userId);
        BigDecimal amt = amount == null ? BigDecimal.ZERO : amount;
        Set<Long> spotIds = resolveSpotIds(cartIds);

        List<UserCoupon> list = userCouponMapper.selectList(new LambdaQueryWrapper<UserCoupon>()
                .eq(UserCoupon::getUserId, userId).eq(UserCoupon::getStatus, 0)
                .gt(UserCoupon::getExpireTime, LocalDateTime.now())
                .orderByAsc(UserCoupon::getExpireTime));
        Map<Long, Coupon> coupons = batchCoupon(list);

        List<Map<String, Object>> out = new ArrayList<>();
        for (UserCoupon uc : list) {
            Coupon c = coupons.get(uc.getCouponId());
            if (c == null) continue;
            Map<String, Object> m = base(c);
            m.put("userCouponId", uc.getId());
            m.put("expireTime", uc.getExpireTime());
            String block = null;
            if (amt.compareTo(c.getThreshold()) < 0) {
                block = "还差 ¥" + money(c.getThreshold().subtract(amt)) + " 可用";
            } else if (c.getScope() != null && c.getScope() == 1 && !spotIds.isEmpty()
                    && !spotIds.contains(c.getScopeId())) {
                block = "仅限「" + spotName(c.getScopeId()) + "」使用";
            }
            m.put("usable", block == null);
            m.put("blockReason", block);
            m.put("discount", block == null ? calcDiscount(c, amt) : BigDecimal.ZERO);
            out.add(m);
        }
        // 可用的排前面，同组里省得多的排前面
        out.sort((a, b) -> {
            boolean ua = Boolean.TRUE.equals(a.get("usable")), ub = Boolean.TRUE.equals(b.get("usable"));
            if (ua != ub) return ua ? -1 : 1;
            return ((BigDecimal) b.get("discount")).compareTo((BigDecimal) a.get("discount"));
        });
        return out;
    }

    /** 下单前严格校验：券归属、状态、有效期、门槛、景点范围，任何一条不满足都拒绝下单 */
    public AppliedCoupon validate(Long userCouponId, Long userId, BigDecimal amount, Set<Long> spotIds) {
        UserCoupon uc = userCouponMapper.selectById(userCouponId);
        if (uc == null || !Objects.equals(uc.getUserId(), userId)) throw new BusinessException("优惠券不存在");
        if (uc.getStatus() == null || uc.getStatus() != 0) throw new BusinessException("该优惠券已使用或已过期");
        if (uc.getExpireTime().isBefore(LocalDateTime.now())) throw new BusinessException("该优惠券已过期");
        Coupon c = couponMapper.selectById(uc.getCouponId());
        if (c == null) throw new BusinessException("优惠券不存在");
        if (amount.compareTo(c.getThreshold()) < 0)
            throw new BusinessException("订单满 ¥" + money(c.getThreshold()) + " 才能使用该券");
        if (c.getScope() != null && c.getScope() == 1
                && (spotIds == null || !spotIds.contains(c.getScopeId())))
            throw new BusinessException("该券仅限「" + spotName(c.getScopeId()) + "」使用");
        BigDecimal d = calcDiscount(c, amount);
        if (d.compareTo(BigDecimal.ZERO) <= 0) throw new BusinessException("该券在本单不可抵扣");
        return new AppliedCoupon(uc.getId(), c.getId(), c.getName(), d);
    }

    /** 下单成功后把券置为已使用；条件更新保证同一张券不会被两笔订单同时用掉 */
    public void markUsed(Long userCouponId, Long orderId) {
        int rows = userCouponMapper.update(null, new LambdaUpdateWrapper<UserCoupon>()
                .eq(UserCoupon::getId, userCouponId).eq(UserCoupon::getStatus, 0)
                .set(UserCoupon::getStatus, 1).set(UserCoupon::getOrderId, orderId)
                .set(UserCoupon::getUseTime, LocalDateTime.now()));
        if (rows == 0) throw new BusinessException("优惠券已被使用，请重新下单");
    }

    /** 订单取消/超时/退款时释放券，让它回到"未使用" */
    public void releaseByOrder(Long orderId) {
        userCouponMapper.update(null, new LambdaUpdateWrapper<UserCoupon>()
                .eq(UserCoupon::getOrderId, orderId).eq(UserCoupon::getStatus, 1)
                .set(UserCoupon::getStatus, 0)
                .set(UserCoupon::getOrderId, null)
                .set(UserCoupon::getUseTime, null));
    }

    /** 惰性过期：查券前顺手把到期未用的刷成已过期，省一个定时任务 */
    public void expireStale(Long userId) {
        userCouponMapper.update(null, new LambdaUpdateWrapper<UserCoupon>()
                .eq(UserCoupon::getUserId, userId).eq(UserCoupon::getStatus, 0)
                .lt(UserCoupon::getExpireTime, LocalDateTime.now())
                .set(UserCoupon::getStatus, 2));
    }

    public Coupon getById(Long id) { return id == null ? null : couponMapper.selectById(id); }

    /** 订单详情里展示用了哪张券，券被删或不存在时前端就不显示这一行 */
    public Map<String, Object> usedInfo(Long userCouponId) {
        if (userCouponId == null) return null;
        UserCoupon uc = userCouponMapper.selectById(userCouponId);
        if (uc == null) return null;
        Coupon c = couponMapper.selectById(uc.getCouponId());
        if (c == null) return null;
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("userCouponId", uc.getId());
        m.put("name", c.getName());
        m.put("desc", desc(c));
        m.put("status", uc.getStatus());
        return m;
    }

    // ============================================================
    // 后台
    // ============================================================
    public List<Map<String, Object>> adminList() {
        List<Coupon> list = couponMapper.selectList(new LambdaQueryWrapper<Coupon>()
                .orderByDesc(Coupon::getId));
        List<Map<String, Object>> out = new ArrayList<>();
        for (Coupon c : list) {
            Map<String, Object> m = base(c);
            m.put("status", c.getStatus());
            m.put("taken", c.getTaken());
            m.put("used", userCouponMapper.selectCount(new LambdaQueryWrapper<UserCoupon>()
                    .eq(UserCoupon::getCouponId, c.getId()).eq(UserCoupon::getStatus, 1)));
            m.put("createTime", c.getCreateTime());
            out.add(m);
        }
        return out;
    }

    public void save(Coupon c) {
        if (c.getName() == null || c.getName().isBlank()) throw new BusinessException("请填写券名");
        if (c.getName().trim().length() > 60) throw new BusinessException("券名最多 60 字");
        if (c.getThreshold() == null || c.getThreshold().compareTo(BigDecimal.ZERO) < 0)
            throw new BusinessException("门槛金额不能为负");
        if (c.getDiscountValue() == null || c.getDiscountValue().compareTo(BigDecimal.ZERO) <= 0)
            throw new BusinessException("请填写优惠力度");
        if (c.getType() != null && c.getType() == 2) {
            if (c.getDiscountValue().compareTo(BigDecimal.ONE) >= 0)
                throw new BusinessException("折扣率需小于 1，例如 0.85 表示 8.5 折");
        }
        if (c.getStartTime() == null || c.getEndTime() == null) throw new BusinessException("请选择有效期");
        if (!c.getEndTime().isAfter(c.getStartTime())) throw new BusinessException("结束时间需晚于开始时间");
        if (c.getEndTime().isBefore(LocalDateTime.now())) throw new BusinessException("结束时间已过，券发出去也没人能用");
        if (c.getPerUser() == null || c.getPerUser() < 1) c.setPerUser(1);
        if (c.getTotal() == null || c.getTotal() < 0) c.setTotal(0);
        if (c.getScope() == null) c.setScope(0);
        if (c.getScope() == 1 && c.getScopeId() == null) throw new BusinessException("请选择适用景点");
        if (c.getScope() == 0) c.setScopeId(null);
        if (c.getType() == null) c.setType(1);
        if (c.getType() != 2) c.setMaxDiscount(null);
        c.setName(c.getName().trim());

        if (c.getId() == null) {
            c.setTaken(0);
            if (c.getStatus() == null) c.setStatus(1);
            c.setCreateTime(LocalDateTime.now());
            couponMapper.insert(c);
        } else {
            Coupon old = couponMapper.selectById(c.getId());
            if (old == null) throw new BusinessException("优惠券不存在");
            // 发行量不允许调到低于已领取数，否则会出现"已领数量 > 发行量"的矛盾数据
            if (c.getTotal() != null && c.getTotal() > 0 && old.getTaken() != null && c.getTotal() < old.getTaken())
                throw new BusinessException("发行量不能小于已领取的 " + old.getTaken() + " 张");
            c.setTaken(old.getTaken());
            c.setCreateTime(old.getCreateTime());
            couponMapper.updateById(c);
        }
    }

    public void setStatus(Long id, Integer status) {
        Coupon c = couponMapper.selectById(id);
        if (c == null) throw new BusinessException("优惠券不存在");
        c.setStatus(status != null && status == 1 ? 1 : 0);
        couponMapper.updateById(c);
    }

    public void remove(Long id) {
        Coupon c = couponMapper.selectById(id);
        if (c == null) return;
        long taken = userCouponMapper.selectCount(new LambdaQueryWrapper<UserCoupon>().eq(UserCoupon::getCouponId, id));
        if (taken > 0) throw new BusinessException("已有 " + taken + " 张被领取，不能删除，可改为「停发」");
        couponMapper.deleteById(id);
    }

    // ============================================================
    // 工具
    // ============================================================
    /** 折扣计算：满减直接减；折扣按比例减并受封顶约束，任何情况下不超过订单金额 */
    public BigDecimal calcDiscount(Coupon c, BigDecimal amount) {
        if (c == null || amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) return BigDecimal.ZERO;
        BigDecimal d;
        if (c.getType() != null && c.getType() == 2) {
            BigDecimal rate = c.getDiscountValue() == null ? BigDecimal.ONE : c.getDiscountValue();
            d = amount.multiply(BigDecimal.ONE.subtract(rate));
            if (c.getMaxDiscount() != null && c.getMaxDiscount().compareTo(BigDecimal.ZERO) > 0
                    && d.compareTo(c.getMaxDiscount()) > 0) d = c.getMaxDiscount();
        } else {
            d = c.getDiscountValue() == null ? BigDecimal.ZERO : c.getDiscountValue();
        }
        if (d.compareTo(amount) > 0) d = amount;
        return d.setScale(2, RoundingMode.HALF_UP);
    }

    /** cartIds="1,2" → 这些票种对应景点的集合，用于判断「仅限某景点」的券是否适用 */
    public Set<Long> resolveSpotIds(String cartIds) {
        Set<Long> ids = new HashSet<>();
        if (cartIds == null || cartIds.isBlank()) return ids;
        for (String s : cartIds.split(",")) {
            try {
                CartItem ci = holder.cartMapper.selectById(Long.parseLong(s.trim()));
                if (ci == null) continue;
                Product p = productMapper.selectById(ci.getProductId());
                if (p != null && p.getSpotId() != null) ids.add(p.getSpotId());
            } catch (NumberFormatException ignored) { }
        }
        return ids;
    }

    private Map<Long, Coupon> batchCoupon(List<UserCoupon> list) {
        Map<Long, Coupon> map = new HashMap<>();
        if (list.isEmpty()) return map;
        Set<Long> ids = new HashSet<>();
        list.forEach(uc -> ids.add(uc.getCouponId()));
        for (Coupon c : couponMapper.selectBatchIds(ids)) map.put(c.getId(), c);
        return map;
    }

    private Map<String, Object> base(Coupon c) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", c.getId());
        m.put("couponId", c.getId());
        m.put("name", c.getName());
        m.put("type", c.getType());
        m.put("threshold", c.getThreshold());
        m.put("discountValue", c.getDiscountValue());
        m.put("maxDiscount", c.getMaxDiscount());
        m.put("scope", c.getScope());
        m.put("scopeId", c.getScopeId());
        m.put("scopeName", c.getScope() != null && c.getScope() == 1 ? spotName(c.getScopeId()) : null);
        m.put("total", c.getTotal());
        m.put("taken", c.getTaken());
        m.put("perUser", c.getPerUser());
        m.put("startTime", c.getStartTime());
        m.put("endTime", c.getEndTime());
        m.put("remark", c.getRemark());
        m.put("desc", desc(c));
        return m;
    }

    /** 一句话说清这张券怎么用："满200减30" / "满100享8.5折（最高减50）" / "无门槛减10" */
    public String desc(Coupon c) {
        String cond = c.getThreshold() == null || c.getThreshold().compareTo(BigDecimal.ZERO) <= 0
                ? "无门槛" : "满 " + money(c.getThreshold()) + " 元";
        if (c.getType() != null && c.getType() == 2) {
            BigDecimal ten = BigDecimal.TEN;
            String zhe = c.getDiscountValue() == null ? "?" :
                    c.getDiscountValue().multiply(ten).stripTrailingZeros().toPlainString();
            String cap = c.getMaxDiscount() != null && c.getMaxDiscount().compareTo(BigDecimal.ZERO) > 0
                    ? "（最高减 " + money(c.getMaxDiscount()) + " 元）" : "";
            return cond + "享 " + zhe + " 折" + cap;
        }
        return cond + "减 " + money(c.getDiscountValue()) + " 元";
    }

    private String spotName(Long spotId) {
        if (spotId == null) return "指定景点";
        ScenicSpot s = spotMapper.selectById(spotId);
        return s == null ? "指定景点" : s.getName();
    }

    private String money(BigDecimal v) {
        if (v == null) return "0";
        return v.setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
    }
}
