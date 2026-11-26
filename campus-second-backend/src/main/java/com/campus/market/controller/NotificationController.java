package com.campus.market.controller;

import com.campus.market.common.CurrentUser;
import com.campus.market.common.Result;
import com.campus.market.entity.UserNotification;
import com.campus.market.service.NotificationService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/** 买家自己的站内消息。 */
@RestController
@RequestMapping("/api/v1/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;

    /** 消息列表，可按类型筛（1-订单通知，2-系统消息，3-优惠推送）。 */
    @GetMapping
    public Result<List<UserNotification>> list(@RequestParam(required = false) Integer type,
                                               HttpServletRequest request) {
        return Result.success(notificationService.list(CurrentUser.from(request).id(), type));
    }

    /** 未读数，前台顶栏的小红点用。 */
    @GetMapping("/unread-count")
    public Result<Map<String, Long>> unreadCount(HttpServletRequest request) {
        long count = notificationService.unreadCount(CurrentUser.from(request).id());
        return Result.success(Map.of("count", count));
    }

    @PutMapping("/{id}/read")
    public Result<Void> markRead(@PathVariable Long id, HttpServletRequest request) {
        notificationService.markRead(CurrentUser.from(request).id(), id);
        return Result.success();
    }

    @PutMapping("/read-all")
    public Result<Void> markAllRead(HttpServletRequest request) {
        notificationService.markAllRead(CurrentUser.from(request).id());
        return Result.success();
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id, HttpServletRequest request) {
        notificationService.delete(CurrentUser.from(request).id(), id);
        return Result.success();
    }
}
