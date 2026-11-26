package com.campus.market.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.campus.market.common.BusinessException;
import com.campus.market.dto.response.ConversationVO;
import com.campus.market.entity.Message;
import com.campus.market.entity.MessageConversation;
import com.campus.market.entity.Product;
import com.campus.market.entity.User;
import com.campus.market.mapper.MessageConversationMapper;
import com.campus.market.mapper.MessageMapper;
import com.campus.market.mapper.ProductMapper;
import com.campus.market.mapper.UserMapper;
import com.campus.market.service.MessageService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class MessageServiceImpl implements MessageService {

    private final MessageConversationMapper conversationMapper;
    private final MessageMapper messageMapper;
    private final ProductMapper productMapper;
    private final UserMapper userMapper;

    @Override
    @Transactional
    public MessageConversation openConversation(Long buyerId, Long productId) {
        Product product = productMapper.selectById(productId);
        if (product == null) {
            throw new BusinessException(BusinessException.CODE_NOT_FOUND, "商品不存在");
        }
        // 商品必须有卖家（owner_id 不允许为空），否则无法发起会话
        Long sellerId = product.getOwnerId();
        if (sellerId == null) {
            throw new BusinessException(BusinessException.CODE_PARAM_ERROR, "该商品没有卖家，无法发起会话");
        }

        // 同一个买家+卖家+商品只保留一个会话
        MessageConversation existing = conversationMapper.selectOne(new LambdaQueryWrapper<MessageConversation>()
                .eq(MessageConversation::getBuyerId, buyerId)
                .eq(MessageConversation::getSellerId, sellerId)
                .eq(MessageConversation::getProductId, productId));
        if (existing != null) {
            return existing;
        }

        MessageConversation conversation = new MessageConversation();
        conversation.setBuyerId(buyerId);
        conversation.setSellerId(sellerId);
        conversation.setProductId(productId);
        conversation.setProductName(product.getName());
        conversationMapper.insert(conversation);
        return conversation;
    }

    @Override
    @Transactional
    public Message sendMessage(Long senderId, Long conversationId, String content) {
        MessageConversation conversation = conversationMapper.selectById(conversationId);
        if (conversation == null) {
            throw new BusinessException(BusinessException.CODE_NOT_FOUND, "会话不存在");
        }
        // 只有会话双方能发消息
        if (!conversation.getBuyerId().equals(senderId) && !conversation.getSellerId().equals(senderId)) {
            throw new BusinessException(BusinessException.CODE_FORBIDDEN, "无权在此会话发言");
        }

        long receiverId = conversation.getBuyerId().equals(senderId)
                ? conversation.getSellerId() : conversation.getBuyerId();

        Message message = new Message();
        message.setConversationId(conversationId);
        message.setSenderId(senderId);
        message.setReceiverId(receiverId);
        message.setContent(content);
        message.setIsRead(0);
        messageMapper.insert(message);

        // 更新会话的预览信息
        conversation.setLastMessage(content);
        conversation.setLastTime(message.getCreatedAt());
        conversationMapper.updateById(conversation);

        return message;
    }

    @Override
    public List<ConversationVO> listConversations(Long userId) {
        List<MessageConversation> conversations = conversationMapper.selectList(
                new LambdaQueryWrapper<MessageConversation>()
                        .and(w -> w.eq(MessageConversation::getBuyerId, userId)
                                .or().eq(MessageConversation::getSellerId, userId))
                        .orderByDesc(MessageConversation::getLastTime)
                        .orderByDesc(MessageConversation::getId));

        return conversations.stream()
                .map(c -> toVO(userId, c))
                .collect(Collectors.toList());
    }

    /** 把会话组装成带对端用户和商品信息的 VO。 */
    private ConversationVO toVO(Long userId, MessageConversation c) {
        ConversationVO vo = new ConversationVO();
        vo.setId(c.getId());
        vo.setProductId(c.getProductId());
        vo.setProductName(c.getProductName());
        vo.setLastMessage(c.getLastMessage());
        vo.setLastTime(c.getLastTime());
        vo.setCreatedAt(c.getCreatedAt());

        // 对端：我是买家就看卖家，我是卖家就看买家
        Long peerId = c.getBuyerId().equals(userId) ? c.getSellerId() : c.getBuyerId();
        vo.setPeerId(peerId);
        User peer = userMapper.selectById(peerId);
        if (peer != null) {
            vo.setPeerUsername(peer.getUsername());
            vo.setPeerAvatar(peer.getAvatar());
            vo.setPeerRole(peer.getRole());
        }

        // 商品图片（商品可能已被删，容错）
        Product product = productMapper.selectById(c.getProductId());
        if (product != null) {
            if (vo.getProductName() == null) {
                vo.setProductName(product.getName());
            }
            vo.setProductImage(product.getImage());
        }
        return vo;
    }

    @Override
    @Transactional
    public List<Message> listMessages(Long userId, Long conversationId) {
        MessageConversation conversation = conversationMapper.selectById(conversationId);
        if (conversation == null) {
            throw new BusinessException(BusinessException.CODE_NOT_FOUND, "会话不存在");
        }
        if (!conversation.getBuyerId().equals(userId) && !conversation.getSellerId().equals(userId)) {
            throw new BusinessException(BusinessException.CODE_FORBIDDEN, "无权查看此会话");
        }

        List<Message> messages = messageMapper.selectList(new LambdaQueryWrapper<Message>()
                .eq(Message::getConversationId, conversationId)
                .orderByAsc(Message::getId));

        // 把「发给我的未读消息」标记为已读
        messages.stream()
                .filter(m -> m.getReceiverId().equals(userId) && m.getIsRead() == 0)
                .forEach(m -> {
                    m.setIsRead(1);
                    messageMapper.updateById(m);
                });

        return messages;
    }

    @Override
    public long unreadCount(Long userId) {
        return messageMapper.selectCount(new LambdaQueryWrapper<Message>()
                .eq(Message::getReceiverId, userId)
                .eq(Message::getIsRead, 0));
    }

    @Override
    @Transactional
    public void deleteConversation(Long userId, Long conversationId) {
        MessageConversation conversation = conversationMapper.selectById(conversationId);
        if (conversation == null) {
            throw new BusinessException(BusinessException.CODE_NOT_FOUND, "会话不存在");
        }
        // 只有会话双方能删，别人拿 id 乱删会被挡下
        if (!conversation.getBuyerId().equals(userId) && !conversation.getSellerId().equals(userId)) {
            throw new BusinessException(BusinessException.CODE_FORBIDDEN, "无权删除此会话");
        }

        messageMapper.delete(new LambdaQueryWrapper<Message>()
                .eq(Message::getConversationId, conversationId));
        conversationMapper.deleteById(conversationId);
    }
}
