package com.campus.market.service;

import com.campus.market.common.CurrentUser;
import com.campus.market.dto.response.DashboardOverviewResponse;
import com.campus.market.dto.response.TopProduct;
import com.campus.market.dto.response.TrendItem;

import java.util.List;

/**
 * 数据看板。
 *
 * <p>管理员看到的是全站数据；卖家看到的是<b>只统计自己名下商品</b>的数据，
 * 范围由 {@link CurrentUser#ownerScope()} 决定。
 */
public interface DashboardService {

    DashboardOverviewResponse getOverview(CurrentUser operator);

    List<TopProduct> getTopProducts(CurrentUser operator, int limit);

    List<TrendItem> getTrend(CurrentUser operator, int days);
}
