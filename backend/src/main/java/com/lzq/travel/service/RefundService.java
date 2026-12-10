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
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

/**
 * 退款。规则：
 * - 只有已支付(1)/已使用(3)的订单能申请；
 * - 同一订单同时只允许一条「待审核」或「已退款」记录，避免重复退款；
 * - 通过时用条件更新抢占订单状态，库存与销量一起回滚，券返还给用户。
 */
@Service
public class RefundService {
    public static final int MAX_REASON = 200;

    @Autowired private RefundMapper refundMapper;
    @Autowired private OrderMapper orderMapper;
    @Autowired private OrderItemMapper orderItemMapper;
    @Autowired private PaymentMapper paymentMapper;
    @Autowired private ProductMapper productMapper;
    @Autowired private UserMapper userMapper;
    @Autowired private CouponService couponService;
    @Autowired private NotificationService notificationService;

    // ============================================================
    // 用户侧
    // ============================================================
    @Transactional
    public Long apply(Long orderId, String reason, Long userId) {
        Order o = orderMapper.selectById(orderId);
        if (o == null || !Objects.equals(o.getUserId(), userId)) throw new BusinessException("订单不存在");
        if (o.getStatus() == null || (o.getStatus() != 1 && o.getStatus() != 3))
            throw new BusinessException("只有已支付或已使用的订单可以申请退款");
        String r = reason == null ? "" : reason.trim();
        if (r.length() < 4) throw new BusinessException("请简单说明退款原因（至少 4 个字）");
        if (r.length() > MAX_REASON) throw new BusinessException("退款原因最多 " + MAX_REASON + " 字");
        long active = refundMapper.selectCount(new LambdaQueryWrapper<Refund>()
                .eq(Refund::getOrderId, orderId).in(Refund::getStatus, 0, 1));
        if (active > 0) throw new BusinessException("该订单已申请过退款，请勿重复提交");

        Refund f = new Refund();
        f.setRefundNo("RF" + System.currentTimeMillis() + String.format("%03d", new Random().nextInt(1000)));
        f.setOrderId(orderId);
        f.setUserId(userId);
        f.setAmount(o.getPayAmount());
        f.setReason(r);
        f.setStatus(0);
        f.setApplyTime(LocalDateTime.now());
        refundMapper.insert(f);

        notificationService.notify(userId, null, "REFUND", "退款申请已提交",
                "订单 " + o.getOrderNo() + " 的退款申请已提交，审核结果会再通知你", "ORDER", orderId);
        return f.getId();
    }

    /** 订单详情里展示的退款进度，没有申请过返回 null */
    public Map<String, Object> ofOrder(Long orderId) {
        Refund f = refundMapper.selectOne(new LambdaQueryWrapper<Refund>()
                .eq(Refund::getOrderId, orderId).orderByDesc(Refund::getId).last("LIMIT 1"));
        return f == null ? null : map(f, null, null);
    }

    public PageResult<Map<String, Object>> myRefunds(Long userId, Integer current, Integer size) {
        Page<Refund> page = new Page<>(current == null ? 1 : current, size == null ? 10 : size);
        IPage<Refund> p = refundMapper.selectPage(page, new LambdaQueryWrapper<Refund>()
                .eq(Refund::getUserId, userId).orderByDesc(Refund::getApplyTime));
        Map<Long, Order> orders = batchOrders(p.getRecords());
        List<Map<String, Object>> list = new ArrayList<>();
        for (Refund f : p.getRecords()) list.add(map(f, orders.get(f.getOrderId()), null));
        PageResult<Map<String, Object>> r = new PageResult<>();
        r.setRecords(list); r.setTotal(p.getTotal()); r.setSize(p.getSize()); r.setCurrent(p.getCurrent());
        return r;
    }

    // ============================================================
    // 后台
    // ============================================================
    public PageResult<Map<String, Object>> adminList(Integer status, String keyword,
                                                     Integer current, Integer size) {
        Page<Refund> page = new Page<>(current == null ? 1 : current, size == null ? 10 : size);
        String kw = keyword == null ? null : keyword.trim();
        LambdaQueryWrapper<Refund> qw = new LambdaQueryWrapper<Refund>()
                .eq(status != null, Refund::getStatus, status)
                .orderByAsc(Refund::getStatus).orderByDesc(Refund::getApplyTime);

        // 关键词要能搜到订单号和联系人，先按条件把订单 ID 捞出来再下推给退款查询
        if (kw != null && !kw.isEmpty()) {
            List<Long> orderIds = new ArrayList<>();
            for (Order o : orderMapper.selectList(new LambdaQueryWrapper<Order>()
                    .like(Order::getOrderNo, kw).or().like(Order::getReceiverName, kw)
                    .or().like(Order::getReceiverPhone, kw).select(Order::getId).last("LIMIT 200"))) {
                orderIds.add(o.getId());
            }
            qw.and(w -> {
                w.like(Refund::getRefundNo, kw);
                if (!orderIds.isEmpty()) w.or().in(Refund::getOrderId, orderIds);
            });
        }

        IPage<Refund> p = refundMapper.selectPage(page, qw);
        Map<Long, Order> orders = batchOrders(p.getRecords());
        Map<Long, User> users = batchUsers(p.getRecords());
        List<Map<String, Object>> list = new ArrayList<>();
        for (Refund f : p.getRecords()) {
            list.add(map(f, orders.get(f.getOrderId()), users.get(f.getUserId())));
        }
        PageResult<Map<String, Object>> r = new PageResult<>();
        r.setRecords(list); r.setTotal(p.getTotal()); r.setSize(p.getSize()); r.setCurrent(p.getCurrent());
        return r;
    }

    /** 待审核数量，给后台侧栏徽标用 */
    public long pendingCount() {
        return refundMapper.selectCount(new LambdaQueryWrapper<Refund>().eq(Refund::getStatus, 0));
    }

    @Transactional
    public void audit(Long id, boolean pass, String rejectReason, Long adminId) {
        Refund f = refundMapper.selectById(id);
        if (f == null) throw new BusinessException("退款申请不存在");
        if (f.getStatus() == null || f.getStatus() != 0) throw new BusinessException("该申请已处理");
        LocalDateTime now = LocalDateTime.now();
        Order o = orderMapper.selectById(f.getOrderId());

        if (!pass) {
            String rr = rejectReason == null ? "" : rejectReason.trim();
            if (rr.isEmpty()) throw new BusinessException("请填写驳回理由，让用户知道为什么");
            if (rr.length() > MAX_REASON) throw new BusinessException("驳回理由最多 " + MAX_REASON + " 字");
            int rows = refundMapper.update(null, new LambdaUpdateWrapper<Refund>()
                    .eq(Refund::getId, id).eq(Refund::getStatus, 0)
                    .set(Refund::getStatus, 2).set(Refund::getRejectReason, rr)
                    .set(Refund::getAuditTime, now).set(Refund::getAuditBy, adminId));
            if (rows == 0) throw new BusinessException("该申请已处理，请刷新");
            notificationService.notify(f.getUserId(), null, "REFUND", "退款申请未通过",
                    rr, "ORDER", f.getOrderId());
            return;
        }

        // 先抢退款单，再抢订单状态：任何一步被别人先处理都会整体回滚
        int rows = refundMapper.update(null, new LambdaUpdateWrapper<Refund>()
                .eq(Refund::getId, id).eq(Refund::getStatus, 0)
                .set(Refund::getStatus, 1).set(Refund::getRejectReason, null)
                .set(Refund::getAuditTime, now).set(Refund::getAuditBy, adminId)
                .set(Refund::getRefundTime, now));
        if (rows == 0) throw new BusinessException("该申请已处理，请刷新");
        if (o == null) throw new BusinessException("订单不存在");

        int orows = orderMapper.update(null, new LambdaUpdateWrapper<Order>()
                .eq(Order::getId, o.getId()).in(Order::getStatus, 1, 3)
                .set(Order::getStatus, 4).set(Order::getUpdateTime, now));
        if (orows == 0) throw new BusinessException("订单状态已变更，无法退款");

        paymentMapper.update(null, new LambdaUpdateWrapper<Payment>()
                .eq(Payment::getOrderId, o.getId()).set(Payment::getStatus, 2));

        // 门票退回库存、销量回滚，口径与「支付时才计销量」保持一致
        for (OrderItem it : orderItemMapper.selectList(new LambdaQueryWrapper<OrderItem>()
                .eq(OrderItem::getOrderId, o.getId()))) {
            productMapper.restoreStock(it.getProductId(), it.getQuantity());
            productMapper.decreaseSales(it.getProductId(), it.getQuantity());
        }
        // 钱退了，券也还给用户；已过期的会在下次查券时被惰性刷成过期
        couponService.releaseByOrder(o.getId());

        notificationService.notify(f.getUserId(), null, "REFUND", "退款已原路退回",
                "订单 " + o.getOrderNo() + " 的退款 ¥" + f.getAmount().stripTrailingZeros().toPlainString()
                        + " 已退回，使用的优惠券已返还", "ORDER", o.getId());
    }

    // ============================================================
    // 工具
    // ============================================================
    private Map<String, Object> map(Refund f, Order o, User u) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", f.getId());
        m.put("refundNo", f.getRefundNo());
        m.put("orderId", f.getOrderId());
        m.put("orderNo", o == null ? null : o.getOrderNo());
        m.put("payAmount", o == null ? null : o.getPayAmount());
        m.put("userId", f.getUserId());
        m.put("userName", u == null ? null
                : (u.getNickname() == null || u.getNickname().isBlank() ? u.getUsername() : u.getNickname()));
        m.put("amount", f.getAmount());
        m.put("reason", f.getReason());
        m.put("status", f.getStatus());
        m.put("rejectReason", f.getRejectReason());
        m.put("applyTime", f.getApplyTime());
        m.put("auditTime", f.getAuditTime());
        m.put("refundTime", f.getRefundTime());
        return m;
    }

    private Map<Long, Order> batchOrders(List<Refund> list) {
        Map<Long, Order> map = new HashMap<>();
        if (list.isEmpty()) return map;
        Set<Long> ids = new HashSet<>();
        list.forEach(f -> ids.add(f.getOrderId()));
        for (Order o : orderMapper.selectBatchIds(ids)) map.put(o.getId(), o);
        return map;
    }

    private Map<Long, User> batchUsers(List<Refund> list) {
        Map<Long, User> map = new HashMap<>();
        if (list.isEmpty()) return map;
        Set<Long> ids = new HashSet<>();
        list.forEach(f -> ids.add(f.getUserId()));
        for (User u : userMapper.selectBatchIds(ids)) map.put(u.getId(), u);
        return map;
    }
}
