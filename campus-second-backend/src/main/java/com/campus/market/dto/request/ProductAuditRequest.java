package com.campus.market.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/** 管理员审核商品：通过(1) 或 驳回(2)，驳回要写清楚原因，卖家能看到。 */
@Data
public class ProductAuditRequest {

    /** 见 com.campus.market.common.AuditStatus，只接受 1(通过) 和 2(驳回) */
    @NotNull(message = "请选择审核结果")
    private Integer auditStatus;

    @Size(max = 255, message = "审核意见最多 255 个字符")
    private String remark;
}
