package com.campus.market.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.campus.market.common.AuditStatus;
import com.campus.market.common.CurrentUser;
import com.campus.market.common.DisputeStatus;
import com.campus.market.common.RoleConstants;
import com.campus.market.common.RefundStatus;
import com.campus.market.dto.response.DashboardOverviewResponse;
import com.campus.market.dto.response.TopProduct;
import com.campus.market.dto.response.TrendItem;
import com.campus.market.entity.Product;
import com.campus.market.entity.User;
import com.campus.market.mapper.OrderItemMapper;
import com.campus.market.mapper.OrderMapper;
import com.campus.market.mapper.ProductMapper;
import com.campus.market.mapper.UserMapper;
import com.campus.market.service.DashboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class DashboardServiceImpl implements DashboardService {

    private final OrderMapper orderMapper;
    private final OrderItemMapper orderItemMapper;
    private final ProductMapper productMapper;
    private final UserMapper userMapper;

    @Override
    public DashboardOverviewResponse getOverview(CurrentUser operator) {
        Long ownerId = operator.ownerScope();   // 管理员为 null，等于不限归属

        DashboardOverviewResponse resp = new DashboardOverviewResponse();
        resp.setTodayOrderCount(orderMapper.countTodayOrders(ownerId));
        resp.setTodaySalesAmount(orderMapper.sumTodaySales(ownerId));
        // 待处理订单 = 待交付(status=1) 的订单，等卖家交付
        resp.setPendingOrderCount(orderMapper.countAll(1, null, null, ownerId));
        // 闲置总数：未删除的、且在当前操作者可见范围内的闲置
        resp.setTotalProductCount(productMapper.selectCount(new LambdaQueryWrapper<Product>()
                .isNull(Product::getDeletedAt)
                .eq(ownerId != null, Product::getOwnerId, ownerId)));
        // 待处理退款：学生看自己闲置的，管理员看全平台
        resp.setPendingRefundCount(
                orderMapper.countPendingRefund(RefundStatus.PENDING, ownerId));
        // 托管中的资金 + 等放款的订单数：让管理员一眼看到有多少钱还挂在平台上
        resp.setEscrowAmount(orderMapper.sumEscrowAmount(ownerId));
        resp.setPendingSettleCount(orderMapper.countPendingSettle(ownerId));

        // 平台整体数据只算给管理员：学生只看自己的闲置和订单，不该看到平台全貌
        if (operator.isAdmin()) {
            resp.setTotalUserCount(userMapper.selectCount(new LambdaQueryWrapper<User>()
                    .isNull(User::getDeletedAt)
                    .eq(User::getRole, RoleConstants.USER)));
            // 发布过闲置的学生 = 名下至少还挂着一件闲置
            resp.setTotalPublisherCount(userMapper.selectCount(new LambdaQueryWrapper<User>()
                    .isNull(User::getDeletedAt)
                    .eq(User::getRole, RoleConstants.USER)
                    .inSql(User::getId, "SELECT DISTINCT owner_id FROM product WHERE deleted_at IS NULL")));
            resp.setTotalSalesAmount(orderMapper.sumPaidAmount(null));
            resp.setPendingProductAudit(productMapper.selectCount(new LambdaQueryWrapper<Product>()
                    .isNull(Product::getDeletedAt)
                    .eq(Product::getAuditStatus, AuditStatus.PENDING)));
            resp.setPendingDisputeCount(
                    orderMapper.countDispute(DisputeStatus.PROCESSING, null));
        }
        return resp;
    }

    @Override
    public List<TopProduct> getTopProducts(CurrentUser operator, int limit) {
        return orderItemMapper.selectTopProducts(limit, operator.ownerScope());
    }

    @Override
    public List<TrendItem> getTrend(CurrentUser operator, int days) {
        return orderMapper.selectTrend(days, operator.ownerScope());
    }
}
