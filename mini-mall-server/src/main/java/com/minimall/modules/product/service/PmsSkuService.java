package com.minimall.modules.product.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.minimall.modules.product.entity.PmsSku;
import com.minimall.modules.product.mapper.PmsSkuMapper;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class PmsSkuService extends ServiceImpl<PmsSkuMapper, PmsSku> {

    public List<PmsSku> getByProductId(Long productId) {
        return list(new LambdaQueryWrapper<PmsSku>()
                .eq(PmsSku::getProductId, productId)
                .eq(PmsSku::getStatus, 1));
    }
}
