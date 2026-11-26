package com.campus.market.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/** 站内通知。订单事件自动写入，管理员也能发系统消息和优惠推送。 */
@Data
@TableName("user_notification")
public class UserNotification {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    /** 见 NotificationType：1-订单通知，2-系统消息，3-优惠推送 */
    private Integer type;
    private String title;
    private String content;
    /** 站内跳转路径，可空 */
    private String link;
    /** 1-已读，0-未读 */
    private Integer isRead;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
