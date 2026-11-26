package com.campus.market.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class AddCartRequest {
    @NotNull(message = "闲置ID不能为空")
    private Long productId;
}
