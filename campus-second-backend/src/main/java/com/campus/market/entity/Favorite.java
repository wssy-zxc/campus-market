package com.campus.market.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/** 商品收藏。取消收藏直接删行，不做软删除。 */
@Data
@TableName("favorite")
public class Favorite {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private Long productId;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    // 关联查询用：列表要显示商品图、名称、现价
    @TableField(exist = false)
    private Product product;
}
