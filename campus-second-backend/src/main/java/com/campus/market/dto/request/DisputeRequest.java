package com.campus.market.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/** 管理员处理订单纠纷：置「平台介入中(1)」或「已处理(2)」，已处理要写处理说明。 */
@Data
public class DisputeRequest {

    /** 见 com.campus.market.common.DisputeStatus */
    @NotNull(message = "请选择纠纷处理状态")
    private Integer disputeStatus;

    @Size(max = 255, message = "处理说明最多 255 个字符")
    private String note;
}
