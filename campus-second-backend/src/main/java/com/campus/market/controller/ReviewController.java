package com.campus.market.controller;

import com.campus.market.common.CurrentUser;
import com.campus.market.common.PageResult;
import com.campus.market.common.Result;
import com.campus.market.dto.request.CreateReviewRequest;
import com.campus.market.dto.request.ReplyReviewRequest;
import com.campus.market.entity.Review;
import com.campus.market.service.ReviewService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** 闲置评价：前台查看/提交，卖家回复，后台管理。 */
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class ReviewController {

    private final ReviewService reviewService;

    // ---- 前台 ----

    /** 某件闲置的评价列表（含卖家回复）。 */
    @GetMapping("/products/{id}/reviews")
    public Result<List<Review>> listByProduct(@PathVariable Long id) {
        return Result.success(reviewService.listByProduct(id));
    }

    /** 某个卖家收到的全部评价（跨闲置，闲置下架后仍可见）。公开，免登录。 */
    @GetMapping("/sellers/{sellerId}/reviews")
    public Result<PageResult<Review>> listBySeller(
            @PathVariable Long sellerId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return Result.success(reviewService.listBySeller(sellerId, page, size));
    }

    /** 买家提交评价。 */
    @PostMapping("/reviews")
    public Result<Review> createReview(@Valid @RequestBody CreateReviewRequest body,
                                       HttpServletRequest request) {
        Long userId = CurrentUser.from(request).id();
        return Result.success(reviewService.createReview(userId, body));
    }

    /** 当前买家是否购买过某商品（用于「买了才能评价」的按钮显隐）。 */
    @GetMapping("/products/{id}/purchased")
    public Result<Boolean> hasPurchased(@PathVariable Long id, HttpServletRequest request) {
        Long userId = CurrentUser.from(request).id();
        return Result.success(reviewService.hasPurchased(userId, id));
    }

    // ---- 管理端 ----

    @GetMapping("/admin/reviews")
    public Result<PageResult<Review>> listManageReviews(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            HttpServletRequest request) {
        CurrentUser operator = CurrentUser.from(request).requireManage();
        return Result.success(reviewService.listManageReviews(operator, page, size));
    }

    /** 当前学生作为买家发出的评价（「我发出的」维度，可回看卖家是否已回复）。 */
    @GetMapping("/admin/reviews/mine")
    public Result<PageResult<Review>> listMyReviews(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            HttpServletRequest request) {
        Long userId = CurrentUser.from(request).requireManage().id();
        return Result.success(reviewService.listMyReviews(userId, page, size));
    }

    @PostMapping("/admin/reviews/{id}/reply")
    public Result<Void> replyReview(@PathVariable Long id,
                                    @Valid @RequestBody ReplyReviewRequest body,
                                    HttpServletRequest request) {
        CurrentUser operator = CurrentUser.from(request).requireManage();
        reviewService.replyReview(operator, id, body.getReply());
        return Result.success();
    }

    /** 删除回复，评论本身保留。 */
    @DeleteMapping("/admin/reviews/{id}/reply")
    public Result<Void> deleteReply(@PathVariable Long id, HttpServletRequest request) {
        CurrentUser operator = CurrentUser.from(request).requireManage();
        reviewService.deleteReply(operator, id);
        return Result.success();
    }

    @DeleteMapping("/admin/reviews/{id}")
    public Result<Void> deleteReview(@PathVariable Long id, HttpServletRequest request) {
        CurrentUser operator = CurrentUser.from(request).requireAdmin();
        reviewService.deleteReview(operator, id);
        return Result.success();
    }
}
