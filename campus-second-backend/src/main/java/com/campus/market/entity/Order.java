package com.campus.market.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 订单。校园交易是当面交付，所以没有物流和收货地址，
 * 买家只留一个联系方式，卖家靠它约见面。
 *
 * <p>交易地点不记在订单上：每个卖家发布闲置时已经写好了自己的自提点
 * （product.tradePlace），订单再存一份只会两边不一致，详情页直接读商品上的就行。
 *
 * <p>钱走平台托管：买家付款后款项由平台保管，买家「确认收到」之后
 * 管理员才放款给卖家（settleStatus 置 1）。卖家在买家确认前拿不到钱。
 */
@Data
@TableName("`order`")
public class Order {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String orderNo;
    /** 买家用户 id */
    private Long userId;
    private BigDecimal totalAmount;
    /** 状态：0-待付款，1-待交付，2-已交付，3-已完成，4-已取消 */
    private Integer status;
    /** 支付方式：alipay/wechat/card，未支付为 null */
    private String payMethod;
    /** 支付时间。付完款钱进平台托管 */
    private LocalDateTime payTime;
    /** 买家留的联系方式，卖家靠它联系买家约见面 */
    private String contact;
    /** 买家留言 */
    private String remark;
    /** 卖家交付时间 */
    private LocalDateTime shipTime;
    /** 资金结算状态，见 SettleStatus：0-待结算（钱在平台），1-已放款给卖家 */
    private Integer settleStatus;
    /** 管理员放款时间 */
    private LocalDateTime settleTime;
    /** 放款备注 */
    private String settleNote;
    /** 纠纷状态，见 DisputeStatus：双方协商不下来时管理员介入 */
    private Integer disputeStatus;
    /** 平台处理说明，买卖双方都能看到 */
    private String disputeNote;
    /** 处理时间 */
    private LocalDateTime disputeAt;
    /** 退款状态，见 RefundStatus：买家申请、卖家处理 */
    private Integer refundStatus;
    /** 退款类型：1-仅退款，2-退货退款 */
    private Integer refundType;
    /** 买家填的申请原因 */
    private String refundReason;
    /** 卖家的处理说明 */
    private String refundNote;
    /** 申请或处理时间 */
    private LocalDateTime refundAt;
    /** 平台强制关闭违规订单的原因。非空即说明这单是被管理员关的，而非买卖双方取消 */
    private String closeNote;
    /** 自动确认收货时间：卖家确认交付后第 7 天，买家不点确认就由系统自动完成 */
    private LocalDateTime autoConfirmAt;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    // 关联查询用
    @TableField(exist = false)
    private List<OrderItem> items;
}
