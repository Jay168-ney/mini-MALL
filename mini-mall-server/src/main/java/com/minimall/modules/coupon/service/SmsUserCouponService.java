package com.minimall.modules.coupon.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.minimall.common.ErrorCode;
import com.minimall.common.exception.BusinessException;
import com.minimall.modules.coupon.entity.SmsCoupon;
import com.minimall.modules.coupon.entity.SmsUserCoupon;
import com.minimall.modules.coupon.mapper.SmsUserCouponMapper;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Service
public class SmsUserCouponService extends ServiceImpl<SmsUserCouponMapper, SmsUserCoupon> {

    private final SmsCouponService couponService;
    private final SmsUserCouponService self;

    @Autowired(required = false)
    private RedissonClient redissonClient;

    public SmsUserCouponService(SmsCouponService couponService, @Lazy SmsUserCouponService self) {
        this.couponService = couponService;
        this.self = self;
    }

    public void receive(Long userId, Long couponId) {
        if (redissonClient != null) {
            // Distributed lock mode
            RLock lock = redissonClient.getLock("lock:coupon:" + couponId);
            try {
                if (!lock.tryLock(3, 10, TimeUnit.SECONDS)) {
                    throw new BusinessException(500, "系统繁忙，请稍后再试");
                }
                self.receiveInternal(userId, couponId);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new BusinessException(500, "系统繁忙");
            } finally {
                if (lock.isHeldByCurrentThread()) {
                    lock.unlock();
                }
            }
        } else {
            // No Redis: direct receive (fine for single-instance dev)
            self.receiveInternal(userId, couponId);
        }
    }

    @Transactional
    public void receiveInternal(Long userId, Long couponId) {
        SmsCoupon coupon = couponService.getById(couponId);
        if (coupon == null || coupon.getStatus() == 0) {
            throw new BusinessException(ErrorCode.COUPON_NOT_FOUND);
        }
        LocalDateTime now = LocalDateTime.now();
        if (now.isBefore(coupon.getStartTime())) {
            throw new BusinessException(ErrorCode.COUPON_NOT_FOUND.getCode(), "优惠券未到领取时间");
        }
        if (now.isAfter(coupon.getEndTime())) {
            throw new BusinessException(ErrorCode.COUPON_EXPIRED);
        }
        long count = count(new LambdaQueryWrapper<SmsUserCoupon>()
                .eq(SmsUserCoupon::getUserId, userId)
                .eq(SmsUserCoupon::getCouponId, couponId));
        if (count > 0) {
            throw new BusinessException(ErrorCode.COUPON_ALREADY_RECEIVED);
        }

        // Atomic oversell guard: only reserve a slot if received_count is still below
        // total_count. Without Redis this is what prevents over-issuing.
        if (coupon.getTotalCount() != null && coupon.getTotalCount() > 0) {
            boolean reserved = couponService.update(null, new LambdaUpdateWrapper<SmsCoupon>()
                    .eq(SmsCoupon::getId, couponId)
                    .apply("received_count < total_count")
                    .setSql("received_count = received_count + 1"));
            if (!reserved) {
                throw new BusinessException(ErrorCode.COUPON_EXHAUSTED);
            }
        }

        SmsUserCoupon uc = new SmsUserCoupon();
        uc.setUserId(userId);
        uc.setCouponId(couponId);
        uc.setStatus(0);
        save(uc);
    }

    public List<SmsUserCoupon> getUserCoupons(Long userId, Integer status) {
        LambdaQueryWrapper<SmsUserCoupon> wrapper = new LambdaQueryWrapper<SmsUserCoupon>()
                .eq(SmsUserCoupon::getUserId, userId);
        if (status != null) {
            wrapper.eq(SmsUserCoupon::getStatus, status);
        }
        wrapper.orderByDesc(SmsUserCoupon::getCreateTime);
        return list(wrapper);
    }
}
