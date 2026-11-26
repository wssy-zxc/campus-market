package com.campus.market.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/** 买家申请退款（未发货）或退货退款（已发货）。 */
@Data
public class RefundRequest {

    /** 1-仅退款，2-退货退款 */
    @NotNull(message = "请选择退款类型")
    private Integer refundType;

    @NotBlank(message = "请填写申请原因")
    @Size(max = 255, message = "原因最多255个字符")
    private String reason;
}
