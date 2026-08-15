package com.minimall.modules.search;

import com.minimall.common.Result;
import com.minimall.modules.product.entity.PmsProduct;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
public class AISearchController {

    private final AISearchService aiSearchService;

    @GetMapping("/search")
    public Result<List<PmsProduct>> aiSearch(@RequestParam String q) {
        if (q == null || q.trim().isEmpty()) {
            return Result.ok(List.of());
        }
        return Result.ok(aiSearchService.aiSearch(q.trim()));
    }

    @GetMapping("/suggestions")
    public Result<List<String>> suggestions(@RequestParam String q) {
        if (q == null || q.trim().isEmpty() || q.trim().length() < 2) {
            return Result.ok(List.of());
        }
        return Result.ok(aiSearchService.getSuggestions(q.trim()));
    }
}
