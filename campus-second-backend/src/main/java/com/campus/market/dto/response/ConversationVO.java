package com.campus.market.dto.response;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 会话视图对象：除了会话本身，把「对端用户」和「关联商品」的信息也带上，
 * 前端列表能直接显示"是谁、在问哪件商品"，不用再拿 ID 二次查询。
 */
@Data
public class ConversationVO {
    private Long id;
    private Long productId;
    private String productName;
    private String productImage;
    private String lastMessage;
    private LocalDateTime lastTime;
    private LocalDateTime createdAt;

    /** 对端用户（当前用户是买家时=卖家，是卖家/管理员时=买家） */
    private Long peerId;
    private String peerUsername;
    private String peerAvatar;
    /** 对端角色：0 普通用户 / 1 管理员 / 2 卖家 */
    private Integer peerRole;
}
