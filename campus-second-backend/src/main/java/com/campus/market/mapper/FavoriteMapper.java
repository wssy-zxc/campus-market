package com.campus.market.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campus.market.entity.Favorite;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface FavoriteMapper extends BaseMapper<Favorite> {

    /** 收藏列表，带上商品信息（商品被删了也返回，前端显示成「已下架」）。 */
    List<Favorite> selectWithProductByUserId(@Param("userId") Long userId);
}
