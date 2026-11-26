package com.campus.market.dto.response;

import lombok.Data;

@Data
public class TopProduct {
    private Long productId;
    private String productName;
    private String productImage;
    private long totalSold;
}
