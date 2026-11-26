package com.campus.market.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.campus.market.common.AuditStatus;
import com.campus.market.common.BusinessException;
import com.campus.market.common.CurrentUser;
import com.campus.market.common.DisputeStatus;
import com.campus.market.common.NotificationType;
import com.campus.market.common.PageResult;
import com.campus.market.common.RefundStatus;
import com.campus.market.common.SettleStatus;
import com.campus.market.dto.request.CreateOrderRequest;
import com.campus.market.dto.request.DisputeRequest;
import com.campus.market.dto.request.ForceCloseRequest;
import com.campus.market.dto.request.PayRequest;
import com.campus.market.dto.request.RefundHandleRequest;
import com.campus.market.dto.request.RefundRequest;
import com.campus.market.dto.request.SettleRequest;
import com.campus.market.entity.Cart;
import com.campus.market.entity.Order;
import com.campus.market.entity.OrderItem;
import com.campus.market.entity.Product;
import com.campus.market.entity.User;
import com.campus.market.mapper.CartMapper;
import com.campus.market.mapper.OrderItemMapper;
import com.campus.market.mapper.OrderMapper;
import com.campus.market.mapper.ProductMapper;
import com.campus.market.mapper.UserMapper;
import com.campus.market.service.NotificationService;
import com.campus.market.service.OrderService;
import com.campus.market.util.OrderNoUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 订单。校园二手交易是当面交付，没有物流也没有收货地址：
 * 下单时买家留个联系方式与约定的交易地点，卖家看到后直接联系买家碰面。
 *
 * <p>库存语义：二手闲置只有一件，product.stock 只可能是 1(在售) 或 0(已售出)。
 * 下单即置 0，订单取消 / 退款就把对应闲置还原回 1。
 *
 * <p>资金托管：买家付款后钱由平台保管（订单 status 1/2/3 期间一直挂着），
 * 只有买家「确认收到」→ 管理员放款（{@link #settleOrder}）之后钱才到卖家手上。
 */
@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {

    /** 订单状态：0-待付款 1-待交付 2-已交付 3-已完成 4-已取消 5-取消待确认 */
    private static final int STATUS_PENDING_PAY = 0;
    private static final int STATUS_PENDING_DELIVER = 1;
    private static final int STATUS_DELIVERED = 2;
    private static final int STATUS_FINISHED = 3;
    private static final int STATUS_CANCELED = 4;
    private static final int STATUS_CANCEL_PENDING = 5;

    /** 闲置是否还在卖 */
    private static final int STOCK_ON_SALE = 1;
    private static final int STOCK_SOLD = 0;

    /** 退款类型：1-仅退款，2-退货退款 */
    private static final int REFUND_TYPE_MONEY_ONLY = 1;
    private static final int REFUND_TYPE_RETURN_GOODS = 2;

    /** 卖家确认交付后多少天，买家不确认收货就由系统自动确认（防买家赖账不点确认） */
    private static final int AUTO_CONFIRM_DAYS = 7;

    /** 下单后多少分钟没付款就自动取消订单，把锁住的闲置释放出来 */
    private static final int AUTO_CANCEL_MINUTES = 15;

    private final OrderMapper orderMapper;
    private final OrderItemMapper orderItemMapper;
    private final ProductMapper productMapper;
    private final CartMapper cartMapper;
    private final UserMapper userMapper;
    private final NotificationService notificationService;

    // ================= 买家 =================

    @Override
    @Transactional
    public Order createOrder(Long userId, CreateOrderRequest request) {
        // 只取属于当前用户的购物车行，顺带校验了 cartIds 的归属
        List<Cart> cartItems = cartMapper.selectList(new LambdaQueryWrapper<Cart>()
                .eq(Cart::getUserId, userId)
                .in(Cart::getId, request.getCartIds()));
        if (cartItems.isEmpty()) {
            throw new BusinessException("购物车商品不存在");
        }

        List<OrderItem> items = new ArrayList<>();
        BigDecimal totalAmount = BigDecimal.ZERO;

        for (Cart cart : cartItems) {
            Product product = productMapper.selectById(cart.getProductId());
            if (product == null || product.getStatus() != 1) {
                throw new BusinessException("闲置 [" + (product != null ? product.getName() : cart.getProductId())
                        + "] 不存在或已下架");
            }
            // 发布者改了闲置会回到待审核，这种也不能买，
            // 否则「先审后上架」就从购物车这条路上绕过去了
            if (!AuditStatus.isApproved(product.getAuditStatus())) {
                throw new BusinessException("闲置 [" + product.getName() + "] 正在审核中，暂时无法购买");
            }
            // 二手闲置只有一件，已经被别人买走就不能再下单
            if (product.getStock() == null || product.getStock() <= STOCK_SOLD) {
                throw new BusinessException(BusinessException.CODE_STOCK_NOT_ENOUGH,
                        "闲置 [" + product.getName() + "] 已经被别人买走了");
            }
            // 不能买自己挂出来的东西
            if (product.getOwnerId() != null && product.getOwnerId().equals(userId)) {
                throw new BusinessException("不能购买自己发布的闲置");
            }

            // 卖掉就把这件闲置标记为已售出
            product.setStock(STOCK_SOLD);
            productMapper.updateById(product);

            // 拍下时先告诉卖家一声，免得对方完全不知道自己的东西被下单了
            if (product.getOwnerId() != null) {
                notificationService.push(product.getOwnerId(), NotificationType.ORDER, "你的闲置被拍下啦",
                        "有买家拍下了你的闲置「" + product.getName() + "」（¥" + product.getPrice()
                                + "），正在等待对方付款。", "/admin/orders");
            }

            // 订单明细存的是下单那一刻的快照，之后闲置改价改名都不影响历史订单
            OrderItem orderItem = new OrderItem();
            orderItem.setProductId(product.getId());
            orderItem.setProductName(product.getName());
            orderItem.setProductImage(product.getImage());
            orderItem.setPrice(product.getPrice());
            items.add(orderItem);

            totalAmount = totalAmount.add(product.getPrice());
        }

        Order order = new Order();
        order.setOrderNo(OrderNoUtil.generate());
        order.setUserId(userId);
        order.setTotalAmount(totalAmount);
        order.setStatus(STATUS_PENDING_PAY);
        order.setContact(request.getContact());
        order.setRemark(request.getRemark());
        orderMapper.insert(order);

        items.forEach(item -> item.setOrderId(order.getId()));
        orderItemMapper.insertBatch(items);

        // 已下单的购物车行清掉
        cartItems.forEach(cart -> cartMapper.deleteById(cart.getId()));

        notificationService.push(userId, NotificationType.ORDER, "订单已提交，等待付款",
                "订单 " + order.getOrderNo() + " 已创建，应付 ¥" + order.getTotalAmount()
                        + "，请尽快完成支付。", "/order/" + order.getId());

        order.setItems(items);
        return order;
    }

    @Override
    @Transactional
    public Order payOrder(Long userId, Long orderId, PayRequest request) {
        Order order = loadOwnedOrder(userId, orderId);
        if (order.getStatus() != STATUS_PENDING_PAY) {
            throw new BusinessException(BusinessException.CODE_PARAM_ERROR, "只有待付款的订单才能支付");
        }

        order.setPayMethod(request.getPayMethod());
        order.setPayTime(LocalDateTime.now());
        order.setStatus(STATUS_PENDING_DELIVER);
        orderMapper.updateById(order);

        notificationService.push(userId, NotificationType.ORDER, "支付成功，款项已由平台托管",
                "订单 " + order.getOrderNo() + " 已支付 ¥" + order.getTotalAmount()
                        + "，这笔钱暂由平台保管，等你确认收到后才会结算给卖家。"
                        + "请尽快按约定地点当面交易。", "/order/" + order.getId());

        // 买家付了钱，卖家这边就得知道「谁买了、怎么见面交易」了
        User buyer = userMapper.selectById(order.getUserId());
        String buyerName = buyer != null && buyer.getUsername() != null ? buyer.getUsername() : "买家";
        notifySellersOfPaidOrder(order, buyerName);

        return order;
    }

    @Override
    public PageResult<Order> getMyOrders(Long userId, Integer status, int page, int size) {
        int offset = (page - 1) * size;
        List<Order> list = orderMapper.selectByUserId(userId, status, offset, size);
        long total = orderMapper.countByUserId(userId, status);
        list.forEach(order -> order.setItems(itemsOf(order.getId())));
        return PageResult.of(list, total, page, size);
    }

    @Override
    public Order getMyOrder(Long userId, Long orderId) {
        Order order = orderMapper.selectWithItemsById(orderId);
        if (order == null) {
            throw notFound();
        }
        if (!order.getUserId().equals(userId)) {
            throw forbidden("无权查看此订单");
        }
        return order;
    }

    @Override
    @Transactional
    public void cancelOrder(Long userId, Long orderId) {
        Order order = loadOwnedOrder(userId, orderId);
        if (order.getStatus() != STATUS_PENDING_PAY && order.getStatus() != STATUS_PENDING_DELIVER) {
            throw new BusinessException(BusinessException.CODE_ORDER_CANNOT_CANCEL, "当前状态不可取消");
        }

        // 待付款还没付钱，直接作废、闲置重新上架就行
        if (order.getStatus() == STATUS_PENDING_PAY) {
            restoreStock(orderId);
            order.setStatus(STATUS_CANCELED);
            orderMapper.updateById(order);
            notificationService.push(userId, NotificationType.ORDER, "订单已取消",
                    "订单 " + order.getOrderNo() + " 已取消，闲置已重新上架。",
                    "/order/" + orderId);
            return;
        }

        // 待交付说明买家已付款、钱在平台托管。此时卖家可能已经当面交货、只是还没点「确认交付」，
        // 直接作废会把卖家坑得钱货两空，所以先进入「取消待确认」，由卖家确认没交货后才退款作废。
        order.setStatus(STATUS_CANCEL_PENDING);
        orderMapper.updateById(order);

        notificationService.push(userId, NotificationType.ORDER, "取消申请已提交",
                "订单 " + order.getOrderNo() + " 已提交取消申请，等待卖家确认。",
                "/order/" + orderId);
        for (Long sellerId : sellerIdsOf(orderId)) {
            notificationService.push(sellerId, NotificationType.ORDER, "买家申请取消订单",
                    "订单 " + order.getOrderNo() + " 买家申请取消。若尚未交货请点「同意取消」，"
                            + "若已当面交货请点「确认交付」以继续交易。",
                    "/admin/orders");
        }
    }

    @Override
    @Transactional
    public void receiveOrder(Long userId, Long orderId) {
        Order order = loadOwnedOrder(userId, orderId);
        if (order.getStatus() != STATUS_DELIVERED) {
            throw new BusinessException(BusinessException.CODE_PARAM_ERROR, "当前状态不可确认收到");
        }
        order.setStatus(STATUS_FINISHED);
        orderMapper.updateById(order);

        // 买家确认后交易就算结束，钱怎么结算给卖家是平台和卖家的事，不再打扰买家
        notificationService.push(userId, NotificationType.ORDER, "交易完成",
                "订单 " + order.getOrderNo() + " 已确认收到，这次交易完成了，可以去评价一下发布者。",
                "/order/" + orderId);
    }

    @Override
    @Transactional
    public void deleteOrder(Long userId, Long orderId) {
        Order order = loadOwnedOrder(userId, orderId);
        if (order.getStatus() != STATUS_FINISHED && order.getStatus() != STATUS_CANCELED) {
            throw new BusinessException(BusinessException.CODE_PARAM_ERROR, "只能删除已完成或已取消的订单");
        }
        removeOrderWithItems(orderId);
    }

    @Override
    @Transactional
    public Order applyRefund(Long userId, Long orderId, RefundRequest request) {
        Order order = loadOwnedOrder(userId, orderId);

        Integer type = request.getRefundType();
        if (type == null || (type != REFUND_TYPE_MONEY_ONLY && type != REFUND_TYPE_RETURN_GOODS)) {
            throw new BusinessException(BusinessException.CODE_PARAM_ERROR, "退款类型只能是仅退款或退货退款");
        }
        // 待付款直接取消就行，不用走退款；已完成和已取消的也不该再申请
        if (order.getStatus() != STATUS_PENDING_DELIVER && order.getStatus() != STATUS_DELIVERED) {
            throw new BusinessException(BusinessException.CODE_PARAM_ERROR, "当前订单状态不能申请退款");
        }
        if (order.getStatus() == STATUS_PENDING_DELIVER && type == REFUND_TYPE_RETURN_GOODS) {
            throw new BusinessException(BusinessException.CODE_PARAM_ERROR, "还没交付的订单只能选「仅退款」");
        }
        if (order.getRefundStatus() != null && order.getRefundStatus() == RefundStatus.PENDING) {
            throw new BusinessException("这一单已经在退款处理中了，请等待卖家处理");
        }
        if (order.getDisputeStatus() != null && order.getDisputeStatus() == DisputeStatus.PROCESSING) {
            throw new BusinessException("平台正在介入这一单，先别重复提交，等处理结果");
        }

        LocalDateTime now = LocalDateTime.now();
        // 用 set() 显式赋值：拒绝后重新申请时要把上一次的处理说明清掉
        orderMapper.update(null, new LambdaUpdateWrapper<Order>()
                .eq(Order::getId, orderId)
                .set(Order::getRefundStatus, RefundStatus.PENDING)
                .set(Order::getRefundType, type)
                .set(Order::getRefundReason, request.getReason().trim())
                .set(Order::getRefundNote, null)
                .set(Order::getRefundAt, now));

        Order updated = orderMapper.selectById(orderId);
        updated.setItems(itemsOf(orderId));

        notificationService.push(userId, NotificationType.ORDER, "退款申请已提交",
                "订单 " + order.getOrderNo() + " 的" + refundTypeLabel(type) + "申请已提交，等待卖家处理。",
                "/order/" + orderId);

        return updated;
    }

    @Override
    @Transactional
    public Order requestDispute(Long userId, Long orderId, String reason) {
        Order order = loadOwnedOrder(userId, orderId);

        if (order.getDisputeStatus() != null && order.getDisputeStatus() == DisputeStatus.PROCESSING) {
            throw new BusinessException("平台已经在处理这一单了，请耐心等待结果");
        }
        if (order.getDisputeStatus() != null && order.getDisputeStatus() == DisputeStatus.RESOLVED) {
            throw new BusinessException("这一单平台已经出过结论了");
        }
        // 买卖双方自己先谈。卖家还没拒绝过就找平台，等于跳过协商那一步
        if (order.getRefundStatus() == null || order.getRefundStatus() != RefundStatus.REJECTED) {
            throw new BusinessException("退款申请被卖家拒绝后，才可以申请平台介入");
        }

        // 买家的诉求先写进 dispute_note，管理员处理时会覆盖成结论
        orderMapper.update(null, new LambdaUpdateWrapper<Order>()
                .eq(Order::getId, orderId)
                .set(Order::getDisputeStatus, DisputeStatus.PROCESSING)
                .set(Order::getDisputeNote, "买家申请平台介入：" + reason.trim())
                .set(Order::getDisputeAt, LocalDateTime.now()));

        Order updated = orderMapper.selectById(orderId);
        updated.setItems(itemsOf(orderId));
        return updated;
    }

    // ================= 管理端 =================

    @Override
    public PageResult<Order> getManageOrders(CurrentUser operator, Integer status, String orderNo,
                                              Integer settleScope, int page, int size) {
        int offset = (page - 1) * size;
        Long ownerId = operator.ownerScope();
        List<Order> list = orderMapper.selectAll(status, orderNo, settleScope, ownerId, offset, size);
        long total = orderMapper.countAll(status, orderNo, settleScope, ownerId);
        list.forEach(order -> order.setItems(itemsOf(order.getId())));
        return PageResult.of(list, total, page, size);
    }

    @Override
    public Order setDispute(CurrentUser operator, Long orderId, DisputeRequest request) {
        // 纠纷只能由平台处理：买家或卖家自己改这个字段等于自己给自己判案
        operator.requireAdmin();

        Integer status = request.getDisputeStatus();
        if (!DisputeStatus.isValid(status)) {
            throw new BusinessException(BusinessException.CODE_PARAM_ERROR, "纠纷状态只能是无、介入中或已处理");
        }

        Order order = orderMapper.selectById(orderId);
        if (order == null) {
            throw notFound();
        }

        String note = request.getNote() == null ? null : request.getNote().trim();
        if (status == DisputeStatus.RESOLVED && (note == null || note.isEmpty())) {
            throw new BusinessException(BusinessException.CODE_PARAM_ERROR, "标记已处理时要写处理说明，买卖双方都看得到");
        }

        // 用 set() 显式赋值：updateById 跳过 null，撤销介入时那条处理说明就清不掉了
        orderMapper.update(null, new LambdaUpdateWrapper<Order>()
                .eq(Order::getId, orderId)
                .set(Order::getDisputeStatus, status)
                .set(Order::getDisputeNote, note)
                .set(Order::getDisputeAt, DisputeStatus.isNone(status) ? null : LocalDateTime.now()));

        return orderMapper.selectById(orderId);
    }

    @Override
    public Order getManageOrderDetail(CurrentUser operator, Long orderId) {
        Order order = orderMapper.selectWithItemsById(orderId);
        if (order == null) {
            throw notFound();
        }
        // 学生只能看含自己闲置的订单
        if (operator.isStudent() && !sellerIdsOf(orderId).contains(operator.id())) {
            throw forbidden("无权查看此订单");
        }
        return order;
    }

    @Override
    @Transactional
    public Order forceCloseOrder(CurrentUser operator, Long orderId, ForceCloseRequest request) {
        // 平台强制关闭是管理员专属：作废订单、还原库存，还要写清原因给买卖双方看
        operator.requireAdmin();

        String reason = request.getReason() == null ? null : request.getReason().trim();
        if (reason == null || reason.isEmpty()) {
            throw new BusinessException(BusinessException.CODE_PARAM_ERROR, "强制关闭必须写明原因");
        }

        Order order = orderMapper.selectById(orderId);
        if (order == null) {
            throw notFound();
        }
        if (order.getStatus() != STATUS_PENDING_DELIVER) {
            throw new BusinessException(BusinessException.CODE_PARAM_ERROR, "只有待交付的订单才能强制关闭");
        }

        restoreStock(orderId);
        orderMapper.update(null, new LambdaUpdateWrapper<Order>()
                .eq(Order::getId, orderId)
                .set(Order::getStatus, STATUS_CANCELED)
                .set(Order::getRefundStatus, RefundStatus.REFUNDED)
                .set(Order::getCloseNote, reason));

        notificationService.push(order.getUserId(), NotificationType.ORDER, "订单已被平台关闭",
                "订单 " + order.getOrderNo() + " 因违规被平台关闭：" + reason + "，已付货款将原路退回。",
                "/order/" + orderId);
        for (Long sellerId : sellerIdsOf(orderId)) {
            notificationService.push(sellerId, NotificationType.ORDER, "订单已被平台关闭",
                    "订单 " + order.getOrderNo() + " 因违规被平台关闭：" + reason + "。",
                    "/admin/orders");
        }
        return orderMapper.selectById(orderId);
    }

    @Override
    @Transactional
    public void shipOrder(CurrentUser operator, Long orderId) {
        Order order = loadManageableOrder(operator, orderId);
        // 待交付(1)能确认交付；取消待确认(5)也能——卖家已当面交货，点「确认交付」即拒绝买家的取消申请
        if (order.getStatus() != STATUS_PENDING_DELIVER && order.getStatus() != STATUS_CANCEL_PENDING) {
            throw new BusinessException(BusinessException.CODE_PARAM_ERROR, "只有待交付的订单才能确认交付");
        }
        LocalDateTime now = LocalDateTime.now();
        order.setShipTime(now);
        order.setStatus(STATUS_DELIVERED);
        // 交付起算 7 天，买家不点确认收货就由定时任务自动完成，避免钱一直卡在托管里
        order.setAutoConfirmAt(now.plusDays(AUTO_CONFIRM_DAYS));
        orderMapper.updateById(order);

        notificationService.push(order.getUserId(), NotificationType.ORDER, "卖家已确认交付",
                "订单 " + order.getOrderNo() + " 卖家已确认交付，请按约定地点当面交易。"
                        + "确认东西没问题后回来点「确认收到」，平台随后会把钱结算给卖家。",
                "/order/" + orderId);
    }

    @Override
    @Transactional
    public void agreeCancelOrder(CurrentUser operator, Long orderId) {
        Order order = loadManageableOrder(operator, orderId);
        if (order.getStatus() != STATUS_CANCEL_PENDING) {
            throw new BusinessException(BusinessException.CODE_PARAM_ERROR, "这一单没有待处理的取消申请");
        }
        restoreStock(orderId);
        // 买家已付款、钱在托管，同意取消要把钱退回买家
        order.setRefundStatus(RefundStatus.REFUNDED);
        order.setStatus(STATUS_CANCELED);
        orderMapper.updateById(order);

        notificationService.push(order.getUserId(), NotificationType.ORDER, "取消申请已通过",
                "订单 " + order.getOrderNo() + " 卖家已同意取消，款项将原路退回，闲置已重新上架。",
                "/order/" + orderId);
    }

    @Override
    @Transactional
    public Order handleRefund(CurrentUser operator, Long orderId, RefundHandleRequest request) {
        Order order = loadManageableOrder(operator, orderId);

        Integer target = request.getRefundStatus();
        if (target == null || (target != RefundStatus.REFUNDED && target != RefundStatus.REJECTED)) {
            throw new BusinessException(BusinessException.CODE_PARAM_ERROR, "处理结果只能是同意退款或拒绝");
        }
        if (order.getRefundStatus() == null || order.getRefundStatus() != RefundStatus.PENDING) {
            throw new BusinessException(BusinessException.CODE_PARAM_ERROR, "这一单没有待处理的退款申请");
        }

        String note = request.getNote() == null ? null : request.getNote().trim();
        if (target == RefundStatus.REJECTED && (note == null || note.isEmpty())) {
            throw new BusinessException(BusinessException.CODE_PARAM_ERROR, "拒绝时要写清楚原因，买家看得到");
        }

        boolean refunded = target == RefundStatus.REFUNDED;

        if (refunded) {
            // 同意退款：闲置重新上架，未交付的订单同时按取消处理
            restoreStock(orderId);
            if (order.getStatus() == STATUS_PENDING_DELIVER) {
                order.setStatus(STATUS_CANCELED);
            }
        }

        LambdaUpdateWrapper<Order> update = new LambdaUpdateWrapper<Order>()
                .eq(Order::getId, orderId)
                .set(Order::getRefundStatus, target)
                .set(Order::getRefundNote, note)
                .set(Order::getRefundAt, LocalDateTime.now());
        if (refunded) {
            update.set(Order::getStatus, order.getStatus());
        }
        orderMapper.update(null, update);

        notificationService.push(order.getUserId(), NotificationType.ORDER,
                refunded ? "退款已完成" : "退款申请被拒绝",
                refunded
                        ? "订单 " + order.getOrderNo() + " 的退款已处理完成，款项将原路退回。"
                        : "订单 " + order.getOrderNo() + " 的退款申请被卖家拒绝：" + note
                        + "。如仍有异议可在订单详情里申请平台介入。",
                "/order/" + orderId);

        Order updated = orderMapper.selectById(orderId);
        updated.setItems(itemsOf(orderId));
        return updated;
    }

    @Override
    @Transactional
    public void manageDeleteOrder(CurrentUser operator, Long orderId) {
        loadManageableOrder(operator, orderId);
        removeOrderWithItems(orderId);
    }

    @Override
    @Transactional
    public Order settleOrder(CurrentUser operator, Long orderId, SettleRequest request) {
        // 钱在平台账上，卖家自己点一下就能拿到钱的话「托管」就没意义了，所以只有管理员能放款
        operator.requireAdmin();

        Order order = orderMapper.selectById(orderId);
        if (order == null) {
            throw notFound();
        }
        // 严格按「买家确认收到」这个节点卡：3-已完成 才代表买家认可这次交易
        if (order.getStatus() != STATUS_FINISHED) {
            throw new BusinessException(BusinessException.CODE_PARAM_ERROR,
                    "只有买家已确认收到的订单才能放款");
        }
        if (SettleStatus.isSettled(order.getSettleStatus())) {
            throw new BusinessException(BusinessException.CODE_PARAM_ERROR, "这一单已经放款过了");
        }
        // 有未了结的退款/纠纷就先别放：放了钱再退款，平台得自己垫
        if (order.getRefundStatus() != null && order.getRefundStatus() == RefundStatus.PENDING) {
            throw new BusinessException("这一单还有待处理的退款申请，先处理完再放款");
        }
        if (order.getDisputeStatus() != null && order.getDisputeStatus() == DisputeStatus.PROCESSING) {
            throw new BusinessException("平台正在介入这一单，等出结论后再放款");
        }

        String note = request == null || request.getNote() == null ? null : request.getNote().trim();
        if (note != null && note.isEmpty()) {
            note = null;
        }

        LocalDateTime now = LocalDateTime.now();
        orderMapper.update(null, new LambdaUpdateWrapper<Order>()
                .eq(Order::getId, orderId)
                .set(Order::getSettleStatus, SettleStatus.SETTLED)
                .set(Order::getSettleTime, now)
                .set(Order::getSettleNote, note));

        // 放款只跟卖家有关：买家那侧交易早已结束，再推一条「已放款」只会变成噪音
        for (Long sellerId : sellerIdsOf(orderId)) {
            notificationService.push(sellerId, NotificationType.ORDER, "款项已到账",
                    "订单 " + order.getOrderNo() + " 买家已确认收到，平台已把 ¥"
                            + order.getTotalAmount() + " 结算给你。", "/admin/orders");
        }

        Order updated = orderMapper.selectById(orderId);
        updated.setItems(itemsOf(orderId));
        return updated;
    }

    @Override
    @Transactional
    public int autoConfirmOverdueOrders() {
        LocalDateTime now = LocalDateTime.now();
        List<Order> overdue = orderMapper.selectList(new LambdaQueryWrapper<Order>()
                .eq(Order::getStatus, STATUS_DELIVERED)
                .isNotNull(Order::getAutoConfirmAt)
                .le(Order::getAutoConfirmAt, now));

        int done = 0;
        for (Order order : overdue) {
            // 有进行中的退款或纠纷就跳过，等人工处理完再决定钱往哪走
            if (order.getRefundStatus() != null && order.getRefundStatus() == RefundStatus.PENDING) {
                continue;
            }
            if (order.getDisputeStatus() != null && order.getDisputeStatus() == DisputeStatus.PROCESSING) {
                continue;
            }
            // 再校验一次状态，防止和买家点确认/申请退款并发时误改
            int updated = orderMapper.update(null, new LambdaUpdateWrapper<Order>()
                    .eq(Order::getId, order.getId())
                    .eq(Order::getStatus, STATUS_DELIVERED)
                    .set(Order::getStatus, STATUS_FINISHED));
            if (updated > 0) {
                done++;
                notificationService.push(order.getUserId(), NotificationType.ORDER, "订单已自动确认收货",
                        "订单 " + order.getOrderNo() + " 交付已满 " + AUTO_CONFIRM_DAYS
                                + " 天，系统已自动确认收货，平台将为你结算给卖家。",
                        "/order/" + order.getId());
            }
        }
        return done;
    }

    @Override
    @Transactional
    public int autoCancelUnpaidOrders() {
        LocalDateTime deadline = LocalDateTime.now().minusMinutes(AUTO_CANCEL_MINUTES);
        List<Order> overdue = orderMapper.selectList(new LambdaQueryWrapper<Order>()
                .eq(Order::getStatus, STATUS_PENDING_PAY)
                .le(Order::getCreatedAt, deadline));

        int done = 0;
        for (Order order : overdue) {
            // 先原子地把「待付款」改成「已取消」：更新带 status=0 条件，
            // 防止和买家「卡点付款」并发时把刚付过款的订单误取消。
            int updated = orderMapper.update(null, new LambdaUpdateWrapper<Order>()
                    .eq(Order::getId, order.getId())
                    .eq(Order::getStatus, STATUS_PENDING_PAY)
                    .set(Order::getStatus, STATUS_CANCELED));
            if (updated == 0) {
                continue;
            }
            // 状态改成功后才还原库存，避免「已付款、闲置却被重新上架」的错位
            restoreStock(order.getId());
            done++;
            notificationService.push(order.getUserId(), NotificationType.ORDER, "订单已超时取消",
                    "订单 " + order.getOrderNo() + " 超过 " + AUTO_CANCEL_MINUTES
                            + " 分钟未支付，已自动取消，闲置已重新上架。",
                    "/order/" + order.getId());
        }
        return done;
    }

    // ================= 内部工具 =================

    /** 取订单并校验属于该买家。 */
    private Order loadOwnedOrder(Long userId, Long orderId) {
        Order order = orderMapper.selectById(orderId);
        if (order == null) {
            throw notFound();
        }
        if (!order.getUserId().equals(userId)) {
            throw forbidden("无权操作此订单");
        }
        return order;
    }

    /** 取订单并校验当前操作者有没有管理它的权限（学生限自己闲置，管理员不限）。 */
    private Order loadManageableOrder(CurrentUser operator, Long orderId) {
        Order order = orderMapper.selectById(orderId);
        if (order == null) {
            throw notFound();
        }
        if (operator.isStudent() && !sellerIdsOf(orderId).contains(operator.id())) {
            throw forbidden("无权操作此订单");
        }
        return order;
    }

    /** 订单涉及的卖家（去重）。一单可能同时买了好几个人的闲置，放款要通知到每个人。 */
    private List<Long> sellerIdsOf(Long orderId) {
        List<Long> productIds = itemsOf(orderId).stream().map(OrderItem::getProductId).toList();
        if (productIds.isEmpty()) {
            return List.of();
        }
        return productMapper.selectList(new LambdaQueryWrapper<Product>()
                        .in(Product::getId, productIds)
                        .select(Product::getOwnerId))
                .stream()
                .map(Product::getOwnerId)
                .filter(java.util.Objects::nonNull)
                .distinct()
                .toList();
    }

    /**
     * 买家付款后，通知每个卖家「谁买了、买了啥、在哪见面、怎么联系」。
     * 同一单里不同卖家的闲置会按卖家分组各自推送，互不打扰。
     */
    private void notifySellersOfPaidOrder(Order order, String buyerName) {
        List<OrderItem> items = itemsOf(order.getId());
        if (items.isEmpty()) {
            return;
        }

        // 按卖家分组，一单可能含多个卖家的闲置
        Map<Long, List<OrderItem>> bySeller = new HashMap<>();
        for (OrderItem item : items) {
            Product product = productMapper.selectById(item.getProductId());
            Long owner = product != null ? product.getOwnerId() : null;
            if (owner == null) {
                continue;
            }
            bySeller.computeIfAbsent(owner, k -> new ArrayList<>()).add(item);
        }

        for (Map.Entry<Long, List<OrderItem>> entry : bySeller.entrySet()) {
            Long sellerId = entry.getKey();
            List<OrderItem> sellerItems = entry.getValue();
            String names = sellerItems.stream()
                    .map(OrderItem::getProductName)
                    .collect(Collectors.joining("、"));

            Product first = productMapper.selectById(sellerItems.get(0).getProductId());
            String tradePlace = first != null && first.getTradePlace() != null && !first.getTradePlace().isBlank()
                    ? first.getTradePlace() : "请与买家协商见面地点";
            String contact = order.getContact() != null && !order.getContact().isBlank()
                    ? order.getContact() : "（买家未留联系方式）";

            notificationService.push(sellerId, NotificationType.ORDER, "有买家已付款，请尽快当面交易",
                    "买家「" + buyerName + "」已付款 ¥" + order.getTotalAmount()
                            + "（平台托管中，你确认交付后由管理员放款给你），拍下了你的：「" + names + "」。\n"
                            + "交易地点：" + tradePlace + "\n"
                            + "买家联系方式：" + contact + "\n"
                            + "请在「我的集市」里确认交付。",
                    "/admin/orders");
        }
    }

    private List<OrderItem> itemsOf(Long orderId) {
        return orderItemMapper.selectList(new LambdaQueryWrapper<OrderItem>().eq(OrderItem::getOrderId, orderId));
    }

    /** 把订单调走的闲置重新标记为在售。 */
    private void restoreStock(Long orderId) {
        for (OrderItem item : itemsOf(orderId)) {
            Product product = productMapper.selectById(item.getProductId());
            if (product != null) {
                product.setStock(STOCK_ON_SALE);
                productMapper.updateById(product);
            }
        }
    }

    /** 连明细一起删掉订单。 */
    private void removeOrderWithItems(Long orderId) {
        orderItemMapper.delete(new LambdaQueryWrapper<OrderItem>().eq(OrderItem::getOrderId, orderId));
        orderMapper.deleteById(orderId);
    }

    private String refundTypeLabel(Integer type) {
        return type != null && type == REFUND_TYPE_RETURN_GOODS ? "退货退款" : "仅退款";
    }

    private BusinessException notFound() {
        return new BusinessException(BusinessException.CODE_NOT_FOUND, "订单不存在");
    }

    private BusinessException forbidden(String message) {
        return new BusinessException(BusinessException.CODE_FORBIDDEN, message);
    }
}
