package com.campus.market.task;

import com.campus.market.service.OrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 订单超时未付款自动取消。下单后超过 15 分钟仍未支付，系统自动作废订单、
 * 还原库存——下单那一刻闲置就被锁成「已售出」，不付钱就永远卖不掉。
 */
@Component
@RequiredArgsConstructor
public class OrderAutoCancelTask {

    private final OrderService orderService;

    /** 每分钟扫一次。校园平台订单量小，开销可忽略。 */
    @Scheduled(fixedDelay = 60_000)
    public void run() {
        orderService.autoCancelUnpaidOrders();
    }
}
