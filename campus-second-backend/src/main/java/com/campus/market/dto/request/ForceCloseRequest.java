package com.campus.market.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/** 管理员强制关闭违规订单。作废订单、退款并还原库存，必须写清关闭原因。 */
@Data
public class ForceCloseRequest {
    @NotBlank(message = "强制关闭必须写明原因")
    private String reason;
}
