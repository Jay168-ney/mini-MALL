package com.minimall.modules.seckill.vo;

import lombok.Data;

import java.math.BigDecimal;

/**
 * Seckill product card for the H5 list: the raw {@code SmsSeckillProduct} plus the
 * joined product name/image so the UI can render a real card instead of a placeholder.
 */
@Data
public class SeckillProductVO {
    private Long id;
    private Long sessionId;
    private Long productId;
    private Long skuId;
    private BigDecimal seckillPrice;
    private Integer stock;
    private Integer limitPerUser;
    private Integer status;
    private String productName;
    private String productImage;
}
