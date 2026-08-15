package com.minimall.admin.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.minimall.common.PageResult;
import com.minimall.common.Result;
import com.minimall.modules.product.entity.PmsCategory;
import com.minimall.modules.product.entity.PmsProduct;
import com.minimall.modules.product.entity.PmsSku;
import com.minimall.modules.product.service.PmsCategoryService;
import com.minimall.modules.product.service.PmsProductService;
import com.minimall.modules.product.service.PmsSkuService;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/products")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminProductController {

    private final PmsProductService productService;
    private final PmsCategoryService categoryService;
    private final PmsSkuService skuService;

    @GetMapping
    public Result<PageResult<PmsProduct>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) Integer status) {
        size = Math.min(size, 100);
        Page<PmsProduct> result = productService.searchAdmin(keyword, categoryId, status, page, size);
        return Result.ok(PageResult.of(result.getTotal(), result.getCurrent(), result.getSize(), result.getRecords()));
    }

    @PostMapping
    @CacheEvict(value = {"category", "product", "hotProducts"}, allEntries = true)
    public Result<?> create(@RequestBody PmsProduct product) {
        productService.save(product);
        return Result.ok();
    }

    @PutMapping("/{id}")
    @CacheEvict(value = {"category", "product", "hotProducts"}, allEntries = true)
    public Result<?> update(@PathVariable Long id, @RequestBody PmsProduct product) {
        product.setId(id);
        productService.updateById(product);
        return Result.ok();
    }

    @PutMapping("/{id}/status")
    @CacheEvict(value = {"product", "hotProducts"}, key = "#id")
    public Result<?> toggleStatus(@PathVariable Long id, @RequestBody java.util.Map<String, Integer> body) {
        PmsProduct product = new PmsProduct();
        product.setId(id);
        product.setStatus(body.get("status"));
        productService.updateById(product);
        return Result.ok();
    }

    @GetMapping("/categories")
    public Result<List<PmsCategory>> categories() {
        return Result.ok(categoryService.getCategoryTree());
    }

    @PostMapping("/categories")
    @CacheEvict(value = "category", key = "'tree'")
    public Result<?> createCategory(@RequestBody PmsCategory category) {
        categoryService.save(category);
        return Result.ok();
    }

    @PutMapping("/categories/{id}")
    @CacheEvict(value = "category", key = "'tree'")
    public Result<?> updateCategory(@PathVariable Long id, @RequestBody PmsCategory category) {
        category.setId(id);
        categoryService.updateById(category);
        return Result.ok();
    }

    @DeleteMapping("/categories/{id}")
    @CacheEvict(value = "category", key = "'tree'")
    public Result<?> deleteCategory(@PathVariable Long id) {
        long childCount = categoryService.count(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<PmsCategory>()
                        .eq(PmsCategory::getParentId, id));
        if (childCount > 0) {
            return Result.fail("该分类下存在子分类，请先删除子分类");
        }
        long productCount = productService.count(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<PmsProduct>()
                        .eq(PmsProduct::getCategoryId, id));
        if (productCount > 0) {
            return Result.fail("该分类下存在商品，无法删除");
        }
        categoryService.removeById(id);
        return Result.ok();
    }

    @GetMapping("/{productId}/skus")
    public Result<List<PmsSku>> skus(@PathVariable Long productId) {
        return Result.ok(skuService.getByProductId(productId));
    }

    @PostMapping("/skus")
    public Result<?> createSku(@RequestBody PmsSku sku) {
        skuService.save(sku);
        return Result.ok();
    }

    @PutMapping("/skus/{id}")
    public Result<?> updateSku(@PathVariable Long id, @RequestBody PmsSku sku) {
        sku.setId(id);
        skuService.updateById(sku);
        return Result.ok();
    }
}
