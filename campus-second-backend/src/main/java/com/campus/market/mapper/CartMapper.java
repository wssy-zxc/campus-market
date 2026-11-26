package com.campus.market.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campus.market.entity.Cart;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface CartMapper extends BaseMapper<Cart> {
    List<Cart> selectWithProductByUserId(@Param("userId") Long userId);
    Cart selectByUserIdAndProductId(@Param("userId") Long userId,
                                     @Param("productId") Long productId);
}
