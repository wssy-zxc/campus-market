package com.campus.market.common;

/**
 * 站内通知类型，存 user_notification.type。
 *
 * <p>订单类通知（下单、交付、退款结果等）由后端在状态流转时自动写入；
 * 系统消息由管理员在「系统管理」里发。
 */
public final class NotificationType {

    /** 订单通知 */
    public static final int ORDER = 1;

    /** 系统消息 */
    public static final int SYSTEM = 2;

    private NotificationType() {
    }

    public static boolean isValid(Integer type) {
        return type != null && type >= ORDER && type <= SYSTEM;
    }
}
