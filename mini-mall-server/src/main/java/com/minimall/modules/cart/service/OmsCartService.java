package com.minimall.modules.cart.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.minimall.common.ErrorCode;
import com.minimall.common.exception.BusinessException;
import com.minimall.modules.cart.entity.OmsCartItem;
import com.minimall.modules.cart.mapper.OmsCartItemMapper;
import com.minimall.modules.cart.vo.CartItemVO;
import com.minimall.modules.product.entity.PmsProduct;
import com.minimall.modules.product.entity.PmsSku;
import com.minimall.modules.product.service.PmsProductService;
import com.minimall.modules.product.service.PmsSkuService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class OmsCartService extends ServiceImpl<OmsCartItemMapper, OmsCartItem> {

    private final PmsProductService productService;
    private final PmsSkuService skuService;

    public void addToCart(Long userId, Long productId, Long skuId, Integer quantity) {
        PmsProduct product = productService.getById(productId);
        if (product == null || product.getStatus() == 0) {
            throw new BusinessException(ErrorCode.PRODUCT_NOT_FOUND);
        }
        if (skuId != null) {
            PmsSku sku = skuService.getById(skuId);
            if (sku == null) {
                throw new BusinessException(ErrorCode.PRODUCT_NOT_FOUND);
            }
            validateStock(sku.getStock(), quantity, skuId);
        } else {
            validateStock(product.getStock(), quantity, productId);
        }

        // Check existing cart item (by sku_id)
        LambdaQueryWrapper<OmsCartItem> wrapper = new LambdaQueryWrapper<OmsCartItem>()
                .eq(OmsCartItem::getUserId, userId)
                .eq(OmsCartItem::getProductId, productId);
        if (skuId != null) {
            wrapper.eq(OmsCartItem::getSkuId, skuId);
        }
        OmsCartItem existing = getOne(wrapper);
        if (existing != null) {
            // Merging into an existing row must be validated against the combined quantity
            int combined = existing.getQuantity() + quantity;
            if (skuId != null) {
                validateStock(skuService.getById(skuId).getStock(), combined, skuId);
            } else {
                validateStock(product.getStock(), combined, productId);
            }
            existing.setQuantity(combined);
            updateById(existing);
        } else {
            OmsCartItem item = new OmsCartItem();
            item.setUserId(userId);
            item.setProductId(productId);
            item.setSkuId(skuId);
            item.setQuantity(quantity);
            item.setChecked(1);
            save(item);
        }
    }

    private void validateStock(Integer stock, int quantity, Long refId) {
        if (stock == null || stock < quantity) {
            throw new BusinessException(ErrorCode.STOCK_NOT_ENOUGH);
        }
    }

    public List<OmsCartItem> getCartList(Long userId) {
        return list(new LambdaQueryWrapper<OmsCartItem>()
                .eq(OmsCartItem::getUserId, userId)
                .orderByDesc(OmsCartItem::getCreateTime));
    }

    public List<CartItemVO> getCartListEnriched(Long userId) {
        List<OmsCartItem> items = getCartList(userId);
        List<CartItemVO> vos = new ArrayList<>();
        for (OmsCartItem item : items) {
            CartItemVO vo = new CartItemVO();
            vo.setId(item.getId());
            vo.setUserId(item.getUserId());
            vo.setProductId(item.getProductId());
            vo.setSkuId(item.getSkuId());
            vo.setQuantity(item.getQuantity());
            vo.setChecked(item.getChecked());

            PmsProduct product = productService.getById(item.getProductId());
            if (product != null) {
                vo.setProductName(product.getName());
                vo.setProductImage(product.getMainImage());
                BigDecimal price = product.getPrice();
                if (item.getSkuId() != null) {
                    PmsSku sku = skuService.getById(item.getSkuId());
                    if (sku != null) price = sku.getPrice();
                }
                vo.setPrice(price);
            }
            vos.add(vo);
        }
        return vos;
    }

    public void updateQuantity(Long userId, Long cartItemId, Integer quantity) {
        OmsCartItem item = getById(cartItemId);
        if (item == null || !item.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.CART_ITEM_NOT_FOUND);
        }
        if (quantity <= 0) {
            removeById(cartItemId);
        } else {
            // Changing the quantity must still respect remaining stock
            PmsProduct product = productService.getById(item.getProductId());
            if (item.getSkuId() != null) {
                PmsSku sku = skuService.getById(item.getSkuId());
                if (sku == null) {
                    throw new BusinessException(ErrorCode.PRODUCT_NOT_FOUND);
                }
                validateStock(sku.getStock(), quantity, item.getSkuId());
            } else if (product != null) {
                validateStock(product.getStock(), quantity, item.getProductId());
            }
            item.setQuantity(quantity);
            updateById(item);
        }
    }

    public void toggleCheck(Long userId, Long cartItemId) {
        OmsCartItem item = getById(cartItemId);
        if (item != null && item.getUserId().equals(userId)) {
            item.setChecked(item.getChecked() == 1 ? 0 : 1);
            updateById(item);
        }
    }

    public void removeCartItem(Long userId, Long cartItemId) {
        OmsCartItem item = getById(cartItemId);
        if (item == null || !item.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.CART_ITEM_NOT_FOUND);
        }
        removeById(cartItemId);
    }

    public List<OmsCartItem> getCheckedItems(Long userId) {
        return list(new LambdaQueryWrapper<OmsCartItem>()
                .eq(OmsCartItem::getUserId, userId)
                .eq(OmsCartItem::getChecked, 1));
    }
}
