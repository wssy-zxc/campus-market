package com.campus.market.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campus.market.entity.Product;
import org.apache.ibatis.annotations.Mapper;

/** 商品的查询与增删改都由 MyBatis-Plus 的 BaseMapper + LambdaQueryWrapper 完成。 */
@Mapper
public interface ProductMapper extends BaseMapper<Product> {
}
