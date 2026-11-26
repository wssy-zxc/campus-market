package com.campus.market.dto.response;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class TrendItem {
    private String date;
    private long orderCount;
    private BigDecimal salesAmount;
}
