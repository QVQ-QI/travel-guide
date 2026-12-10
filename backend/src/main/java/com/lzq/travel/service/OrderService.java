package com.lzq.travel.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lzq.travel.common.BusinessException;
import com.lzq.travel.common.PageResult;
import com.lzq.travel.dto.OrderDTO;
import com.lzq.travel.entity.*;
import com.lzq.travel.mapper.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class OrderService {
    /** 待支付订单保留时长（分钟），超时由定时任务自动关闭并回滚库存 */
    public static final int PAY_TIMEOUT_MINUTES = 30;

    @Autowired private CartMapperHolder holder;
    @Autowired private OrderMapper orderMapper;
    @Autowired private OrderItemMapper orderItemMapper;
    @Autowired private PaymentMapper paymentMapper;
    @Autowired private ProductMapper productMapper;
    @Autowired private UserMapper userMapper;
    @Autowired private ReviewMapper reviewMapper;
    @Autowired private ScenicSpotMapper spotMapper;
    @Autowired private RefundMapper refundMapper;
    @Autowired private CouponService couponService;
    @Autowired private RefundService refundService;

    /** 购物车列表（含产品信息） */
    public List<Map<String,Object>> cart(Long userId) {
        List<CartItem> items = holder.cartMapper.selectList(new LambdaQueryWrapper<CartItem>()
                .eq(CartItem::getUserId, userId).orderByDesc(CartItem::getCreateTime));
        List<Map<String,Object>> result = new ArrayList<>();
        for (CartItem ci : items) {
            Product p = productMapper.selectById(ci.getProductId());
            if (p == null) continue;
            Map<String,Object> m = new HashMap<>();
            m.put("id", ci.getId()); m.put("productId", p.getId()); m.put("name", p.getName());
            m.put("coverImage", p.getCoverImage()); m.put("price", p.getPrice());
            m.put("quantity", ci.getQuantity()); m.put("selected", ci.getSelected());
            m.put("stock", p.getStock()); m.put("subtotal", p.getPrice().multiply(BigDecimal.valueOf(ci.getQuantity())));
            result.add(m);
        }
        return result;
    }

    /** 加入购物车（重复则累加数量） */
    public void addCart(Long userId, Long productId, Integer quantity) {
        Product p = productMapper.selectById(productId);
        if (p == null || p.getStatus() != 1) throw new BusinessException("产品不存在或已下架");
        int q = quantity == null || quantity < 1 ? 1 : quantity;
        CartItem exist = holder.cartMapper.selectOne(new LambdaQueryWrapper<CartItem>()
                .eq(CartItem::getUserId, userId).eq(CartItem::getProductId, productId));
        if (exist != null) { exist.setQuantity(exist.getQuantity() + q); holder.cartMapper.updateById(exist); }
        else holder.cartMapper.insert(new CartItem(null, userId, productId, q, 1, LocalDateTime.now()));
    }

    public void updateCart(Long userId, Long cartId, Integer quantity, Integer selected) {
        CartItem c = holder.cartMapper.selectById(cartId);
        if (c == null || !Objects.equals(c.getUserId(), userId)) throw new BusinessException("购物车条目不存在");
        if (quantity != null) {
            if (quantity < 1) { holder.cartMapper.deleteById(cartId); return; }
            c.setQuantity(quantity);
        }
        if (selected != null) c.setSelected(selected);
        holder.cartMapper.updateById(c);
    }

    public void deleteCart(Long userId, Long cartId) {
        holder.cartMapper.delete(new LambdaQueryWrapper<CartItem>()
                .eq(CartItem::getId, cartId).eq(CartItem::getUserId, userId));
    }

    /**
     * 提交订单：后端计算金额 + 原子扣库存（防超卖）+ 优惠券抵扣，事务保证一致性。
     * 购物车支持一次结算多个票种（cartIds），直接购买用 productId。
     */
    @Transactional
    public Long submit(OrderDTO dto, Long userId) {
        List<CartItem> items = new ArrayList<>();
        boolean fromCart = false;
        if (dto.getCartIds() != null && !dto.getCartIds().isEmpty()) {
            for (Long cid : dto.getCartIds()) {
                CartItem ci = holder.cartMapper.selectById(cid);
                if (ci == null || !Objects.equals(ci.getUserId(), userId)) throw new BusinessException("购物车条目不存在");
                items.add(ci);
            }
            fromCart = true;
        } else if (dto.getCartId() != null) {
            CartItem ci = holder.cartMapper.selectById(dto.getCartId());
            if (ci == null || !Objects.equals(ci.getUserId(), userId)) throw new BusinessException("购物车条目不存在");
            items.add(ci);
            fromCart = true;
        } else if (dto.getProductId() != null) {
            items.add(new CartItem(null, userId, dto.getProductId(),
                    dto.getQuantity() == null ? 1 : dto.getQuantity(), 1, LocalDateTime.now()));
        } else throw new BusinessException("请选择要购买的产品");

        Set<Long> spotIds = new HashSet<>();
        BigDecimal total = BigDecimal.ZERO;
        List<Product> products = new ArrayList<>();
        for (CartItem ci : items) {
            Product p = productMapper.selectById(ci.getProductId());
            if (p == null || p.getStatus() != 1) throw new BusinessException("产品已下架");
            // 原子扣库存：影响行数为0说明库存不足，回滚整个事务
            int rows = productMapper.deductStock(p.getId(), ci.getQuantity());
            if (rows == 0) throw new BusinessException("库存不足，购买失败");
            products.add(p);
            if (p.getSpotId() != null) spotIds.add(p.getSpotId());
            total = total.add(p.getPrice().multiply(BigDecimal.valueOf(ci.getQuantity())));
        }

        // 券在「下单」时就占用，取消/超时/退款会统一释放，不会永久锁死一张券
        CouponService.AppliedCoupon applied = dto.getUserCouponId() == null ? null
                : couponService.validate(dto.getUserCouponId(), userId, total, spotIds);
        BigDecimal discount = applied == null ? BigDecimal.ZERO : applied.discount();
        BigDecimal pay = total.subtract(discount);
        if (pay.compareTo(BigDecimal.ZERO) < 0) pay = BigDecimal.ZERO;

        Order o = new Order();
        o.setOrderNo(generateOrderNo()); o.setUserId(userId);
        o.setTotalAmount(total); o.setDiscountAmount(discount); o.setPayAmount(pay);
        o.setCouponId(applied == null ? null : applied.userCouponId());
        o.setStatus(0); o.setReceiverName(dto.getReceiverName()); o.setReceiverPhone(dto.getReceiverPhone());
        o.setTravelDate(dto.getTravelDate()); o.setRemark(dto.getRemark()); o.setCreateTime(LocalDateTime.now());
        orderMapper.insert(o);
        if (applied != null) couponService.markUsed(applied.userCouponId(), o.getId());

        for (int i = 0; i < items.size(); i++) {
            CartItem ci = items.get(i); Product p = products.get(i);
            orderItemMapper.insert(new OrderItem(null, o.getId(), p.getId(), p.getName(), p.getCoverImage(),
                    p.getPrice(), ci.getQuantity(), p.getPrice().multiply(BigDecimal.valueOf(ci.getQuantity()))));
            // 注意：销量在下单阶段不累加，改为支付成功后累加。
            // 否则用户下单后取消，销量会虚增（旧实现的缺陷）。
        }
        if (fromCart) for (CartItem ci : items) holder.cartMapper.deleteById(ci.getId());
        return o.getId();
    }

    private String generateOrderNo() {
        return "TG" + System.currentTimeMillis() + String.format("%04d", new Random().nextInt(10000));
    }

    /** 模拟支付：payment.order_id 唯一索引实现幂等 */
    @Transactional
    public void pay(Long orderId, Integer payType, Long userId) {
        Order o = orderMapper.selectById(orderId);
        if (o == null || !Objects.equals(o.getUserId(), userId)) throw new BusinessException("订单不存在");
        if (o.getStatus() == 1) return; // 幂等：已支付直接返回
        if (o.getStatus() != 0) throw new BusinessException("订单状态不允许支付");
        if (paymentMapper.selectCount(new LambdaQueryWrapper<Payment>().eq(Payment::getOrderId, orderId)) > 0) return;
        Payment pay = new Payment();
        pay.setOrderId(orderId); pay.setPayNo("PAY" + System.currentTimeMillis() + new Random().nextInt(1000));
        pay.setAmount(o.getPayAmount()); pay.setPayType(payType == null ? 1 : payType);
        pay.setStatus(1); pay.setPayTime(LocalDateTime.now());
        paymentMapper.insert(pay);
        // 支付成功才计入销量：与"下单锁库存、取消回滚库存"配套，保证销量口径 = 实际支付件数
        for (OrderItem item : orderItemMapper.selectList(
                new LambdaQueryWrapper<OrderItem>().eq(OrderItem::getOrderId, orderId))) {
            productMapper.increaseSales(item.getProductId(), item.getQuantity());
        }
        // 条件更新抢占状态：若这期间被取消/超时关闭，则 rows=0 抛错，payment 插入随事务回滚
        int rows = orderMapper.update(null, new LambdaUpdateWrapper<Order>()
                .eq(Order::getId, orderId).eq(Order::getStatus, 0)
                .set(Order::getStatus, 1).set(Order::getPayType, pay.getPayType())
                .set(Order::getPayTime, LocalDateTime.now()).set(Order::getUpdateTime, LocalDateTime.now()));
        if (rows == 0) throw new BusinessException("订单状态已变更，无法支付");
    }

    /** 取消未支付订单并回滚库存：用条件更新抢占状态，避免与支付/超时关单并发时重复回滚 */
    @Transactional
    public void cancel(Long orderId, Long userId, boolean admin) {
        Order o = orderMapper.selectById(orderId);
        if (o == null) throw new BusinessException("订单不存在");
        if (!admin && !Objects.equals(o.getUserId(), userId)) throw new BusinessException(403, "只能取消自己的订单");
        if (o.getStatus() != 0) throw new BusinessException("只有待支付订单可以取消");
        int rows = orderMapper.update(null, new LambdaUpdateWrapper<Order>()
                .eq(Order::getId, orderId).eq(Order::getStatus, 0)
                .set(Order::getStatus, 2)
                .set(Order::getCloseReason, admin ? "ADMIN" : "USER")
                .set(Order::getUpdateTime, LocalDateTime.now()));
        if (rows == 0) throw new BusinessException("订单状态已变更，请刷新后重试");
        for (OrderItem item : orderItemMapper.selectList(new LambdaQueryWrapper<OrderItem>().eq(OrderItem::getOrderId, orderId)))
            productMapper.restoreStock(item.getProductId(), item.getQuantity());
        // 券跟着订单一起回滚，否则用户取消一次就白丢一张券
        couponService.releaseByOrder(orderId);
    }

    /** 订单详情：本人或管理员可见，含明细、支付流水与待支付到期时间 */
    public Map<String,Object> detail(Long orderId, Long userId, boolean admin) {
        Order o = orderMapper.selectById(orderId);
        if (o == null) throw new BusinessException("订单不存在");
        if (!admin && !Objects.equals(o.getUserId(), userId)) throw new BusinessException(403, "无权查看该订单");
        Map<String,Object> m = orderMap(o);
        // 明细里带上景点与评价状态，前端据此决定显示「评价」还是「已评价 5★」
        List<Map<String,Object>> items = new ArrayList<>();
        for (OrderItem it : orderItemMapper.selectList(new LambdaQueryWrapper<OrderItem>()
                .eq(OrderItem::getOrderId, orderId).orderByAsc(OrderItem::getId))) {
            Map<String,Object> im = new LinkedHashMap<>();
            im.put("id", it.getId());
            im.put("productId", it.getProductId());
            im.put("productName", it.getProductName());
            im.put("productImage", it.getProductImage());
            im.put("price", it.getPrice());
            im.put("quantity", it.getQuantity());
            im.put("subtotal", it.getSubtotal());
            Product p = productMapper.selectById(it.getProductId());
            ScenicSpot s = p == null || p.getSpotId() == null ? null : spotMapper.selectById(p.getSpotId());
            im.put("spotId", s == null ? null : s.getId());
            im.put("spotName", s == null ? null : s.getName());
            Review r = reviewMapper.selectOne(new LambdaQueryWrapper<Review>()
                    .eq(Review::getOrderItemId, it.getId()).last("LIMIT 1"));
            im.put("reviewId", r == null ? null : r.getId());
            im.put("reviewRating", r == null ? null : r.getRating());
            items.add(im);
        }
        m.put("items", items);
        // 已支付、已完成的订单才允许评价
        m.put("canReview", o.getStatus() == 1 || o.getStatus() == 3);
        Payment pay = paymentMapper.selectOne(new LambdaQueryWrapper<Payment>()
                .eq(Payment::getOrderId, orderId).last("LIMIT 1"));
        if (pay != null) {
            Map<String,Object> pm = new HashMap<>();
            pm.put("payNo", pay.getPayNo()); pm.put("amount", pay.getAmount());
            pm.put("payType", pay.getPayType()); pm.put("payTime", pay.getPayTime());
            m.put("payment", pm);
        }
        User u = userMapper.selectById(o.getUserId());
        m.put("userName", u == null ? "已注销用户"
                : (u.getNickname() == null || u.getNickname().isBlank() ? u.getUsername() : u.getNickname()));
        if (o.getCouponId() != null) {
            Map<String, Object> cm = couponService.usedInfo(o.getCouponId());
            if (cm != null) m.put("coupon", cm);
        }
        Map<String, Object> refund = refundService.ofOrder(orderId);
        m.put("refund", refund);
        // 驳回过的订单允许再次申请，所以只有「待审核 / 已退款」才挡住入口
        boolean activeRefund = refund != null && refund.get("status") != null
                && (((Number) refund.get("status")).intValue() == 0 || ((Number) refund.get("status")).intValue() == 1);
        m.put("canRefund", (o.getStatus() == 1 || o.getStatus() == 3) && !activeRefund);
        return m;
    }

    /**
     * 关闭超时未支付订单（定时任务调用）。
     * 先条件更新抢占状态、抢到才回滚库存，避免用户恰好在同一秒支付成功却被关单。
     */
    @Transactional
    public int closeExpiredOrders() {
        LocalDateTime deadline = LocalDateTime.now().minusMinutes(PAY_TIMEOUT_MINUTES);
        List<Order> expired = orderMapper.selectList(new LambdaQueryWrapper<Order>()
                .eq(Order::getStatus, 0).lt(Order::getCreateTime, deadline));
        int closed = 0;
        for (Order o : expired) {
            int rows = orderMapper.update(null, new LambdaUpdateWrapper<Order>()
                    .eq(Order::getId, o.getId()).eq(Order::getStatus, 0)
                    .set(Order::getStatus, 2)
                    .set(Order::getCloseReason, "TIMEOUT")
                    .set(Order::getUpdateTime, LocalDateTime.now()));
            if (rows == 0) continue;
            for (OrderItem item : orderItemMapper.selectList(
                    new LambdaQueryWrapper<OrderItem>().eq(OrderItem::getOrderId, o.getId())))
                productMapper.restoreStock(item.getProductId(), item.getQuantity());
            couponService.releaseByOrder(o.getId());
            closed++;
        }
        return closed;
    }

    /** 我的订单 */
    public PageResult<Map<String,Object>> myOrders(Long userId, Integer status, Integer current, Integer size) {
        Page<Order> page = new Page<>(current == null ? 1 : current, size == null ? 10 : size);
        LambdaQueryWrapper<Order> qw = new LambdaQueryWrapper<Order>()
                .eq(Order::getUserId, userId).eq(status != null, Order::getStatus, status)
                .orderByDesc(Order::getCreateTime);
        IPage<Order> p = orderMapper.selectPage(page, qw);
        PageResult<Map<String,Object>> r = new PageResult<>();
        List<Map<String,Object>> list = new ArrayList<>();

        // 先一次性查出这一页所有明细的评价情况，避免逐单 N+1
        List<Long> itemIds = new ArrayList<>();
        Map<Long, List<OrderItem>> itemsByOrder = new HashMap<>();
        for (Order o : p.getRecords()) {
            List<OrderItem> items = orderItemMapper.selectList(new LambdaQueryWrapper<OrderItem>()
                    .eq(OrderItem::getOrderId, o.getId()));
            itemsByOrder.put(o.getId(), items);
            items.forEach(it -> itemIds.add(it.getId()));
        }
        Set<Long> reviewed = new HashSet<>();
        if (!itemIds.isEmpty()) {
            reviewMapper.selectList(new LambdaQueryWrapper<Review>()
                            .in(Review::getOrderItemId, itemIds).select(Review::getOrderItemId))
                    .forEach(x -> reviewed.add(x.getOrderItemId()));
        }
        // 退款状态挂在列表上，前端能直接标「退款中 / 已退款」
        Map<Long, Integer> refundStatus = new HashMap<>();
        List<Long> orderIds = new ArrayList<>();
        p.getRecords().forEach(o -> orderIds.add(o.getId()));
        if (!orderIds.isEmpty()) {
            for (Refund f : refundMapper.selectList(new LambdaQueryWrapper<Refund>()
                    .in(Refund::getOrderId, orderIds).orderByAsc(Refund::getId))) {
                refundStatus.put(f.getOrderId(), f.getStatus());
            }
        }

        for (Order o : p.getRecords()) {
            Map<String,Object> m = orderMap(o);
            List<OrderItem> items = itemsByOrder.get(o.getId());
            m.put("items", items);
            boolean canReview = o.getStatus() == 1 || o.getStatus() == 3;
            int pending = canReview
                    ? (int) items.stream().filter(it -> !reviewed.contains(it.getId())).count()
                    : 0;
            m.put("pendingReview", pending);
            m.put("refundStatus", refundStatus.get(o.getId()));
            list.add(m);
        }
        r.setRecords(list); r.setTotal(p.getTotal()); r.setSize(p.getSize()); r.setCurrent(p.getCurrent());
        return r;
    }

    /** 后台订单列表 */
    public PageResult<Map<String,Object>> adminOrders(Integer status, String keyword, Integer current, Integer size) {
        Page<Order> page = new Page<>(current == null ? 1 : current, size == null ? 10 : size);
        String kw = keyword == null ? null : keyword.trim();
        boolean hasKw = kw != null && !kw.isEmpty();
        IPage<Order> p = orderMapper.selectPage(page, new LambdaQueryWrapper<Order>()
                .eq(status != null, Order::getStatus, status)
                .and(hasKw, w -> w.like(Order::getOrderNo, kw)
                        .or().like(Order::getReceiverName, kw)
                        .or().like(Order::getReceiverPhone, kw))
                .orderByDesc(Order::getCreateTime));
        PageResult<Map<String,Object>> r = new PageResult<>();
        List<Map<String,Object>> list = new ArrayList<>();
        for (Order o : p.getRecords()) {
            Map<String,Object> m = orderMap(o);
            m.put("items", orderItemMapper.selectList(new LambdaQueryWrapper<OrderItem>().eq(OrderItem::getOrderId, o.getId())));
            list.add(m);
        }
        r.setRecords(list); r.setTotal(p.getTotal()); r.setSize(p.getSize()); r.setCurrent(p.getCurrent());
        return r;
    }

    private Map<String,Object> orderMap(Order o) {
        Map<String,Object> m = new HashMap<>();
        m.put("id", o.getId()); m.put("orderNo", o.getOrderNo()); m.put("status", o.getStatus());
        m.put("payAmount", o.getPayAmount()); m.put("totalAmount", o.getTotalAmount());
        m.put("discountAmount", o.getDiscountAmount()); m.put("couponId", o.getCouponId());
        m.put("receiverName", o.getReceiverName()); m.put("receiverPhone", o.getReceiverPhone());
        m.put("travelDate", o.getTravelDate()); m.put("createTime", o.getCreateTime());
        m.put("payTime", o.getPayTime()); m.put("remark", o.getRemark());
        m.put("payType", o.getPayType()); m.put("closeReason", o.getCloseReason());
        // 待支付订单的自动关闭时刻，前端据此显示倒计时；其它状态为 null
        m.put("expireAt", o.getStatus() != null && o.getStatus() == 0 && o.getCreateTime() != null
                ? o.getCreateTime().plusMinutes(PAY_TIMEOUT_MINUTES) : null);
        return m;
    }

    /** 后台标记已使用/核销 */
    public void markUsed(Long orderId) {
        Order o = orderMapper.selectById(orderId);
        if (o == null || o.getStatus() != 1) throw new BusinessException("只有已支付订单可以核销");
        o.setStatus(3); o.setUpdateTime(LocalDateTime.now());
        orderMapper.updateById(o);
    }

    /** 后台概览统计 */
    public Map<String,Object> stats() {
        Map<String,Object> m = new HashMap<>();
        m.put("orders", orderMapper.selectCount(null));
        // 已支付口径包含"已完成"：订单核销后仍是付过款的，若只数 status=1，
        // 会出现"累计交易额含该笔、已支付订单数不含该笔"的口径矛盾，支付率也会被低估。
        m.put("paidOrder", orderMapper.selectCount(
                new LambdaQueryWrapper<Order>().in(Order::getStatus, 1, 3)));
        Object revenue = orderMapper.sumPaidAmount();
        m.put("revenue", revenue == null ? BigDecimal.ZERO : revenue);
        m.put("carts", holder.cartMapper.selectCount(null));
        return m;
    }
}
