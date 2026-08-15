package com.minimall.admin.controller;

import com.minimall.common.Result;
import com.minimall.modules.seckill.entity.SmsSeckillProduct;
import com.minimall.modules.seckill.entity.SmsSeckillSession;
import com.minimall.modules.seckill.mapper.SmsSeckillProductMapper;
import com.minimall.modules.seckill.mapper.SmsSeckillSessionMapper;
import com.minimall.modules.seckill.service.SeckillService;
import com.minimall.modules.seckill.vo.SeckillProductVO;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/seckill")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminSeckillController {

    private final SmsSeckillSessionMapper sessionMapper;
    private final SmsSeckillProductMapper seckillProductMapper;
    private final SeckillService seckillService;

    @GetMapping("/sessions")
    public Result<List<SmsSeckillSession>> sessions() {
        return Result.ok(sessionMapper.selectList(null));
    }

    @PostMapping("/sessions")
    public Result<?> createSession(@RequestBody SmsSeckillSession session) {
        sessionMapper.insert(session);
        return Result.ok();
    }

    @PutMapping("/sessions/{id}")
    public Result<?> updateSession(@PathVariable Long id, @RequestBody SmsSeckillSession session) {
        session.setId(id);
        sessionMapper.updateById(session);
        return Result.ok();
    }

    @GetMapping("/sessions/{sessionId}/products")
    public Result<List<SeckillProductVO>> products(@PathVariable Long sessionId) {
        return Result.ok(seckillService.getSessionProducts(sessionId));
    }

    @PostMapping("/products")
    public Result<?> createProduct(@RequestBody SmsSeckillProduct product) {
        seckillProductMapper.insert(product);
        return Result.ok();
    }

    @PutMapping("/products/{id}")
    public Result<?> updateProduct(@PathVariable Long id, @RequestBody SmsSeckillProduct product) {
        product.setId(id);
        seckillProductMapper.updateById(product);
        return Result.ok();
    }

    @DeleteMapping("/products/{id}")
    public Result<?> deleteProduct(@PathVariable Long id) {
        seckillProductMapper.deleteById(id);
        return Result.ok();
    }

    @DeleteMapping("/sessions/{id}")
    public Result<?> deleteSession(@PathVariable Long id) {
        sessionMapper.deleteById(id);
        return Result.ok();
    }

    @PostMapping("/sessions/{sessionId}/prewarm")
    public Result<?> preWarm(@PathVariable Long sessionId) {
        seckillService.preWarmStock(sessionId);
        return Result.ok();
    }
}
