package com.campus.market.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

/**
 * 下单入参。校园二手交易是当面交付，所以不收收货地址；
 * 交易地点也不用买家填 —— 卖家发布闲置时已经写好自提点，详情页直接展示。
 * 这里只要一个卖家能联系上的方式和一个留言。
 */
@Data
public class CreateOrderRequest {
    @NotEmpty(message = "商品列表不能为空")
    private List<Long> cartIds;

    /** 联系方式（手机号/微信/QQ 都行），卖家靠它联系买家 */
    @NotBlank(message = "联系方式不能为空")
    private String contact;

    /** 买家留言，可空 */
    private String remark;
}
