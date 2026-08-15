package com.minimall.modules.product;

import com.minimall.common.ErrorCode;
import com.minimall.common.exception.BusinessException;
import com.minimall.modules.product.entity.PmsProduct;
import com.minimall.modules.product.mapper.PmsProductMapper;
import com.minimall.modules.product.service.PmsCategoryService;
import com.minimall.modules.product.service.PmsProductService;
import com.minimall.modules.review.mapper.PmsReviewMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PmsProductServiceTest {

    @Mock
    private PmsProductMapper productMapper;
    @Mock
    private PmsReviewMapper reviewMapper;
    @Mock
    private PmsCategoryService categoryService;

    private PmsProductService productService;

    @BeforeEach
    void setUp() {
        productService = new PmsProductService(reviewMapper, categoryService);
        ReflectionTestUtils.setField(productService, "baseMapper", productMapper);
    }

    @Test
    @DisplayName("查询不存在的商品应抛出异常")
    void getProductDetail_notFound_throwsException() {
        when(productMapper.selectById(99L)).thenReturn(null);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> productService.getProductDetail(99L));

        assertEquals(ErrorCode.PRODUCT_NOT_FOUND.getCode(), ex.getCode());
    }

    @Test
    @DisplayName("查询热卖商品返回列表")
    void getHotProducts_returnsList() {
        PmsProduct p1 = new PmsProduct();
        p1.setName("热门商品");
        p1.setPrice(new BigDecimal("99.00"));
        when(productMapper.selectList(any())).thenReturn(List.of(p1));

        List<PmsProduct> result = productService.getHotProducts(8);

        assertNotNull(result);
        assertEquals(1, result.size());
    }
}
