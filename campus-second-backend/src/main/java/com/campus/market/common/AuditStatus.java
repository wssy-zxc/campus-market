package com.campus.market.common;

/**
 * 审核状态，存 product.audit_status。
 *
 * <p>发布与正常编辑默认 {@link #APPROVED}（买家马上能看到），违规的由管理员事后驳回；
 * 被驳回过的闲置整改后回到 {@link #PENDING}，要管理员复核通过才重新上架。
 *
 * <p>前端 前端/src/utils/constants.js 里的 AUDIT_STATUS 要和这里保持一致。
 */
public final class AuditStatus {

    /** 待审核 */
    public static final int PENDING = 0;

    /** 已通过 */
    public static final int APPROVED = 1;

    /** 已拒绝 */
    public static final int REJECTED = 2;

    private AuditStatus() {
    }

    /**
     * 是否已通过。
     *
     * <p>null 视为通过：老数据（这次改动之前建的库）没有这个字段的值，
     * 不应该因为加了个审核把他们锁在门外。
     */
    public static boolean isApproved(Integer status) {
        return status == null || status == APPROVED;
    }

    public static boolean isPending(Integer status) {
        return status != null && status == PENDING;
    }
}
