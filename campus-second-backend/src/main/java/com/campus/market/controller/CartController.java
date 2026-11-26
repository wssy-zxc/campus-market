package com.campus.market.controller;

import com.campus.market.common.CurrentUser;
import com.campus.market.common.Result;
import com.campus.market.dto.request.AddCartRequest;
import com.campus.market.entity.Cart;
import com.campus.market.service.CartService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 购物车。所有操作都只能作用于当前登录用户自己的购物车。
 * 二手闲置只有一件，所以没有「改数量」的接口——加购即要买这件。
 */
@RestController
@RequestMapping("/api/v1/cart")
@RequiredArgsConstructor
public class CartController {

    private final CartService cartService;

    @GetMapping
    public Result<List<Cart>> getCart(HttpServletRequest request) {
        return Result.success(cartService.getCart(CurrentUser.from(request).id()));
    }

    @PostMapping
    public Result<Cart> addToCart(@Valid @RequestBody AddCartRequest body, HttpServletRequest request) {
        return Result.success(cartService.addToCart(CurrentUser.from(request).id(), body));
    }

    @DeleteMapping("/{id}")
    public Result<Void> removeItem(@PathVariable Long id, HttpServletRequest request) {
        cartService.removeItem(CurrentUser.from(request).id(), id);
        return Result.success();
    }
}
