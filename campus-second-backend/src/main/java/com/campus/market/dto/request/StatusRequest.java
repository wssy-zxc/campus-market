package com.campus.market.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 管理员启用/禁用账号。
 *
 * <p>违规了就把账号禁掉，而不是改别人的密码——改完密码用户自己也不知道，
 * 效果一样是进不去，但他连原因都看不出来。
 */
@Data
public class StatusRequest {

    /** 1=正常（启用），0=已禁用，取值见 com.campus.market.common.UserStatus */
    @NotNull(message = "状态不能为空")
    private Integer status;
}
