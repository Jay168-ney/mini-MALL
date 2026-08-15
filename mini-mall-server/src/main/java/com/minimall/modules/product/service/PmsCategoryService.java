package com.minimall.modules.product.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.minimall.modules.product.entity.PmsCategory;
import com.minimall.modules.product.mapper.PmsCategoryMapper;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class PmsCategoryService extends ServiceImpl<PmsCategoryMapper, PmsCategory> {

    @Cacheable(value = "category", key = "'tree'")
    public List<PmsCategory> getCategoryTree() {
        List<PmsCategory> all = list(new LambdaQueryWrapper<PmsCategory>()
                .eq(PmsCategory::getStatus, 1)
                .orderByAsc(PmsCategory::getSort));
        Map<Long, List<PmsCategory>> childrenMap = all.stream()
                .filter(c -> c.getParentId() != 0)
                .collect(Collectors.groupingBy(PmsCategory::getParentId));
        List<PmsCategory> roots = all.stream()
                .filter(c -> c.getParentId() == 0)
                .toList();

        roots.forEach(root -> buildChildren(root, childrenMap));
        return roots;
    }

    private void buildChildren(PmsCategory parent, Map<Long, List<PmsCategory>> childrenMap) {
        List<PmsCategory> children = childrenMap.getOrDefault(parent.getId(), new ArrayList<>());
        parent.setChildren(children);
        children.forEach(child -> buildChildren(child, childrenMap));
    }

    /**
     * Returns the given category id plus all of its descendant ids. Used so a search
     * on a parent category ("全部" tab) also matches products attached to children.
     */
    public List<Long> expandCategoryIds(Long categoryId) {
        List<PmsCategory> all = list(new LambdaQueryWrapper<PmsCategory>()
                .eq(PmsCategory::getStatus, 1));
        Map<Long, List<PmsCategory>> childrenMap = all.stream()
                .filter(c -> c.getParentId() != 0)
                .collect(Collectors.groupingBy(PmsCategory::getParentId));
        List<Long> ids = new ArrayList<>();
        collectSubtree(categoryId, childrenMap, ids);
        return ids;
    }

    private void collectSubtree(Long categoryId, Map<Long, List<PmsCategory>> childrenMap, List<Long> out) {
        out.add(categoryId);
        for (PmsCategory child : childrenMap.getOrDefault(categoryId, new ArrayList<>())) {
            collectSubtree(child.getId(), childrenMap, out);
        }
    }

    @CacheEvict(value = "category", key = "'tree'")
    public void clearCache() {
    }
}
