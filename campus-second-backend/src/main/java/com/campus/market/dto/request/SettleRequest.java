package com.campus.market.dto.request;

import lombok.Data;

/** 管理员放款。买家确认收到之后，平台把这笔钱结算给卖家。 */
@Data
public class SettleRequest {
    /** 放款备注，比如转账流水号或说明 */
    private String note;
}
