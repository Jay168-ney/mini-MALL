package com.minimall.modules.coupon.vo;

import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class UserCouponVO {
    private Long id;
    private Long userId;
    private Long couponId;
    private Integer status;
    private LocalDateTime usedTime;
    private LocalDateTime createTime;
    // From SmsCoupon
    private String couponName;
    private Integer type;
    private BigDecimal value;
    private BigDecimal minAmount;
}
