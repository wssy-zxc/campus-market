package com.campus.market.service;

import com.campus.market.dto.response.ConversationVO;
import com.campus.market.entity.Message;
import com.campus.market.entity.MessageConversation;

import java.util.List;

/** 消息聊天：买家从闲置页发起会话，与发布者互发消息。轮询方式，不用 WebSocket。 */
public interface MessageService {

    /**
     * 买家向某件闲置的发布者发起会话（或拿到已存在的会话）。
     * 返回会话，前端拿到 conversationId 后即可发消息。
     */
    MessageConversation openConversation(Long buyerId, Long productId);

    /** 发送一条消息。sender 是当前登录用户，会话必须与其相关。 */
    Message sendMessage(Long senderId, Long conversationId, String content);

    /** 当前用户参与的会话列表（按最后消息时间倒序），附带对端用户与商品信息。 */
    List<ConversationVO> listConversations(Long userId);

    /** 会话内的消息，按时间正序。返回前会把「发给我的未读消息」标为已读。 */
    List<Message> listMessages(Long userId, Long conversationId);

    /** 我的未读消息总数，前端做小红点提醒。 */
    long unreadCount(Long userId);

    /** 删除会话（连同里面的消息）。只有会话双方能删。 */
    void deleteConversation(Long userId, Long conversationId);
}
