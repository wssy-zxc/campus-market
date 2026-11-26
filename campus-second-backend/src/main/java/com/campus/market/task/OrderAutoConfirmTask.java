package com.campus.market.task;

import com.campus.market.service.OrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 订单超时自动确认。卖家确认交付后买家超过 7 天不点「确认收货」，
 * 系统自动把订单置为已完成，避免买家赖账导致卖家的钱一直卡在平台托管里。
 */
@Component
@RequiredArgsConstructor
public class OrderAutoConfirmTask {

    private final OrderService orderService;

    /** 每分钟扫一次。校园平台订单量小，开销可忽略。 */
    @Scheduled(fixedDelay = 60_000)
    public void run() {
        orderService.autoConfirmOverdueOrders();
    }
}
