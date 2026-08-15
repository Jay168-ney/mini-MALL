package com.minimall.modules.product.vo;

import com.minimall.modules.product.entity.PmsProduct;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
public class ProductExtraVO {
    private Long reviewCount;
    private BigDecimal avgRating;
    private String categoryName;
    private List<PmsProduct> relatedProducts;
}
