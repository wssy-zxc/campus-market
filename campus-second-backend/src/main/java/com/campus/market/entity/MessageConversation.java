package com.campus.market.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** 消息会话：一个买家 + 一个卖家 + 一件商品。买家从商品详情页发起。 */
@Data
@TableName("message_conversation")
public class MessageConversation {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long buyerId;
    private Long sellerId;
    private Long productId;
    /** 商品名快照，列表展示用，商品改名不影响历史会话 */
    private String productName;
    private String lastMessage;
    private LocalDateTime lastTime;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
