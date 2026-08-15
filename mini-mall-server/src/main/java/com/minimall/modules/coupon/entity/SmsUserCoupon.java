package com.minimall.modules.coupon.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("sms_user_coupon")
public class SmsUserCoupon {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private Long couponId;
    private Integer status; // 0:unused 1:used 2:expired
    private LocalDateTime usedTime;
    private LocalDateTime createTime;
}
