package com.campus.market.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/** 卖家处理买家的退款申请：同意（已退款）或拒绝（要写说明）。 */
@Data
public class RefundHandleRequest {

    /** 见 RefundStatus：4-同意并退款，3-拒绝 */
    @NotNull(message = "请选择处理结果")
    private Integer refundStatus;

    /** 处理说明。拒绝时必填，买家要知道为什么 */
    @Size(max = 255, message = "处理说明最多255个字符")
    private String note;
}
