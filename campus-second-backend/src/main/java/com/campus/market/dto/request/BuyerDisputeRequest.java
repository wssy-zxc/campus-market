package com.campus.market.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/** 买家申请平台介入：和卖家谈不拢时用。 */
@Data
public class BuyerDisputeRequest {

    @NotBlank(message = "请说明申请介入的原因")
    @Size(max = 255, message = "说明最多255个字符")
    private String reason;
}
