package com.campus.market.service;

import com.campus.market.common.CurrentUser;
import com.campus.market.common.PageResult;
import com.campus.market.dto.request.CreateReviewRequest;
import com.campus.market.entity.Review;

import java.util.List;

/** 闲置评价：买家评价，评价归属卖家。 */
public interface ReviewService {

    /** 前台：某件闲置的评价列表（含回复）。 */
    List<Review> listByProduct(Long productId);

    /** 前台：某个卖家的全部评价（跨闲置，含已下架的快照）。 */
    PageResult<Review> listBySeller(Long sellerId, int page, int size);

    /** 买家是否已购买过某闲置（用于「买了才能评价」的前置判断）。 */
    boolean hasPurchased(Long userId, Long productId);

    /** 买家提交评价。 */
    Review createReview(Long userId, CreateReviewRequest request);

    /** 管理端：评价列表。卖家只看自己收到的评价，管理员看全部。 */
    PageResult<Review> listManageReviews(CurrentUser operator, int page, int size);

    /** 管理端：当前学生作为买家发出的评价（「我发出的」维度）。 */
    PageResult<Review> listMyReviews(Long userId, int page, int size);

    /** 回复评价，已有回复时覆盖。 */
    void replyReview(CurrentUser operator, Long reviewId, String reply);

    /** 删除回复，评论本身保留。 */
    void deleteReply(CurrentUser operator, Long reviewId);

    /** 管理员删除评价；卖家不可删。 */
    void deleteReview(CurrentUser operator, Long reviewId);
}
