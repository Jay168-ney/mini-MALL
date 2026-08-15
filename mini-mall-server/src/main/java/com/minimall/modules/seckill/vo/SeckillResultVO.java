package com.minimall.modules.seckill.vo;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class SeckillResultVO {
    private String orderNo;
    private Long couponId;
    private String couponName;
    private BigDecimal couponValue;
}
