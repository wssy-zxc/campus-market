package com.campus.market.service;

import com.campus.market.common.CurrentUser;
import com.campus.market.common.PageResult;
import com.campus.market.dto.request.CreateOrderRequest;
import com.campus.market.dto.request.DisputeRequest;
import com.campus.market.dto.request.ForceCloseRequest;
import com.campus.market.dto.request.PayRequest;
import com.campus.market.dto.request.RefundHandleRequest;
import com.campus.market.dto.request.RefundRequest;
import com.campus.market.dto.request.SettleRequest;
import com.campus.market.entity.Order;

/**
 * 订单。分为「买家看自己的」和「管理端」两组能力。
 *
 * <p>管理端对卖家的可见范围做限制：学生只能看到 / 操作<b>包含自己闲置</b>的订单，
 * 管理员不受限。这个范围由 {@link CurrentUser#ownerScope()} 决定。
 *
 * <p>资金托管：买家付款后钱由平台保管，卖家在买家「确认收到」前拿不到。
 * 只有管理员能放款（{@link #settleOrder}），放款是整条交易链路的终点。
 */
public interface OrderService {

    // ---- 买家 ----

    /**
     * 下单。下单后是「待付款」，付完进「待交付」。
     * 二手闲置只有一件，下单就把对应闲置标记为已售出。
     */
    Order createOrder(Long userId, CreateOrderRequest request);

    PageResult<Order> getMyOrders(Long userId, Integer status, int page, int size);

    Order getMyOrder(Long userId, Long orderId);

    /**
     * 支付。平台没接真实支付通道，这里只是选定支付方式并把订单推到「待交付」，
     * 同时记下支付时间——统计和退款都要用到它。
     * 付完这笔钱进平台托管，卖家此时还拿不到。
     */
    Order payOrder(Long userId, Long orderId, PayRequest request);

    /** 取消订单。待付款直接作废；待交付先进入「取消待确认」，等卖家确认后作废退款。 */
    void cancelOrder(Long userId, Long orderId);

    void receiveOrder(Long userId, Long orderId);

    void deleteOrder(Long userId, Long orderId);

    /**
     * 申请退款（未交付）或退货退款（已交付）。
     * 同一单只能有一次进行中的申请，被拒之后可以重新申请。
     */
    Order applyRefund(Long userId, Long orderId, RefundRequest request);

    /**
     * 申请平台介入。退款申请被卖家拒绝后买家才能提，
     * 提完 dispute_status 变「介入中」，管理员在订单管理里看到并出结论。
     */
    Order requestDispute(Long userId, Long orderId, String reason);

    // ---- 管理端（卖家 / 管理员）----

    /**
     * 管理端订单列表。
     *
     * @param ownerScope 学生只看含自己闲置的订单，管理员传 null 看全平台
     * @param orderNo    订单号模糊搜索，可为空
     * @param settleScope 资金结算筛选：0-待结算，1-已放款，null 不筛选
     */
    PageResult<Order> getManageOrders(CurrentUser operator, Integer status, String orderNo,
                                       Integer settleScope, int page, int size);

    Order getManageOrderDetail(CurrentUser operator, Long orderId);

    /**
     * 平台强制关闭违规订单。只有管理员能操作，与卖家取消的区别是
     * 必须写清关闭原因（记入 closeNote），买卖双方在订单详情都能看到。
     * 作废订单、退款并还原库存（买家已付款，钱在平台托管，关闭时须原路退回）。
     */
    Order forceCloseOrder(CurrentUser operator, Long orderId, ForceCloseRequest request);

    /** 确认交付：订单状态置为「已交付」，等买家确认收到。学生只能操作含自己闲置的订单。 */
    void shipOrder(CurrentUser operator, Long orderId);

    /** 卖家同意买家的取消申请：作废订单、退款给买家并重新上架闲置。 */
    void agreeCancelOrder(CurrentUser operator, Long orderId);

    void manageDeleteOrder(CurrentUser operator, Long orderId);

    /**
     * 平台介入买卖纠纷。只有管理员能操作——买卖双方吵不出结果才需要平台出面。
     * 置「已处理」时必须写处理说明，买卖双方在各自的订单页都能看到。
     */
    Order setDispute(CurrentUser operator, Long orderId, DisputeRequest request);

    /**
     * 处理买家的退款申请。学生只能处理含自己闲置的订单，管理员都能处理。
     * 同意则订单置为已退款（未交付的同时按取消处理），拒绝必须写说明。
     */
    Order handleRefund(CurrentUser operator, Long orderId, RefundHandleRequest request);

    /**
     * 放款。买家「确认收到」（订单已完成）之后，管理员把钱结算给卖家。
     *
     * <p>只有管理员能操作：钱在平台账上，卖家自己点一下就能拿到钱的话，
     * 「托管」就没有意义了。放款是整条链路的最后一步，放完不能再撤。
     */
    Order settleOrder(CurrentUser operator, Long orderId, SettleRequest request);

    /**
     * 超时自动确认收货：卖家交付满 7 天买家仍不确认、且没有进行中的退款或纠纷时，
     * 系统代为确认（订单置「已完成」）。返回本次处理的订单数，由定时任务调用。
     */
    int autoConfirmOverdueOrders();

    /**
     * 超时未付款自动取消：下单后超过 15 分钟仍未支付，系统自动作废订单、还原库存
     * （下单那一刻就把闲置锁成「已售出」，不付钱就永远卖不掉）。返回处理订单数，由定时任务调用。
     */
    int autoCancelUnpaidOrders();
}
