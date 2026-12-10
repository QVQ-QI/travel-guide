package com.lzq.travel.task;

import com.lzq.travel.service.OrderService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 待支付订单超时关单。
 * 每 60 秒扫一次，把超过 {@link OrderService#PAY_TIMEOUT_MINUTES} 分钟仍未支付的订单置为已取消并回滚库存。
 * fixedDelay 而非 fixedRate：上一轮跑完再计时，避免订单量大时任务叠加。
 */
@Component
public class OrderTimeoutTask {
    private static final Logger log = LoggerFactory.getLogger(OrderTimeoutTask.class);

    @Autowired private OrderService orderService;

    @Scheduled(initialDelay = 30_000, fixedDelay = 60_000)
    public void closeExpiredOrders() {
        try {
            int closed = orderService.closeExpiredOrders();
            if (closed > 0) log.info("超时关单：本次关闭 {} 笔未支付订单，库存已回滚", closed);
        } catch (Exception e) {
            // 定时任务不能抛出去，否则后续调度会被静默中断
            log.error("超时关单任务执行失败", e);
        }
    }
}
