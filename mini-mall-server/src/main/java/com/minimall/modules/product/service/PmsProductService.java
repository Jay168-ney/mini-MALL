package com.minimall.modules.product.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.minimall.common.ErrorCode;
import com.minimall.common.exception.BusinessException;
import com.minimall.modules.product.entity.PmsCategory;
import com.minimall.modules.product.entity.PmsProduct;
import com.minimall.modules.product.entity.PmsSku;
import com.minimall.modules.product.mapper.PmsProductMapper;
import com.minimall.modules.product.vo.ProductExtraVO;
import com.minimall.modules.review.mapper.PmsReviewMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PmsProductService extends ServiceImpl<PmsProductMapper, PmsProduct> {

    private final PmsReviewMapper reviewMapper;
    private final PmsCategoryService categoryService;

    @Cacheable(value = "product", key = "#id")
    public PmsProduct getProductDetail(Long id) {
        PmsProduct product = getById(id);
        if (product == null) {
            throw new BusinessException(ErrorCode.PRODUCT_NOT_FOUND);
        }
        return product;
    }

    public ProductExtraVO getProductExtra(Long id) {
        PmsProduct product = getById(id);
        if (product == null) {
            throw new BusinessException(ErrorCode.PRODUCT_NOT_FOUND);
        }
        ProductExtraVO vo = new ProductExtraVO();
        vo.setReviewCount(reviewMapper.countByProduct(id));
        vo.setAvgRating(reviewMapper.avgRatingByProduct(id).setScale(1, java.math.RoundingMode.HALF_UP));
        if (product.getCategoryId() != null) {
            PmsCategory category = categoryService.getById(product.getCategoryId());
            if (category != null) {
                vo.setCategoryName(category.getName());
            }
        }
        vo.setRelatedProducts(list(new LambdaQueryWrapper<PmsProduct>()
                .eq(PmsProduct::getStatus, 1)
                .eq(product.getCategoryId() != null, PmsProduct::getCategoryId, product.getCategoryId())
                .ne(PmsProduct::getId, id)
                .orderByDesc(PmsProduct::getSales)
                .last("LIMIT 6")));
        return vo;
    }

    public Page<PmsProduct> search(String keyword, Long categoryId, BigDecimal minPrice,
                                   BigDecimal maxPrice, int page, int size, boolean onlyOnSale) {
        return searchInternal(keyword, categoryId, minPrice, maxPrice, page, size, onlyOnSale ? 1 : null);
    }

    /** Admin list: keyword + exact status filter (null = all statuses). */
    public Page<PmsProduct> searchAdmin(String keyword, Long categoryId, Integer status, int page, int size) {
        return searchInternal(keyword, categoryId, null, null, page, size, status);
    }

    private Page<PmsProduct> searchInternal(String keyword, Long categoryId, BigDecimal minPrice,
                                            BigDecimal maxPrice, int page, int size, Integer status) {
        LambdaQueryWrapper<PmsProduct> wrapper = new LambdaQueryWrapper<PmsProduct>();
        if (status != null) {
            wrapper.eq(PmsProduct::getStatus, status);
        }
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like(PmsProduct::getName, keyword)
                    .or().like(PmsProduct::getDescription, keyword));
        }
        if (categoryId != null) {
            // A parent category should match products in all its descendant categories
            List<Long> categoryIds = categoryService.expandCategoryIds(categoryId);
            wrapper.in(PmsProduct::getCategoryId, categoryIds);
        }
        if (minPrice != null) {
            wrapper.ge(PmsProduct::getPrice, minPrice);
        }
        if (maxPrice != null) {
            wrapper.le(PmsProduct::getPrice, maxPrice);
        }
        wrapper.orderByDesc(PmsProduct::getSales);
        return page(new Page<>(page, size), wrapper);
    }

    @Cacheable(value = "hotProducts", key = "#limit")
    public List<PmsProduct> getHotProducts(int limit) {
        return list(new LambdaQueryWrapper<PmsProduct>()
                .eq(PmsProduct::getStatus, 1)
                .orderByDesc(PmsProduct::getSales)
                .last("LIMIT " + limit));
    }

    public List<PmsProduct> getNewProducts(int limit) {
        return list(new LambdaQueryWrapper<PmsProduct>()
                .eq(PmsProduct::getStatus, 1)
                .eq(PmsProduct::getIsNew, 1)
                .orderByDesc(PmsProduct::getCreateTime)
                .last("LIMIT " + limit));
    }

    @CacheEvict(value = {"product", "hotProducts"}, allEntries = true)
    public void clearCaches() {
    }
}
