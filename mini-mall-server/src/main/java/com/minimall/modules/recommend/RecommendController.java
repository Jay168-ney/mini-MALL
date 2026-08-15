package com.minimall.modules.recommend;

import com.minimall.common.Result;
import com.minimall.modules.product.entity.PmsProduct;
import com.minimall.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
public class RecommendController {

    private final AIRecommendService recommendService;

    @GetMapping("/recommend")
    public Result<List<PmsProduct>> recommend(@AuthenticationPrincipal UserPrincipal user) {
        return Result.ok(recommendService.recommend(user.getUserId()));
    }

    @GetMapping("/recommend/guest")
    public Result<List<PmsProduct>> guestRecommend() {
        return Result.ok(recommendService.recommend(null));
    }
}
