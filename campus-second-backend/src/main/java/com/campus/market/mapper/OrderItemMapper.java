package com.campus.market.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campus.market.dto.response.TopProduct;
import com.campus.market.entity.OrderItem;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface OrderItemMapper extends BaseMapper<OrderItem> {

    int insertBatch(@Param("list") List<OrderItem> items);

    /**
     * 热销商品排行。
     *
     * @param ownerId 传 null 统计全部（管理员），传用户 id 只统计该卖家的商品
     */
    List<TopProduct> selectTopProducts(@Param("limit") int limit, @Param("ownerId") Long ownerId);
}
