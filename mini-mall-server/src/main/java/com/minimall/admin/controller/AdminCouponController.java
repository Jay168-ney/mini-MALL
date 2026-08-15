package com.minimall.admin.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.minimall.common.PageResult;
import com.minimall.common.Result;
import com.minimall.modules.coupon.entity.SmsCoupon;
import com.minimall.modules.coupon.service.SmsCouponService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/coupons")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminCouponController {

    private final SmsCouponService couponService;

    @GetMapping
    public Result<PageResult<SmsCoupon>> list(@RequestParam(defaultValue = "1") int page,
                                              @RequestParam(defaultValue = "10") int size) {
        Page<SmsCoupon> result = couponService.page(new Page<>(page, size),
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<SmsCoupon>()
                        .orderByDesc(SmsCoupon::getCreateTime));
        return Result.ok(PageResult.of(result.getTotal(), result.getCurrent(), result.getSize(), result.getRecords()));
    }

    @PostMapping
    public Result<?> create(@RequestBody SmsCoupon coupon) {
        couponService.save(coupon);
        return Result.ok();
    }

    @PutMapping("/{id}")
    public Result<?> update(@PathVariable Long id, @RequestBody SmsCoupon coupon) {
        coupon.setId(id);
        couponService.updateById(coupon);
        return Result.ok();
    }

    @PutMapping("/{id}/status")
    public Result<?> toggleStatus(@PathVariable Long id, @RequestBody java.util.Map<String, Integer> body) {
        SmsCoupon coupon = new SmsCoupon();
        coupon.setId(id);
        coupon.setStatus(body.get("status"));
        couponService.updateById(coupon);
        return Result.ok();
    }
}
