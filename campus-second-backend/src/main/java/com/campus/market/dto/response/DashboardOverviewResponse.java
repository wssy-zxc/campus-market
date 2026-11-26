package com.campus.market.dto.response;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 数据看板概览。
 *
 * <p>前四项买卖双方看的范围不同（学生的 ownerScope 是自己，管理员看全平台）；
 * 平台数据只有管理员有值，学生看到的是 0——那是平台整体数据，不该给学生看。
 */
@Data
public class DashboardOverviewResponse {

    // ---- 订单与闲置：学生看自己的，管理员看全平台 ----
    private long todayOrderCount;
    private BigDecimal todaySalesAmount;
    private long pendingOrderCount;
    private long totalProductCount;
    /** 平台托管中的资金：已付款但还没放款的订单金额合计 */
    private BigDecimal escrowAmount;
    /** 买家已确认收到、等管理员放款的订单数 */
    private long pendingSettleCount;

    // ---- 平台整体数据：仅管理员 ----
    /** 学生账号数（不含管理员） */
    private long totalUserCount;
    /** 发布过闲置的学生数：名下至少挂着一件闲置 */
    private long totalPublisherCount;
    /** 累计交易额（付过款的订单） */
    private BigDecimal totalSalesAmount;
    /** 待审核的闲置数 */
    private long pendingProductAudit;
    /** 平台介入中的订单纠纷数 */
    private long pendingDisputeCount;
    /** 待处理的退款申请数 */
    private long pendingRefundCount;
}
