package com.campus.market.common;

/**
 * 订单纠纷状态，存 order.dispute_status。
 *
 * <p>买家与卖家协商不下来时由管理员介入：先置 {@link #PROCESSING}（平台已受理），
 * 出结论后置 {@link #RESOLVED} 并写下处理说明，买卖双方在各自的订单页都能看到。
 * 前端 前端/src/utils/constants.js 里的 DISPUTE_STATUS 要和这里保持一致。
 */
public final class DisputeStatus {

    /** 无纠纷 */
    public static final int NONE = 0;

    /** 平台介入中 */
    public static final int PROCESSING = 1;

    /** 已处理（已写处理说明） */
    public static final int RESOLVED = 2;

    private DisputeStatus() {
    }

    /** null 视为无纠纷：改动之前建的订单没有这个字段的值。 */
    public static boolean isNone(Integer status) {
        return status == null || status == NONE;
    }

    public static boolean isValid(Integer status) {
        return status != null && status >= NONE && status <= RESOLVED;
    }
}
