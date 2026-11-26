package com.campus.market.service;

import com.campus.market.dto.request.AddCartRequest;
import com.campus.market.entity.Cart;

import java.util.List;

/** 购物车。二手闲置只有一件，数量恒为 1，所以没有「改数量」这回事。 */
public interface CartService {
    List<Cart> getCart(Long userId);
    Cart addToCart(Long userId, AddCartRequest request);
    void removeItem(Long userId, Long cartId);
}
