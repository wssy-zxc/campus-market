package com.campus.market.controller;

import com.campus.market.common.CurrentUser;
import com.campus.market.common.Result;
import com.campus.market.entity.Favorite;
import com.campus.market.service.FavoriteService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/** 商品收藏，仅限已登录用户操作自己的收藏。 */
@RestController
@RequestMapping("/api/v1/favorites")
@RequiredArgsConstructor
public class FavoriteController {

    private final FavoriteService favoriteService;

    @GetMapping
    public Result<List<Favorite>> list(HttpServletRequest request) {
        return Result.success(favoriteService.list(CurrentUser.from(request).id()));
    }

    /** 已收藏的商品 id 列表，商品列表一次性把心形图标点亮用。 */
    @GetMapping("/ids")
    public Result<List<Long>> ids(HttpServletRequest request) {
        return Result.success(favoriteService.productIds(CurrentUser.from(request).id()));
    }

    /** 单个商品的收藏状态，商品详情页用。 */
    @GetMapping("/{productId}/status")
    public Result<Map<String, Boolean>> status(@PathVariable Long productId, HttpServletRequest request) {
        boolean favorited = favoriteService.isFavorited(CurrentUser.from(request).id(), productId);
        return Result.success(Map.of("favorited", favorited));
    }

    /** 收藏 / 取消收藏。返回操作后的状态，前端据此切换按钮。 */
    @PostMapping("/{productId}")
    public Result<Map<String, Boolean>> toggle(@PathVariable Long productId, HttpServletRequest request) {
        boolean favorited = favoriteService.toggle(CurrentUser.from(request).id(), productId);
        return Result.success(Map.of("favorited", favorited));
    }
}
