package com.minimall.modules.review.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.minimall.common.PageResult;
import com.minimall.common.Result;
import com.minimall.modules.review.entity.PmsReview;
import com.minimall.modules.review.service.PmsReviewService;
import com.minimall.modules.review.vo.ReviewSummaryVO;
import com.minimall.modules.review.vo.ReviewVO;
import com.minimall.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/reviews")
@RequiredArgsConstructor
public class ReviewController {

    private final PmsReviewService reviewService;

    @PostMapping
    public Result<?> create(@org.springframework.security.core.annotation.AuthenticationPrincipal UserPrincipal user,
                            @RequestBody PmsReview review) {
        reviewService.createReview(user.getUserId(), review);
        return Result.ok();
    }

    @GetMapping("/product/{productId}")
    public Result<PageResult<ReviewVO>> productReviews(
            @PathVariable Long productId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        Page<ReviewVO> result = reviewService.getProductReviews(productId, page, size);
        return Result.ok(PageResult.of(result.getTotal(), result.getCurrent(), result.getSize(), result.getRecords()));
    }

    @GetMapping("/summary/{productId}")
    public Result<ReviewSummaryVO> summary(@PathVariable Long productId) {
        return Result.ok(reviewService.getReviewSummary(productId));
    }
}
