package com.minimall.modules.review.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.minimall.common.ErrorCode;
import com.minimall.common.exception.BusinessException;
import com.minimall.modules.order.entity.OmsOrder;
import com.minimall.modules.order.entity.OmsOrderItem;
import com.minimall.modules.order.mapper.OmsOrderItemMapper;
import com.minimall.modules.order.service.OmsOrderService;
import com.minimall.modules.review.entity.PmsReview;
import com.minimall.modules.review.mapper.PmsReviewMapper;
import com.minimall.modules.review.vo.ReviewSummaryVO;
import com.minimall.modules.review.vo.ReviewVO;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class PmsReviewService extends ServiceImpl<PmsReviewMapper, PmsReview> {

    private final OmsOrderService orderService;
    private final OmsOrderItemMapper orderItemMapper;

    @CacheEvict(value = "product", key = "#review.productId")
    public void createReview(Long userId, PmsReview review) {
        if (review.getRating() == null || review.getRating() < 1 || review.getRating() > 5) {
            throw new BusinessException(ErrorCode.PARAM_ERROR.getCode(), "评分必须在1-5之间");
        }
        OmsOrder order = orderService.getById(review.getOrderId());
        if (order == null || !order.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.ORDER_NOT_FOUND);
        }
        if (order.getStatus() != 3) {
            throw new BusinessException(400, "订单未完成，无法评价");
        }
        // Verify product is in this order
        List<OmsOrderItem> items = orderItemMapper.selectList(
                new LambdaQueryWrapper<OmsOrderItem>()
                        .eq(OmsOrderItem::getOrderId, review.getOrderId())
                        .eq(OmsOrderItem::getProductId, review.getProductId()));
        if (items.isEmpty()) {
            throw new BusinessException(ErrorCode.PARAM_ERROR.getCode(), "该商品不在订单中");
        }
        long count = count(new LambdaQueryWrapper<PmsReview>()
                .eq(PmsReview::getOrderId, review.getOrderId())
                .eq(PmsReview::getProductId, review.getProductId()));
        if (count > 0) {
            // Idempotent: already reviewed — treat as success so H5 partial-failure retry isn't blocked
            return;
        }
        review.setUserId(userId);
        review.setStatus(1);
        save(review);
    }

    public Page<ReviewVO> getProductReviews(Long productId, int page, int size) {
        return baseMapper.selectReviewVOs(new Page<>(page, size), productId);
    }

    public ReviewSummaryVO getReviewSummary(Long productId) {
        ReviewSummaryVO vo = new ReviewSummaryVO();
        vo.setTotal(baseMapper.countByProduct(productId));
        vo.setAvgRating(baseMapper.avgRatingByProduct(productId).setScale(1, java.math.RoundingMode.HALF_UP));
        Map<Integer, Long> starCounts = new HashMap<>();
        for (int i = 1; i <= 5; i++) {
            starCounts.put(i, 0L);
        }
        for (Map<String, Object> row : baseMapper.ratingCountsByProduct(productId)) {
            Object rating = row.get("rating");
            Object cnt = row.get("cnt");
            if (rating != null && cnt != null) {
                starCounts.put(((Number) rating).intValue(), ((Number) cnt).longValue());
            }
        }
        vo.setStarCounts(starCounts);
        return vo;
    }
}
