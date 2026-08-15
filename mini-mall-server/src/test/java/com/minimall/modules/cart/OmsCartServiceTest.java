package com.minimall.modules.cart;

import com.minimall.common.ErrorCode;
import com.minimall.common.exception.BusinessException;
import com.minimall.modules.cart.entity.OmsCartItem;
import com.minimall.modules.cart.mapper.OmsCartItemMapper;
import com.minimall.modules.cart.service.OmsCartService;
import com.minimall.modules.product.entity.PmsProduct;
import com.minimall.modules.product.entity.PmsSku;
import com.minimall.modules.product.service.PmsProductService;
import com.minimall.modules.product.service.PmsSkuService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OmsCartServiceTest {

    @Mock
    private OmsCartItemMapper cartItemMapper;

    @Mock
    private PmsProductService productService;

    @Mock
    private PmsSkuService skuService;

    private OmsCartService cartService;

    @BeforeEach
    void setUp() {
        cartService = new OmsCartService(productService, skuService);
        ReflectionTestUtils.setField(cartService, "baseMapper", cartItemMapper);
    }

    @Test
    @DisplayName("添加商品到购物车 — 商品不存在应抛出异常")
    void addToCart_productNotFound_throwsException() {
        when(productService.getById(1L)).thenReturn(null);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> cartService.addToCart(1L, 1L, null, 1));

        assertEquals(ErrorCode.PRODUCT_NOT_FOUND.getCode(), ex.getCode());
    }

    @Test
    @DisplayName("添加已下架商品应抛出异常")
    void addToCart_productOffShelf_throwsException() {
        PmsProduct product = new PmsProduct();
        product.setStatus(0);
        when(productService.getById(1L)).thenReturn(product);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> cartService.addToCart(1L, 1L, null, 1));

        assertEquals(ErrorCode.PRODUCT_NOT_FOUND.getCode(), ex.getCode());
    }

    @Test
    @DisplayName("添加商品库存不足应抛出异常")
    void addToCart_stockNotEnough_throwsException() {
        PmsProduct product = new PmsProduct();
        product.setStatus(1);
        product.setStock(0);
        when(productService.getById(1L)).thenReturn(product);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> cartService.addToCart(1L, 1L, null, 2));

        assertEquals(ErrorCode.STOCK_NOT_ENOUGH.getCode(), ex.getCode());
    }

    @Test
    @DisplayName("删除不存在的购物车项应抛出异常")
    void removeCartItem_notFound_throwsException() {
        when(cartItemMapper.selectById(99L)).thenReturn(null);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> cartService.removeCartItem(1L, 99L));

        assertEquals(ErrorCode.CART_ITEM_NOT_FOUND.getCode(), ex.getCode());
    }
}
