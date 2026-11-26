package com.campus.market.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.campus.market.common.BusinessException;
import com.campus.market.common.CurrentUser;
import com.campus.market.common.NotificationType;
import com.campus.market.common.RoleConstants;
import com.campus.market.dto.request.BroadcastRequest;
import com.campus.market.entity.User;
import com.campus.market.entity.UserNotification;
import com.campus.market.mapper.UserMapper;
import com.campus.market.mapper.UserNotificationMapper;
import com.campus.market.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationServiceImpl implements NotificationService {

    /** 一次最多拉这么多条，通知页不做分页，够看了 */
    private static final int MAX_LIST = 200;

    private final UserNotificationMapper notificationMapper;
    private final UserMapper userMapper;

    @Override
    public void push(Long userId, int type, String title, String content, String link) {
        if (userId == null) {
            return;
        }
        try {
            UserNotification notification = new UserNotification();
            notification.setUserId(userId);
            notification.setType(type);
            notification.setTitle(title);
            notification.setContent(content);
            notification.setLink(link);
            notification.setIsRead(0);
            notificationMapper.insert(notification);
        } catch (Exception e) {
            // 通知只是顺带的事，写失败不能把下单、交付这些主流程带崩
            log.warn("站内通知写入失败 userId={} title={}", userId, title, e);
        }
    }

    @Override
    public List<UserNotification> list(Long userId, Integer type) {
        LambdaQueryWrapper<UserNotification> wrapper = new LambdaQueryWrapper<UserNotification>()
                .eq(UserNotification::getUserId, userId)
                .orderByDesc(UserNotification::getId)
                .last("LIMIT " + MAX_LIST);
        if (type != null) {
            wrapper.eq(UserNotification::getType, type);
        }
        return notificationMapper.selectList(wrapper);
    }

    @Override
    public long unreadCount(Long userId) {
        return notificationMapper.selectCount(new LambdaQueryWrapper<UserNotification>()
                .eq(UserNotification::getUserId, userId)
                .eq(UserNotification::getIsRead, 0));
    }

    @Override
    public void markRead(Long userId, Long id) {
        UserNotification notification = mine(userId, id);
        notification.setIsRead(1);
        notificationMapper.updateById(notification);
    }

    @Override
    public void markAllRead(Long userId) {
        notificationMapper.update(null, new LambdaUpdateWrapper<UserNotification>()
                .eq(UserNotification::getUserId, userId)
                .eq(UserNotification::getIsRead, 0)
                .set(UserNotification::getIsRead, 1));
    }

    @Override
    public void delete(Long userId, Long id) {
        notificationMapper.deleteById(mine(userId, id).getId());
    }

    @Override
    public int broadcast(CurrentUser operator, BroadcastRequest request) {
        operator.requireAdmin();

        // 订单通知是系统根据订单状态自己发的，管理员只能发系统消息
        if (!NotificationType.isValid(request.getType())
                || request.getType() == NotificationType.ORDER) {
            throw new BusinessException(BusinessException.CODE_PARAM_ERROR,
                    "只能发系统消息");
        }

        List<Long> targets;
        if (request.getUserId() != null) {
            User target = userMapper.selectById(request.getUserId());
            if (target == null || target.getDeletedAt() != null) {
                throw new BusinessException(BusinessException.CODE_PARAM_ERROR, "接收人不存在");
            }
            if (!RoleConstants.isStudent(target.getRole())) {
                throw new BusinessException(BusinessException.CODE_PARAM_ERROR, "只能发给学生");
            }
            targets = List.of(request.getUserId());
        } else {
            // 发给全体学生。管理员不逛前台，给他发站内消息没意义
            targets = userMapper.selectList(new LambdaQueryWrapper<User>()
                            .eq(User::getRole, RoleConstants.USER)
                            .isNull(User::getDeletedAt))
                    .stream()
                    .map(User::getId)
                    .toList();
        }

        targets.forEach(id -> push(id, request.getType(),
                request.getTitle(), request.getContent(), request.getLink()));
        return targets.size();
    }

    /** 取自己的通知，别人的当不存在。 */
    private UserNotification mine(Long userId, Long id) {
        UserNotification notification = notificationMapper.selectOne(
                new LambdaQueryWrapper<UserNotification>()
                        .eq(UserNotification::getId, id)
                        .eq(UserNotification::getUserId, userId));
        if (notification == null) {
            throw new BusinessException(BusinessException.CODE_NOT_FOUND, "消息不存在");
        }
        return notification;
    }
}
