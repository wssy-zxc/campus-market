package com.campus.market.service;

import com.campus.market.common.CurrentUser;
import com.campus.market.dto.request.BroadcastRequest;
import com.campus.market.entity.UserNotification;

import java.util.List;

/** 站内通知：订单事件自动推送，管理员也能给买家发系统消息和优惠推送。 */
public interface NotificationService {

    /**
     * 写一条通知。订单状态流转时由后端内部调用，失败的场景不该影响主流程，
     * 所以实现里吞掉异常只记日志。
     */
    void push(Long userId, int type, String title, String content, String link);

    /** 我的通知。type 为 null 表示全部。 */
    List<UserNotification> list(Long userId, Integer type);

    /** 未读数，顶栏小红点用。 */
    long unreadCount(Long userId);

    void markRead(Long userId, Long id);

    void markAllRead(Long userId);

    void delete(Long userId, Long id);

    // ==================== 管理端 ====================

    /**
     * 管理员发系统消息或优惠推送。
     *
     * @return 实际发出去的人数
     */
    int broadcast(CurrentUser operator, BroadcastRequest request);
}
