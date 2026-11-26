package com.campus.market.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campus.market.dto.response.TrendItem;
import com.campus.market.entity.Order;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.util.List;

/**
 * 订单的复杂查询。
 *
 * <p>带 {@code ownerId} 参数的方法传 null 表示不限制归属（管理员视角）；
 * 传具体用户 id 表示只看「包含该学生闲置」的订单（学生视角）。
 * 具体 SQL 见 resources/mapper/OrderMapper.xml。
 */
@Mapper
public interface OrderMapper extends BaseMapper<Order> {

    Order selectWithItemsById(@Param("id") Long id);

    List<Order> selectByUserId(@Param("userId") Long userId,
                               @Param("status") Integer status,
                               @Param("offset") int offset,
                               @Param("size") int size);

    long countByUserId(@Param("userId") Long userId, @Param("status") Integer status);

    List<Order> selectAll(@Param("status") Integer status,
                          @Param("orderNo") String orderNo,
                          @Param("settleScope") Integer settleScope,
                          @Param("ownerId") Long ownerId,
                          @Param("offset") int offset,
                          @Param("size") int size);

    long countAll(@Param("status") Integer status,
                  @Param("orderNo") String orderNo,
                  @Param("settleScope") Integer settleScope,
                  @Param("ownerId") Long ownerId);

    long countTodayOrders(@Param("ownerId") Long ownerId);

    BigDecimal sumTodaySales(@Param("ownerId") Long ownerId);

    /** 某个买家累计消费（只算付过款的订单），用户详情里给管理员看。 */
    BigDecimal sumPaidAmountByUserId(@Param("userId") Long userId);

    /** 统计某买家是否购买过某商品（已完成订单且含该商品），用于评价前校验。 */
    int countPurchased(@Param("userId") Long userId, @Param("productId") Long productId);

    /** 累计交易额，ownerId 为 null 时是全平台。 */
    BigDecimal sumPaidAmount(@Param("ownerId") Long ownerId);

    /** 某状态的纠纷单数，用于订单监控和数据看板。 */
    long countDispute(@Param("disputeStatus") Integer disputeStatus,
                      @Param("ownerId") Long ownerId);

    /** 待处理的退款申请数。学生看自己的，管理员看全平台。 */
    long countPendingRefund(@Param("refundStatus") Integer refundStatus,
                            @Param("ownerId") Long ownerId);

    /** 平台托管中的资金：已付款但还没放款的订单金额合计。 */
    BigDecimal sumEscrowAmount(@Param("ownerId") Long ownerId);

    /** 买家已确认收到、等管理员放款的订单数。 */
    long countPendingSettle(@Param("ownerId") Long ownerId);

    List<TrendItem> selectTrend(@Param("days") int days, @Param("ownerId") Long ownerId);
}
