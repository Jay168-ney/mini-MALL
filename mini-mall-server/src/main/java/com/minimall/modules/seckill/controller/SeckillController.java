package com.minimall.modules.seckill.controller;

import com.minimall.common.Result;
import com.minimall.common.exception.BusinessException;
import com.minimall.modules.seckill.entity.SmsSeckillSession;
import com.minimall.modules.seckill.service.SeckillService;
import com.minimall.modules.seckill.vo.SeckillProductVO;
import com.minimall.modules.seckill.vo.SeckillResultVO;
import com.minimall.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/seckill")
@RequiredArgsConstructor
public class SeckillController {

    private final SeckillService seckillService;

    @GetMapping("/sessions")
    public Result<List<SmsSeckillSession>> sessions() {
        return Result.ok(seckillService.getActiveSessions());
    }

    @GetMapping("/sessions/{sessionId}/products")
    public Result<List<SeckillProductVO>> products(@PathVariable Long sessionId) {
        return Result.ok(seckillService.getSessionProducts(sessionId));
    }

    @PostMapping("/execute")
    public Result<SeckillResultVO> execute(
            @org.springframework.security.core.annotation.AuthenticationPrincipal UserPrincipal user,
            @RequestBody Map<String, Object> body) {
        Long seckillProductId = body.get("seckillProductId") instanceof Number n ? n.longValue() : null;
        if (seckillProductId == null) {
            throw new BusinessException(400, "参数不合法");
        }
        SeckillResultVO result = seckillService.executeSeckill(user.getUserId(), seckillProductId);
        return Result.ok(result);
    }
}
