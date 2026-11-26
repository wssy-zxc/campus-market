package com.campus.market.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

/** 支付订单。平台没接真实支付，这里只是把支付方式记下来。 */
@Data
public class PayRequest {

    @NotBlank(message = "请选择支付方式")
    @Pattern(regexp = "^(alipay|wechat|card)$", message = "支付方式只能是支付宝、微信或银行卡")
    private String payMethod;
}
