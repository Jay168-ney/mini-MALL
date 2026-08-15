package com.minimall.admin.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.minimall.common.PageResult;
import com.minimall.common.Result;
import com.minimall.modules.order.entity.OmsOrder;
import com.minimall.modules.order.entity.OmsOrderItem;
import com.minimall.modules.order.mapper.OmsOrderItemMapper;
import com.minimall.modules.order.service.OmsOrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/orders")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminOrderController {

    private final OmsOrderService orderService;
    private final OmsOrderItemMapper orderItemMapper;

    @GetMapping
    public Result<PageResult<OmsOrder>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) Integer status) {
        size = Math.min(size, 100);
        com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<OmsOrder> wrapper =
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<OmsOrder>()
                        .orderByDesc(OmsOrder::getCreateTime);
        if (status != null) {
            wrapper.eq(OmsOrder::getStatus, status);
        }
        Page<OmsOrder> result = orderService.page(new Page<>(page, size), wrapper);
        return Result.ok(PageResult.of(result.getTotal(), result.getCurrent(), result.getSize(), result.getRecords()));
    }

    @GetMapping("/{id}")
    public Result<Map<String, Object>> detail(@PathVariable Long id) {
        OmsOrder order = orderService.getById(id);
        List<OmsOrderItem> items = order == null ? List.of() : orderItemMapper.selectList(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<OmsOrderItem>()
                        .eq(OmsOrderItem::getOrderId, id));
        Map<String, Object> data = new HashMap<>();
        data.put("order", order);   // Map.of would NPE on a null order
        data.put("items", items);
        return Result.ok(data);
    }

    @PostMapping("/{id}/ship")
    public Result<?> ship(@PathVariable Long id, @RequestBody Map<String, String> body) {
        String trackingNo = body.getOrDefault("trackingNo", "");
        String logisticsCompany = body.getOrDefault("logisticsCompany", "顺丰速运");
        orderService.ship(id, trackingNo, logisticsCompany);
        return Result.ok();
    }

    @PostMapping("/{id}/complete")
    public Result<?> complete(@PathVariable Long id) {
        orderService.complete(id);
        return Result.ok();
    }
}
