package com.minimall.modules.order.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.minimall.common.ErrorCode;
import com.minimall.common.PageResult;
import com.minimall.common.Result;
import com.minimall.common.exception.BusinessException;
import com.minimall.modules.order.entity.OmsOrder;
import com.minimall.modules.order.entity.OmsOrderItem;
import com.minimall.modules.order.mapper.OmsOrderItemMapper;
import com.minimall.modules.order.service.OmsOrderService;
import com.minimall.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OmsOrderService orderService;
    private final OmsOrderItemMapper orderItemMapper;

    @PostMapping("/checkout")
    public Result<OmsOrder> checkout(@org.springframework.security.core.annotation.AuthenticationPrincipal UserPrincipal user,
                                     @RequestBody Map<String, Object> body) {
        @SuppressWarnings("unchecked")
        Map<String, Object> receiverInfo = (Map<String, Object>) body.get("receiverInfo");
        Long userCouponId = body.get("userCouponId") != null
                ? ((Number) body.get("userCouponId")).longValue() : null;
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> items = (List<Map<String, Object>>) body.get("items");
        return Result.ok(orderService.checkout(user.getUserId(), receiverInfo, userCouponId, items));
    }

    @GetMapping
    public Result<PageResult<OmsOrder>> list(@org.springframework.security.core.annotation.AuthenticationPrincipal UserPrincipal user,
                                             @RequestParam(defaultValue = "1") int page,
                                             @RequestParam(defaultValue = "10") int size,
                                             @RequestParam(required = false) Integer status) {
        LambdaQueryWrapper<OmsOrder> wrapper = new LambdaQueryWrapper<OmsOrder>()
                .eq(OmsOrder::getUserId, user.getUserId())
                .orderByDesc(OmsOrder::getCreateTime);
        if (status != null) {
            wrapper.eq(OmsOrder::getStatus, status);
        }
        Page<OmsOrder> result = orderService.page(new Page<>(page, size), wrapper);
        return Result.ok(PageResult.of(result.getTotal(), result.getCurrent(), result.getSize(), result.getRecords()));
    }

    @GetMapping("/{id}")
    public Result<Map<String, Object>> detail(@org.springframework.security.core.annotation.AuthenticationPrincipal UserPrincipal user,
                                              @PathVariable Long id) {
        OmsOrder order = orderService.getById(id);
        if (order == null || !order.getUserId().equals(user.getUserId())) {
            throw new BusinessException(ErrorCode.ORDER_NOT_FOUND);
        }
        List<OmsOrderItem> items = orderItemMapper.selectList(
                new LambdaQueryWrapper<OmsOrderItem>().eq(OmsOrderItem::getOrderId, id));
        return Result.ok(Map.of("order", order, "items", items));
    }

    @PostMapping("/{id}/pay")
    public Result<?> pay(@org.springframework.security.core.annotation.AuthenticationPrincipal UserPrincipal user,
                         @PathVariable Long id) {
        orderService.pay(user.getUserId(), id);
        return Result.ok();
    }

    @PostMapping("/{id}/cancel")
    public Result<?> cancel(@org.springframework.security.core.annotation.AuthenticationPrincipal UserPrincipal user,
                            @PathVariable Long id) {
        orderService.cancel(user.getUserId(), id);
        return Result.ok();
    }

    @PostMapping("/{id}/refund")
    public Result<?> refund(@org.springframework.security.core.annotation.AuthenticationPrincipal UserPrincipal user,
                            @PathVariable Long id) {
        orderService.refund(user.getUserId(), id);
        return Result.ok();
    }

    @PostMapping("/{id}/confirm")
    public Result<?> confirm(@org.springframework.security.core.annotation.AuthenticationPrincipal UserPrincipal user,
                             @PathVariable Long id) {
        orderService.confirmReceipt(user.getUserId(), id);
        return Result.ok();
    }
}
