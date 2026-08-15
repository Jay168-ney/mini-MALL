package com.minimall.modules.coupon.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.minimall.common.Result;
import com.minimall.modules.coupon.entity.SmsCoupon;
import com.minimall.modules.coupon.entity.SmsUserCoupon;
import com.minimall.modules.coupon.service.SmsCouponService;
import com.minimall.modules.coupon.service.SmsUserCouponService;
import com.minimall.modules.coupon.vo.UserCouponVO;
import com.minimall.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("/api/coupons")
@RequiredArgsConstructor
public class CouponController {

    private final SmsCouponService couponService;
    private final SmsUserCouponService userCouponService;

    @GetMapping
    public Result<List<SmsCoupon>> list() {
        return Result.ok(couponService.list(new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<SmsCoupon>()
                .eq(SmsCoupon::getStatus, 1)
                .orderByDesc(SmsCoupon::getCreateTime)));
    }

    @PostMapping("/{id}/receive")
    public Result<?> receive(@org.springframework.security.core.annotation.AuthenticationPrincipal UserPrincipal user,
                             @PathVariable Long id) {
        userCouponService.receive(user.getUserId(), id);
        return Result.ok();
    }

    @GetMapping("/my")
    public Result<List<UserCouponVO>> myCoupons(
            @org.springframework.security.core.annotation.AuthenticationPrincipal UserPrincipal user,
            @RequestParam(required = false) Integer status) {
        List<SmsUserCoupon> userCoupons = userCouponService.getUserCoupons(user.getUserId(), status);
        List<UserCouponVO> vos = new ArrayList<>();
        for (SmsUserCoupon uc : userCoupons) {
            UserCouponVO vo = new UserCouponVO();
            vo.setId(uc.getId());
            vo.setUserId(uc.getUserId());
            vo.setCouponId(uc.getCouponId());
            vo.setStatus(uc.getStatus());
            vo.setUsedTime(uc.getUsedTime());
            vo.setCreateTime(uc.getCreateTime());
            SmsCoupon coupon = couponService.getById(uc.getCouponId());
            if (coupon != null) {
                vo.setCouponName(coupon.getName());
                vo.setType(coupon.getType());
                vo.setValue(coupon.getValue());
                vo.setMinAmount(coupon.getMinAmount());
            }
            vos.add(vo);
        }
        return Result.ok(vos);
    }
}
