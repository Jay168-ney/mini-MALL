package com.minimall.modules.product.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.minimall.common.PageResult;
import com.minimall.common.Result;
import com.minimall.modules.product.entity.PmsProduct;
import com.minimall.modules.product.entity.PmsSku;
import com.minimall.modules.product.service.PmsProductService;
import com.minimall.modules.product.service.PmsSkuService;
import com.minimall.modules.product.vo.ProductExtraVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
public class ProductController {

    private final PmsProductService productService;
    private final PmsSkuService skuService;

    @GetMapping("/{id}")
    public Result<PmsProduct> detail(@PathVariable Long id) {
        return Result.ok(productService.getProductDetail(id));
    }

    @GetMapping("/{id}/skus")
    public Result<List<PmsSku>> skus(@PathVariable Long id) {
        return Result.ok(skuService.getByProductId(id));
    }

    @GetMapping("/{id}/extra")
    public Result<ProductExtraVO> extra(@PathVariable Long id) {
        return Result.ok(productService.getProductExtra(id));
    }

    @GetMapping("/search")
    public Result<PageResult<PmsProduct>> search(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        size = Math.min(size, 50);
        Page<PmsProduct> result = productService.search(keyword, categoryId, minPrice, maxPrice, page, size, true);
        return Result.ok(PageResult.of(result.getTotal(), result.getCurrent(), result.getSize(), result.getRecords()));
    }

    @GetMapping("/hot")
    public Result<List<PmsProduct>> hot(@RequestParam(defaultValue = "8") int limit) {
        return Result.ok(productService.getHotProducts(limit));
    }

    @GetMapping("/new")
    public Result<List<PmsProduct>> newProducts(@RequestParam(defaultValue = "8") int limit) {
        return Result.ok(productService.getNewProducts(limit));
    }
}
