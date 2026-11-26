package com.campus.market.service;

import com.campus.market.entity.Favorite;

import java.util.List;

/** 商品收藏。取消收藏直接删行，不做软删除。 */
public interface FavoriteService {

    /** 我的收藏列表，带上商品信息，新收藏的排前面。 */
    List<Favorite> list(Long userId);

    /** 我收藏过的商品 id，商品列表用它一次性标记哪些已收藏。 */
    List<Long> productIds(Long userId);

    boolean isFavorited(Long userId, Long productId);

    /**
     * 点一下收藏/取消收藏。
     *
     * @return 操作之后是否处于「已收藏」
     */
    boolean toggle(Long userId, Long productId);
}
