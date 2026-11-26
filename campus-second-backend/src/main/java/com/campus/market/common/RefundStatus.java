package com.campus.market.common;

/**
 * 订单退款/退货状态，存 order.refund_status。
 *
 * <p>买家在待发货或已发货阶段发起申请（{@link #PENDING}），卖家在订单管理里
 * 同意（{@link #APPROVED}）或拒绝（{@link #REJECTED}）并写处理说明。
 * 同意后订单直接置 {@link #NEXT_REFUNDED}，未发货的订单同时按取消处理。
 * 谈不拢时买家可以申请平台介入，走 {@link DisputeStatus} 那一套。
 *
 * <p>前端 前端/src/utils/constants.js 里的 REFUND_STATUS 要和这里保持一致。
 */
public final class RefundStatus {

    /** 无退款 */
    public static final int NONE = 0;

    /** 已申请，等卖家处理 */
    public static final int PENDING = 1;

    /** 卖家已同意（等价于已退款，保留常量是为了将来接真实退款流程） */
    public static final int APPROVED = 2;

    /** 卖家已拒绝 */
    public static final int REJECTED = 3;

    /** 已退款到账 */
    public static final int REFUNDED = 4;

    private RefundStatus() {
    }

    /** null 视为无退款：加这个字段之前建的订单没有值。 */
    public static boolean isNone(Integer status) {
        return status == null || status == NONE;
    }

    public static boolean isValid(Integer status) {
        return status != null && status >= NONE && status <= REFUNDED;
    }

    /** 是不是已经结束了（不能再改，也不能重复申请） */
    public static boolean isClosed(Integer status) {
        return status != null && (status == REJECTED || status == REFUNDED);
    }
}
