package com.campus.market.controller;

import com.campus.market.common.CurrentUser;
import com.campus.market.common.Result;
import com.campus.market.dto.request.SendMessageRequest;
import com.campus.market.dto.response.ConversationVO;
import com.campus.market.entity.Message;
import com.campus.market.entity.MessageConversation;
import com.campus.market.service.MessageService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/** 消息聊天。轮询方式，无需 WebSocket。买家发起会话，买卖双方互发消息。 */
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class MessageController {

    private final MessageService messageService;

    /** 买家针对某件商品发起/获取会话。 */
    @PostMapping("/conversations")
    public Result<MessageConversation> openConversation(@RequestParam Long productId,
                                                        HttpServletRequest request) {
        Long userId = CurrentUser.from(request).id();
        return Result.success(messageService.openConversation(userId, productId));
    }

    /** 当前用户的会话列表（含对端用户与商品信息）。 */
    @GetMapping("/conversations")
    public Result<List<ConversationVO>> listConversations(HttpServletRequest request) {
        Long userId = CurrentUser.from(request).id();
        return Result.success(messageService.listConversations(userId));
    }

    /** 会话内的消息列表（自动把发给我的未读标为已读）。 */
    @GetMapping("/conversations/{id}/messages")
    public Result<List<Message>> listMessages(@PathVariable Long id, HttpServletRequest request) {
        Long userId = CurrentUser.from(request).id();
        return Result.success(messageService.listMessages(userId, id));
    }

    /** 发送消息。 */
    @PostMapping("/conversations/{id}/messages")
    public Result<Message> sendMessage(@PathVariable Long id,
                                       @Valid @RequestBody SendMessageRequest body,
                                       HttpServletRequest request) {
        Long userId = CurrentUser.from(request).id();
        return Result.success(messageService.sendMessage(userId, id, body.getContent()));
    }

    /** 未读消息总数。 */
    @GetMapping("/conversations/unread-count")
    public Result<Map<String, Long>> unreadCount(HttpServletRequest request) {
        Long userId = CurrentUser.from(request).id();
        return Result.success(Map.of("count", messageService.unreadCount(userId)));
    }

    /** 删除会话（连同里面的消息），只有会话双方能删。 */
    @DeleteMapping("/conversations/{id}")
    public Result<Void> deleteConversation(@PathVariable Long id, HttpServletRequest request) {
        Long userId = CurrentUser.from(request).id();
        messageService.deleteConversation(userId, id);
        return Result.success();
    }
}
