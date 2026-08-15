package com.minimall.modules.order.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("oms_order")
public class OmsOrder {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String orderNo;
    private Long userId;
    private BigDecimal totalAmount;
    private BigDecimal discountAmount;
    private BigDecimal payAmount;
    private Long couponId;
    /** The exact sms_user_coupon row consumed by this order (for precise restore). */
    private Long userCouponId;
    /** Set only for seckill orders (sms_seckill_product.id); null for normal orders. */
    private Long seckillProductId;
    private Integer status; // -1:cancelled 0:pending 1:paid 2:shipped 3:completed
    private String receiverName;
    private String receiverPhone;
    private String receiverAddress;
    private LocalDateTime paymentTime;
    private LocalDateTime deliveryTime;
    private LocalDateTime finishTime;
    private String trackingNo;
    private String logisticsCompany;
    @Version
    private Integer version;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;

    @TableLogic
    private Integer deleted;
}
