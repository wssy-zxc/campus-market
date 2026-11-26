package com.campus.market.controller;

import com.campus.market.common.CurrentUser;
import com.campus.market.common.PageResult;
import com.campus.market.common.Result;
import com.campus.market.dto.request.BuyerDisputeRequest;
import com.campus.market.dto.request.CreateOrderRequest;
import com.campus.market.dto.request.DisputeRequest;
import com.campus.market.dto.request.ForceCloseRequest;
import com.campus.market.dto.request.PayRequest;
import com.campus.market.dto.request.RefundHandleRequest;
import com.campus.market.dto.request.RefundRequest;
import com.campus.market.dto.request.SettleRequest;
import com.campus.market.entity.Order;
import com.campus.market.service.OrderService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

    // ---- 买家，只能操作自己的订单 ----

    @PostMapping("/orders")
    public Result<Order> createOrder(@Valid @RequestBody CreateOrderRequest request, HttpServletRequest httpRequest) {
        return Result.success(orderService.createOrder(currentUserId(httpRequest), request));
    }

    @GetMapping("/orders")
    public Result<PageResult<Order>> getMyOrders(
            @RequestParam(required = false) Integer status,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            HttpServletRequest httpRequest) {
        return Result.success(orderService.getMyOrders(currentUserId(httpRequest), status, page, size));
    }

    @GetMapping("/orders/{id}")
    public Result<Order> getMyOrder(@PathVariable Long id, HttpServletRequest httpRequest) {
        return Result.success(orderService.getMyOrder(currentUserId(httpRequest), id));
    }

    /** 支付。选定支付方式后订单从「待付款」进「待交付」，钱进平台托管。 */
    @PostMapping("/orders/{id}/pay")
    public Result<Order> payOrder(@PathVariable Long id,
                                  @Valid @RequestBody PayRequest body,
                                  HttpServletRequest httpRequest) {
        return Result.success(orderService.payOrder(currentUserId(httpRequest), id, body));
    }

    /** 申请退款（未交付）或退货退款（已交付）。 */
    @PutMapping("/orders/{id}/refund")
    public Result<Order> applyRefund(@PathVariable Long id,
                                     @Valid @RequestBody RefundRequest body,
                                     HttpServletRequest httpRequest) {
        return Result.success(orderService.applyRefund(currentUserId(httpRequest), id, body));
    }

    /** 和卖家谈不拢时申请平台介入。要退款申请先被拒绝过。 */
    @PutMapping("/orders/{id}/dispute")
    public Result<Order> requestDispute(@PathVariable Long id,
                                        @Valid @RequestBody BuyerDisputeRequest body,
                                        HttpServletRequest httpRequest) {
        return Result.success(orderService.requestDispute(
                currentUserId(httpRequest), id, body.getReason()));
    }

    @PatchMapping("/orders/{id}/cancel")
    public Result<Void> cancelOrder(@PathVariable Long id, HttpServletRequest httpRequest) {
        orderService.cancelOrder(currentUserId(httpRequest), id);
        return Result.success();
    }

    @PatchMapping("/orders/{id}/receive")
    public Result<Void> receiveOrder(@PathVariable Long id, HttpServletRequest httpRequest) {
        orderService.receiveOrder(currentUserId(httpRequest), id);
        return Result.success();
    }

    @DeleteMapping("/orders/{id}")
    public Result<Void> deleteOrder(@PathVariable Long id, HttpServletRequest httpRequest) {
        orderService.deleteOrder(currentUserId(httpRequest), id);
        return Result.success();
    }

    // ---- 管理端，学生卖家或管理员 ----

    /**
     * 管理端订单列表。学生卖家只会拿到包含自己闲置的订单，管理员拿到全部。
     * 可按状态、订单号、资金结算情况（0-待结算 1-已放款）筛。
     */
    @GetMapping("/admin/orders")
    public Result<PageResult<Order>> getManageOrders(
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) String orderNo,
            @RequestParam(required = false) Integer settleScope,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            HttpServletRequest request) {
        CurrentUser operator = CurrentUser.from(request).requireManage();
        return Result.success(orderService.getManageOrders(operator, status, orderNo, settleScope, page, size));
    }

    @GetMapping("/admin/orders/{id}")
    public Result<Order> getManageOrderDetail(@PathVariable Long id, HttpServletRequest request) {
        CurrentUser operator = CurrentUser.from(request).requireManage();
        return Result.success(orderService.getManageOrderDetail(operator, id));
    }

    /** 平台强制关闭违规订单。只有管理员能操作，作废订单、退款并还原库存，必须写清原因。 */
    @PostMapping("/admin/orders/{id}/force-close")
    public Result<Order> forceCloseOrder(@PathVariable Long id,
                                         @Valid @RequestBody ForceCloseRequest body,
                                         HttpServletRequest request) {
        CurrentUser operator = CurrentUser.from(request).requireAdmin();
        return Result.success(orderService.forceCloseOrder(operator, id, body));
    }

    /** 确认交付。线下当面交易，是卖家把闲置交给买家的动作，管理员不参与买卖。 */
    @PostMapping("/admin/orders/{id}/ship")
    public Result<Void> shipOrder(@PathVariable Long id, HttpServletRequest request) {
        CurrentUser operator = CurrentUser.from(request).requireStudent();
        orderService.shipOrder(operator, id);
        return Result.success();
    }

    /** 卖家同意买家的取消申请：作废订单、退款给买家并重新上架闲置。 */
    @PostMapping("/admin/orders/{id}/agree-cancel")
    public Result<Void> agreeCancelOrder(@PathVariable Long id, HttpServletRequest request) {
        CurrentUser operator = CurrentUser.from(request).requireStudent();
        orderService.agreeCancelOrder(operator, id);
        return Result.success();
    }

    @DeleteMapping("/admin/orders/{id}")
    public Result<Void> manageDeleteOrder(@PathVariable Long id, HttpServletRequest request) {
        CurrentUser operator = CurrentUser.from(request).requireManage();
        orderService.manageDeleteOrder(operator, id);
        return Result.success();
    }

    /**
     * 平台介入买卖纠纷：介入中(1) / 已处理(2)。只有管理员能操作，
     * 处理说明买卖双方在各自的订单页都能看到。
     */
    @PutMapping("/admin/orders/{id}/dispute")
    public Result<Order> setDispute(@PathVariable Long id,
                                    @Valid @RequestBody DisputeRequest body,
                                    HttpServletRequest request) {
        CurrentUser operator = CurrentUser.from(request).requireAdmin();
        return Result.success(orderService.setDispute(operator, id, body));
    }

    /**
     * 处理买家的退款申请：同意退款(4) 或拒绝(3，要写原因)。
     * 卖家只能处理含自己商品的订单，管理员都能处理。
     */
    @PutMapping("/admin/orders/{id}/refund")
    public Result<Order> handleRefund(@PathVariable Long id,
                                      @Valid @RequestBody RefundHandleRequest body,
                                      HttpServletRequest request) {
        CurrentUser operator = CurrentUser.from(request).requireManage();
        return Result.success(orderService.handleRefund(operator, id, body));
    }

    /**
     * 放款：买家确认收到之后，把这笔托管中的钱结算给卖家。
     * 只有管理员能操作，body 里可以带一句放款备注。
     */
    @PutMapping("/admin/orders/{id}/settle")
    public Result<Order> settleOrder(@PathVariable Long id,
                                     @RequestBody(required = false) SettleRequest body,
                                     HttpServletRequest request) {
        CurrentUser operator = CurrentUser.from(request).requireAdmin();
        return Result.success(orderService.settleOrder(operator, id, body));
    }

    private Long currentUserId(HttpServletRequest request) {
        return CurrentUser.from(request).id();
    }
}
