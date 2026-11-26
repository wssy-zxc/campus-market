package com.campus.market.service.impl;

import com.campus.market.common.AuditStatus;
import com.campus.market.common.BusinessException;
import com.campus.market.dto.request.AddCartRequest;
import com.campus.market.entity.Cart;
import com.campus.market.entity.Product;
import com.campus.market.mapper.CartMapper;
import com.campus.market.mapper.ProductMapper;
import com.campus.market.service.CartService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 购物车。二手闲置只有一件，所以一个买家对同一件闲置只能有一行，
 * 且数量恒为 1——加购物车就是「我要买这件」。
 */
@Service
@RequiredArgsConstructor
public class CartServiceImpl implements CartService {

    /** 闲置是否还在卖 */
    private static final int STOCK_ON_SALE = 1;

    private final CartMapper cartMapper;
    private final ProductMapper productMapper;

    @Override
    public List<Cart> getCart(Long userId) {
        return cartMapper.selectWithProductByUserId(userId);
    }

    @Override
    public Cart addToCart(Long userId, AddCartRequest request) {
        Product product = productMapper.selectById(request.getProductId());
        if (product == null || product.getStatus() != 1) {
            throw new BusinessException("闲置不存在或已下架");
        }
        // 未审核通过的闲置不进购物车，和前台列表保持一致
        if (!AuditStatus.isApproved(product.getAuditStatus())) {
            throw new BusinessException("闲置还在审核中，暂时不能加购");
        }
        // 只有一件，被别人买走就没有了
        if (product.getStock() == null || product.getStock() < STOCK_ON_SALE) {
            throw new BusinessException(BusinessException.CODE_STOCK_NOT_ENOUGH, "这件闲置已经被买走了");
        }
        if (product.getOwnerId() != null && product.getOwnerId().equals(userId)) {
            throw new BusinessException("不能购买自己发布的闲置");
        }

        // 同一件闲置在购物车里只留一行，重复加购当作「已经加过了」
        Cart existing = cartMapper.selectByUserIdAndProductId(userId, request.getProductId());
        if (existing != null) {
            return existing;
        }

        Cart cart = new Cart();
        cart.setUserId(userId);
        cart.setProductId(request.getProductId());
        cart.setQuantity(1);
        cartMapper.insert(cart);
        return cart;
    }

    @Override
    public void removeItem(Long userId, Long cartId) {
        Cart cart = cartMapper.selectById(cartId);
        if (cart == null || !cart.getUserId().equals(userId)) {
            throw new BusinessException(BusinessException.CODE_NOT_FOUND, "购物车项不存在");
        }
        cartMapper.deleteById(cartId);
    }
}
