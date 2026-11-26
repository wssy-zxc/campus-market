package com.campus.market.controller;

import com.campus.market.common.CurrentUser;
import com.campus.market.common.Result;
import com.campus.market.dto.response.DashboardOverviewResponse;
import com.campus.market.dto.response.TopProduct;
import com.campus.market.dto.response.TrendItem;
import com.campus.market.service.DashboardService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** 数据看板。卖家只看自己商品的数据，管理员看全站。 */
@RestController
@RequestMapping("/api/v1/admin/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final DashboardService dashboardService;

    @GetMapping("/overview")
    public Result<DashboardOverviewResponse> getOverview(HttpServletRequest request) {
        CurrentUser operator = CurrentUser.from(request).requireManage();
        return Result.success(dashboardService.getOverview(operator));
    }

    @GetMapping("/top-products")
    public Result<List<TopProduct>> getTopProducts(
            @RequestParam(defaultValue = "5") int limit,
            HttpServletRequest request) {
        CurrentUser operator = CurrentUser.from(request).requireManage();
        return Result.success(dashboardService.getTopProducts(operator, limit));
    }

    @GetMapping("/trend")
    public Result<List<TrendItem>> getTrend(
            @RequestParam(defaultValue = "7") int days,
            HttpServletRequest request) {
        CurrentUser operator = CurrentUser.from(request).requireManage();
        return Result.success(dashboardService.getTrend(operator, days));
    }
}
