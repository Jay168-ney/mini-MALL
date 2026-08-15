package com.minimall.admin.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.minimall.common.Result;
import com.minimall.modules.order.entity.OmsOrder;
import com.minimall.modules.order.mapper.OmsOrderMapper;
import com.minimall.modules.product.entity.PmsProduct;
import com.minimall.modules.product.service.PmsProductService;
import com.minimall.modules.user.service.UmsUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/dashboard")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminDashboardController {

    private final PmsProductService productService;
    private final UmsUserService userService;
    private final OmsOrderMapper orderMapper;

    @GetMapping("/stats")
    public Result<Map<String, Object>> stats() {
        // Product count
        long productCount = productService.count(new LambdaQueryWrapper<PmsProduct>().eq(PmsProduct::getDeleted, 0));

        // User count
        long userCount = userService.count();

        // Order count
        long orderCount = orderMapper.selectCount(null);

        // Today's revenue
        LocalDateTime todayStart = LocalDate.now().atStartOfDay();
        BigDecimal todayRevenue = orderMapper.selectList(
                new LambdaQueryWrapper<OmsOrder>()
                        .ge(OmsOrder::getCreateTime, todayStart)
                        .eq(OmsOrder::getStatus, 1)
                        .or().ge(OmsOrder::getCreateTime, todayStart).eq(OmsOrder::getStatus, 2)
                        .or().ge(OmsOrder::getCreateTime, todayStart).eq(OmsOrder::getStatus, 3)
        ).stream().map(OmsOrder::getPayAmount).reduce(BigDecimal.ZERO, BigDecimal::add);

        // Recent orders (last 10)
        List<OmsOrder> recentOrders = orderMapper.selectList(
                new LambdaQueryWrapper<OmsOrder>()
                        .orderByDesc(OmsOrder::getCreateTime)
                        .last("LIMIT 10"));

        Map<String, Object> data = Map.of(
                "productCount", productCount,
                "userCount", userCount,
                "orderCount", orderCount,
                "todayRevenue", todayRevenue,
                "recentOrders", recentOrders
        );
        return Result.ok(data);
    }
}
