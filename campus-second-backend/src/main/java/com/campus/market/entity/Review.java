package com.campus.market.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** 闲置评价。买家评价，归属卖家（不只是归属那一件闲置）。 */
@Data
@TableName("review")
public class Review {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long productId;
    private Long orderId;
    private Long userId;
    /** 被评价的卖家；闲置下架后仍靠它把评价挂在卖家名下 */
    private Long sellerId;
    /** 成交时的闲置标题快照，闲置下架后仍可显示来源 */
    private String productTitle;
    /** 成交时的闲置图片快照 */
    private String productImage;
    /** 评分 1-5 */
    private Integer rating;
    private String content;
    private String reply;
    private LocalDateTime replyAt;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
