package com.minimall.modules.recommend;

import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.minimall.modules.order.entity.OmsOrder;
import com.minimall.modules.order.entity.OmsOrderItem;
import com.minimall.modules.order.mapper.OmsOrderItemMapper;
import com.minimall.modules.order.mapper.OmsOrderMapper;
import com.minimall.modules.product.entity.PmsProduct;
import com.minimall.modules.product.service.PmsProductService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
public class AIRecommendService {

    private final PmsProductService productService;
    private final OmsOrderMapper orderMapper;
    private final OmsOrderItemMapper orderItemMapper;

    @Value("${ai.api-key:demo-key}")
    private String apiKey;

    @Value("${ai.model:qwen-plus}")
    private String model;

    @Value("${ai.base-url:https://dashscope.aliyuncs.com/compatible-mode/v1}")
    private String baseUrl;

    public AIRecommendService(PmsProductService productService, OmsOrderMapper orderMapper,
                              OmsOrderItemMapper orderItemMapper) {
        this.productService = productService;
        this.orderMapper = orderMapper;
        this.orderItemMapper = orderItemMapper;
    }

    /**
     * AI personalized recommendations based on user's purchase history.
     */
    public List<PmsProduct> recommend(Long userId) {
        // 1. Get user's purchased products
        Set<String> boughtNames = new HashSet<>();
        List<OmsOrder> orders = orderMapper.selectList(
                new LambdaQueryWrapper<OmsOrder>()
                        .eq(OmsOrder::getUserId, userId)
                        .in(OmsOrder::getStatus, 1, 2, 3)
                        .orderByDesc(OmsOrder::getCreateTime)
                        .last("LIMIT 5"));

        for (OmsOrder order : orders) {
            List<OmsOrderItem> items = orderItemMapper.selectList(
                    new LambdaQueryWrapper<OmsOrderItem>().eq(OmsOrderItem::getOrderId, order.getId()));
            items.forEach(i -> boughtNames.add(i.getProductName()));
        }

        // 2. Get catalog
        List<PmsProduct> allProducts = productService.list(
                new LambdaQueryWrapper<PmsProduct>()
                        .eq(PmsProduct::getStatus, 1)
                        .select(PmsProduct::getId, PmsProduct::getName, PmsProduct::getCategoryId,
                                PmsProduct::getPrice, PmsProduct::getSales)
                        .last("LIMIT 40"));

        String catalog = allProducts.stream()
                .map(p -> String.format("ID:%d %s | ¥%s | 销量%d", p.getId(), p.getName(), p.getPrice(), p.getSales()))
                .collect(Collectors.joining("\n"));

        // 3. Call AI
        String boughtStr = boughtNames.isEmpty() ? "新用户，无购买记录" : String.join("、", boughtNames);
        String prompt = String.format("""
            你是电商推荐引擎。根据用户购买历史，从商品库推荐5个可能感兴趣的商品。

            商品库：
            %s

            用户已购：%s

            推荐规则：
            - 优先推荐与已购商品品类相关但不同的商品（买了手机的推荐耳机、充电器）
            - 新用户推荐热卖商品
            - 只返回商品ID列表，格式：ID1,ID2,ID3,ID4,ID5""", catalog, boughtStr);

        try {
            JSONObject body = new JSONObject();
            body.set("model", model);
            body.set("messages", new JSONArray() {{
                add(new JSONObject() {{
                    set("role", "user"); set("content", prompt);
                }});
            }});
            body.set("max_tokens", 100);
            body.set("temperature", 0.7);

            HttpResponse resp = HttpRequest.post(baseUrl + "/chat/completions")
                    .header("Authorization", "Bearer " + apiKey)
                    .header("Content-Type", "application/json")
                    .body(body.toString())
                    .timeout(15000)
                    .executeAsync();

            if (resp.getStatus() != 200) return fallbackRecommend();

            String content = JSONUtil.parseObj(resp.body())
                    .getJSONArray("choices").getJSONObject(0)
                    .getJSONObject("message").getStr("content").trim();

            List<Long> ids = Arrays.stream(content.split("[,\\s]+"))
                    .map(String::trim).filter(s -> s.matches("\\d+"))
                    .map(Long::parseLong).distinct().toList();

            if (ids.isEmpty()) return fallbackRecommend();
            return productService.listByIds(ids);

        } catch (Exception e) {
            log.warn("AI recommend fallback: {}", e.getMessage());
            return fallbackRecommend();
        }
    }

    private List<PmsProduct> fallbackRecommend() {
        return productService.list(new LambdaQueryWrapper<PmsProduct>()
                .eq(PmsProduct::getStatus, 1)
                .orderByDesc(PmsProduct::getSales)
                .last("LIMIT 6"));
    }
}
