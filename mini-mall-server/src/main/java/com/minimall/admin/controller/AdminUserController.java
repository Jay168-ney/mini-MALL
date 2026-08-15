package com.minimall.admin.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.minimall.common.PageResult;
import com.minimall.common.Result;
import com.minimall.modules.user.entity.UmsUser;
import com.minimall.modules.user.service.UmsUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/users")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminUserController {

    private final UmsUserService userService;

    @GetMapping
    public Result<PageResult<UmsUser>> list(@RequestParam(defaultValue = "1") int page,
                                            @RequestParam(defaultValue = "10") int size) {
        size = Math.min(size, 100);
        Page<UmsUser> result = userService.page(new Page<>(page, size),
                new LambdaQueryWrapper<UmsUser>()
                        .select(UmsUser::getId, UmsUser::getUsername, UmsUser::getNickname,
                                UmsUser::getPhone, UmsUser::getEmail, UmsUser::getRole,
                                UmsUser::getStatus, UmsUser::getCreateTime)
                        .orderByDesc(UmsUser::getCreateTime));
        return Result.ok(PageResult.of(result.getTotal(), result.getCurrent(), result.getSize(), result.getRecords()));
    }

    @PutMapping("/{id}/status")
    public Result<?> updateStatus(@PathVariable Long id, @RequestBody java.util.Map<String, Integer> body) {
        Integer status = body.get("status");
        if (status == null || (status != 0 && status != 1)) {
            return Result.fail("status 必须为 0（禁用）或 1（启用）");
        }
        UmsUser user = userService.getById(id);
        if (user == null) {
            return Result.fail("用户不存在");
        }
        if (user.getRole() != null && "ADMIN".equals(user.getRole())) {
            return Result.fail("不能禁用管理员账号");
        }
        UmsUser update = new UmsUser();
        update.setId(id);
        update.setStatus(status);
        userService.updateById(update);
        return Result.ok();
    }
}
