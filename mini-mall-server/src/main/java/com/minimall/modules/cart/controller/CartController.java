package com.minimall.modules.cart.controller;

import com.minimall.common.Result;
import com.minimall.common.exception.BusinessException;
import com.minimall.modules.cart.entity.OmsCartItem;
import com.minimall.modules.cart.service.OmsCartService;
import com.minimall.modules.cart.vo.CartItemVO;
import com.minimall.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/cart")
@RequiredArgsConstructor
public class CartController {

    private final OmsCartService cartService;

    @PostMapping
    public Result<?> add(@org.springframework.security.core.annotation.AuthenticationPrincipal UserPrincipal user,
                         @RequestBody Map<String, Object> body) {
        Long productId = body.get("productId") instanceof Number n ? n.longValue() : null;
        Long skuId = body.get("skuId") instanceof Number n ? n.longValue() : null;
        Integer quantity = body.get("quantity") instanceof Number n ? n.intValue() : null;
        if (productId == null || quantity == null || quantity <= 0) {
            throw new BusinessException(400, "参数不合法");
        }
        cartService.addToCart(user.getUserId(), productId, skuId, quantity);
        return Result.ok();
    }

    @GetMapping
    public Result<List<CartItemVO>> list(@org.springframework.security.core.annotation.AuthenticationPrincipal UserPrincipal user) {
        return Result.ok(cartService.getCartListEnriched(user.getUserId()));
    }

    @PutMapping("/{id}")
    public Result<?> updateQuantity(@org.springframework.security.core.annotation.AuthenticationPrincipal UserPrincipal user,
                                    @PathVariable Long id,
                                    @RequestBody Map<String, Integer> body) {
        Integer quantity = body.get("quantity");
        if (quantity == null || quantity <= 0) {
            throw new BusinessException(400, "参数不合法");
        }
        cartService.updateQuantity(user.getUserId(), id, quantity);
        return Result.ok();
    }

    @PutMapping("/{id}/check")
    public Result<?> toggleCheck(@org.springframework.security.core.annotation.AuthenticationPrincipal UserPrincipal user,
                                 @PathVariable Long id) {
        cartService.toggleCheck(user.getUserId(), id);
        return Result.ok();
    }

    @DeleteMapping("/{id}")
    public Result<?> remove(@org.springframework.security.core.annotation.AuthenticationPrincipal UserPrincipal user,
                            @PathVariable Long id) {
        cartService.removeCartItem(user.getUserId(), id);
        return Result.ok();
    }
}
