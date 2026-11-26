package com.campus.market.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.campus.market.common.BusinessException;
import com.campus.market.common.CurrentUser;
import com.campus.market.common.PageResult;
import com.campus.market.dto.request.CreateReviewRequest;
import com.campus.market.entity.Product;
import com.campus.market.entity.Review;
import com.campus.market.mapper.OrderMapper;
import com.campus.market.mapper.ProductMapper;
import com.campus.market.mapper.ReviewMapper;
import com.campus.market.service.ReviewService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ReviewServiceImpl implements ReviewService {

    private final ReviewMapper reviewMapper;
    private final ProductMapper productMapper;
    private final OrderMapper orderMapper;

    @Override
    public List<Review> listByProduct(Long productId) {
        return reviewMapper.selectList(new LambdaQueryWrapper<Review>()
                .eq(Review::getProductId, productId)
                .orderByDesc(Review::getId));
    }

    @Override
    public PageResult<Review> listBySeller(Long sellerId, int page, int size) {
        if (sellerId == null) {
            return PageResult.of(List.of(), 0, page, size);
        }
        LambdaQueryWrapper<Review> wrapper = new LambdaQueryWrapper<Review>()
                .eq(Review::getSellerId, sellerId);
        long total = reviewMapper.selectCount(wrapper);
        List<Review> list = reviewMapper.selectList(wrapper
                .orderByDesc(Review::getId)
                .last("LIMIT " + (page - 1) * size + ", " + size));
        return PageResult.of(list, total, page, size);
    }

    @Override
    public boolean hasPurchased(Long userId, Long productId) {
        return orderMapper.countPurchased(userId, productId) > 0;
    }

    @Override
    @Transactional
    public Review createReview(Long userId, CreateReviewRequest request) {
        Product product = productMapper.selectById(request.getProductId());
        if (product == null) {
            throw new BusinessException(BusinessException.CODE_NOT_FOUND, "闲置不存在");
        }

        // 只能评价自己买过的闲置：必须存在一条「已完成」且含该闲置的订单
        if (!hasPurchased(userId, request.getProductId())) {
            throw new BusinessException(BusinessException.CODE_FORBIDDEN, "只能评价自己购买过的闲置");
        }

        // 同一闲置只评价一次，避免刷评
        long existed = reviewMapper.selectCount(new LambdaQueryWrapper<Review>()
                .eq(Review::getUserId, userId)
                .eq(Review::getProductId, request.getProductId()));
        if (existed > 0) {
            throw new BusinessException(BusinessException.CODE_CONFLICT, "您已评价过该闲置");
        }

        Review review = new Review();
        review.setProductId(request.getProductId());
        review.setOrderId(request.getOrderId());
        review.setUserId(userId);
        // 评价归属卖家，并快照成交时的闲置信息：闲置卖掉下架后口碑依然挂得住
        review.setSellerId(product.getOwnerId());
        review.setProductTitle(product.getName());
        review.setProductImage(product.getImage());
        review.setRating(request.getRating());
        review.setContent(request.getContent());
        reviewMapper.insert(review);
        return review;
    }

    @Override
    public PageResult<Review> listManageReviews(CurrentUser operator, int page, int size) {
        int offset = (page - 1) * size;

        // 卖家只看自己收到的评价；管理员看全部
        Long sellerId = operator.ownerScope();
        LambdaQueryWrapper<Review> wrapper = new LambdaQueryWrapper<>();
        if (sellerId != null) {
            wrapper.eq(Review::getSellerId, sellerId);
        }

        long total = reviewMapper.selectCount(wrapper);
        List<Review> list = reviewMapper.selectList(wrapper
                .orderByDesc(Review::getId)
                .last("LIMIT " + offset + ", " + size));
        return PageResult.of(list, total, page, size);
    }

    @Override
    public PageResult<Review> listMyReviews(Long userId, int page, int size) {
        int offset = (page - 1) * size;
        LambdaQueryWrapper<Review> wrapper = new LambdaQueryWrapper<Review>()
                .eq(Review::getUserId, userId);
        long total = reviewMapper.selectCount(wrapper);
        List<Review> list = reviewMapper.selectList(wrapper
                .orderByDesc(Review::getId)
                .last("LIMIT " + offset + ", " + size));
        return PageResult.of(list, total, page, size);
    }

    @Override
    @Transactional
    public void replyReview(CurrentUser operator, Long reviewId, String reply) {
        Review review = loadManageableReview(reviewId);
        // 学生（卖家）只能回复自己收到的评价；管理员可代回复全平台评价
        if (operator.isStudent() && !operator.id().equals(review.getSellerId())) {
            throw new BusinessException(BusinessException.CODE_FORBIDDEN, "只能回复自己收到的评价");
        }
        review.setReply(reply);
        review.setReplyAt(LocalDateTime.now());
        reviewMapper.updateById(review);
    }

    @Override
    @Transactional
    public void deleteReply(CurrentUser operator, Long reviewId) {
        Review review = loadManageableReview(reviewId);
        if (operator.isStudent() && !operator.id().equals(review.getSellerId())) {
            throw new BusinessException(BusinessException.CODE_FORBIDDEN, "只能删除自己收到的评价的回复");
        }
        // updateById skips null fields, so clear the two columns explicitly
        reviewMapper.update(null, new LambdaUpdateWrapper<Review>()
                .eq(Review::getId, reviewId)
                .set(Review::getReply, null)
                .set(Review::getReplyAt, null));
    }

    @Override
    @Transactional
    public void deleteReview(CurrentUser operator, Long reviewId) {
        // 只有管理员能删；卖家对自己的差评只能回复，不能抹掉
        operator.requireAdmin();
        if (reviewMapper.selectById(reviewId) == null) {
            throw new BusinessException(BusinessException.CODE_NOT_FOUND, "评价不存在");
        }
        reviewMapper.deleteById(reviewId);
    }

    /** 取评价并校验存在（回复仅管理员，归属校验由控制器 requireAdmin 把关）。 */
    private Review loadManageableReview(Long reviewId) {
        Review review = reviewMapper.selectById(reviewId);
        if (review == null) {
            throw new BusinessException(BusinessException.CODE_NOT_FOUND, "评价不存在");
        }
        return review;
    }
}
