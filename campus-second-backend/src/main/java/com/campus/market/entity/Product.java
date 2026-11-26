package com.campus.market.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("product")
public class Product {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String name;
    private String description;
    private BigDecimal price;
    /** 是否还在卖：1-在售，0-已售出。二手闲置只有一件，所以只可能是这两个值 */
    private Integer stock;
    private String image;
    private Integer status;
    /** 审核状态，见 AuditStatus：发布/编辑后默认为已通过（买家马上能看到），违规的由管理员事后驳回下架 */
    private Integer auditStatus;
    /** 审核意见，驳回时管理员填的原因，发布者能看到 */
    private String auditRemark;
    /** 审核时间 */
    private LocalDateTime auditAt;
    private String category;
    /** 成色/新旧程度：0-全新,1-95新,2-9成新,3-8成新,4-7成新及以下。列名 product_condition */
    // "condition" is a MySQL reserved word: it breaks both the column list and the
    // "column AS property" alias, so neither the field nor the column may be named that.
    @TableField("product_condition")
    private Integer productCondition;
    /** 入手价/原价（卖家买来花了多少），可空 */
    private BigDecimal originalPrice;
    /** 交易地点（校内自提点，如「一食堂/3号宿舍楼」） */
    private String tradePlace;
    /** 是否可小刀（可议价）：0-不可,1-可 */
    private Integer canBargain;
    /** 所属发布者用户 id；必填，不允许为空（平台不自营，所有闲置都归某个学生） */
    private Long ownerId;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
    private LocalDateTime deletedAt;
}
