package com.minimall.modules.product.controller;

import com.minimall.common.Result;
import com.minimall.modules.product.entity.PmsCategory;
import com.minimall.modules.product.service.PmsCategoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/categories")
@RequiredArgsConstructor
public class CategoryController {

    private final PmsCategoryService categoryService;

    @GetMapping("/tree")
    public Result<List<PmsCategory>> getTree() {
        return Result.ok(categoryService.getCategoryTree());
    }
}
