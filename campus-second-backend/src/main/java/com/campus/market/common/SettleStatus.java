package com.campus.market.common;

/**
 * 订单资金结算状态，存 order.settle_status。
 *
 * <p>校园集市走平台资金托管：买家付款后钱不会直接进卖家口袋，而是由平台保管。
 * 只有买家在订单里「确认收到」之后，管理员才会把这笔钱放款给卖家，
 * 同时把 {@link #SETTLED} 写进去。这样学生之间既不用私下转账，也不怕付了钱拿不到东西。
 *
 * <p>前端 前端/src/utils/constants.js 里的 SETTLE_STATUS 要和这里保持一致。
 */
public final class SettleStatus {

    /** 待结算：钱还在平台手上（未付款、或买家还没确认收到） */
    public static final int PENDING = 0;

    /** 已放款：管理员已把钱结算给卖家 */
    public static final int SETTLED = 1;

    private SettleStatus() {
    }

    /** null 视为待结算，加这个字段之前建的订单没有值。 */
    public static boolean isPending(Integer status) {
        return status == null || status == PENDING;
    }

    public static boolean isSettled(Integer status) {
        return status != null && status == SETTLED;
    }
}
