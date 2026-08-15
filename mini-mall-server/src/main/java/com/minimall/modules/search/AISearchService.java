package com.minimall.modules.search;

import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.minimall.modules.product.entity.PmsProduct;
import com.minimall.modules.product.service.PmsProductService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
public class AISearchService {

    private final PmsProductService productService;

    @Value("${ai.api-key:demo-key}")
    private String apiKey;

    @Value("${ai.model:qwen-plus}")
    private String model;

    @Value("${ai.base-url:https://dashscope.aliyuncs.com/compatible-mode/v1}")
    private String baseUrl;

    public AISearchService(PmsProductService productService) {
        this.productService = productService;
    }

    /**
     * AI semantic search - understands intent, corrects spelling, returns matching products.
     */
    public List<PmsProduct> aiSearch(String query) {
        // 1. Get all active products for the catalog context
        List<PmsProduct> allProducts = productService.list(
                new LambdaQueryWrapper<PmsProduct>()
                        .eq(PmsProduct::getStatus, 1)
                        .select(PmsProduct::getId, PmsProduct::getName, PmsProduct::getCategoryId,
                                PmsProduct::getPrice, PmsProduct::getSubTitle)
                        .last("LIMIT 50"));

        // 2. Build product catalog string for RAG
        String catalog = allProducts.stream()
                .map(p -> String.format("- ID:%d %s | ¥%s | %s", p.getId(), p.getName(), p.getPrice(),
                        p.getSubTitle() != null ? p.getSubTitle() : ""))
                .collect(Collectors.joining("\n"));

        // 3. Call Bailian to understand query and match products
        String prompt = String.format("""
            你是一个电商搜索引擎。根据用户搜索词，从商品库中找到最匹配的商品。

            商品库：
            %s

            用户搜索：%s

            请分析用户意图，找出最匹配的3-8个商品。只返回匹配商品的ID列表，格式：ID1,ID2,ID3。
            如果拼写错误请自动纠正（如"shouji"→"手机"）。如果没有匹配，返回空。
            只返回ID列表，不要其他内容。""", catalog, query);

        try {
            JSONObject body = new JSONObject();
            body.set("model", model);
            body.set("messages", new JSONArray() {{
                add(new JSONObject() {{
                    set("role", "user");
                    set("content", prompt);
                }});
            }});
            body.set("max_tokens", 200);
            body.set("temperature", 0.3);

            HttpResponse resp = HttpRequest.post(baseUrl + "/chat/completions")
                    .header("Authorization", "Bearer " + apiKey)
                    .header("Content-Type", "application/json")
                    .body(body.toString())
                    .timeout(30000)
                    .executeAsync();

            if (resp.getStatus() != 200) {
                log.warn("AI search API error: {}", resp.getStatus());
                return fallbackSearch(query);
            }

            String content = JSONUtil.parseObj(resp.body())
                    .getJSONArray("choices")
                    .getJSONObject(0)
                    .getJSONObject("message")
                    .getStr("content").trim();

            // Parse comma-separated IDs
            List<Long> ids = java.util.Arrays.stream(content.split("[,\\s]+"))
                    .map(String::trim)
                    .filter(s -> s.matches("\\d+"))
                    .map(Long::parseLong)
                    .distinct()
                    .toList();

            if (ids.isEmpty()) return fallbackSearch(query);

            return productService.listByIds(ids);

        } catch (Exception e) {
            log.warn("AI search fallback: {}", e.getMessage());
            return fallbackSearch(query);
        }
    }

    /**
     * Generate search suggestions for autocomplete.
     */
    public List<String> getSuggestions(String partial) {
        try {
            JSONObject body = new JSONObject();
            body.set("model", model);
            body.set("messages", new JSONArray() {{
                add(new JSONObject() {{
                    set("role", "user");
                    set("content", String.format(
                        "用户正在电商搜索框输入，已输入：\"%s\"。请给出3-5个搜索建议（热门商品名/品类），每行一个，只返回建议不要解释。", partial));
                }});
            }});
            body.set("max_tokens", 100);
            body.set("temperature", 0.5);

            HttpResponse resp = HttpRequest.post(baseUrl + "/chat/completions")
                    .header("Authorization", "Bearer " + apiKey)
                    .header("Content-Type", "application/json")
                    .body(body.toString())
                    .timeout(8000)
                    .executeAsync();

            if (resp.getStatus() != 200) return List.of();

            String content = JSONUtil.parseObj(resp.body())
                    .getJSONArray("choices").getJSONObject(0)
                    .getJSONObject("message").getStr("content");

            return java.util.Arrays.stream(content.split("\n"))
                    .map(String::trim)
                    .filter(s -> !s.isEmpty())
                    .map(s -> s.replaceAll("^[\\d\\.\\-•\\s]+", "")) // Strip numbering
                    .distinct()
                    .limit(5)
                    .toList();

        } catch (Exception e) {
            return List.of();
        }
    }

    /**
     * Fallback: plain LIKE search.
     */
    private List<PmsProduct> fallbackSearch(String query) {
        // Pinyin-to-category rough mapping for Chinese fallback
        String q = query.toLowerCase();
        boolean isAudio = q.contains("erji") || q.contains("耳机") || q.contains("耳塞") || q.contains("降噪") || q.contains("headphone");
        boolean isPhone = q.contains("shouji") || q.contains("手机") || q.contains("phone");
        boolean isPC = q.contains("diannao") || q.contains("电脑") || q.contains("笔记本") || q.contains("laptop");
        boolean isMen = q.contains("男") || q.contains("nan") || q.contains("polo") || q.contains("tshirt");
        boolean isWomen = q.contains("女") || q.contains("nv") || q.contains("裙") || q.contains("dress") || q.contains("blouse");
        boolean isSnack = q.contains("零") || q.contains("吃") || q.contains("坚果") || q.contains("巧克力") || q.contains("nut") || q.contains("chip");
        boolean isDrink = q.contains("饮料") || q.contains("喝") || q.contains("茶") || q.contains("咖啡") || q.contains("水") || q.contains("tea") || q.contains("coffee");

        Integer catId = null;
        if (isAudio) catId = 6;
        else if (isPhone) catId = 4;
        else if (isPC) catId = 5;
        else if (isMen) catId = 7;
        else if (isWomen) catId = 8;
        else if (isSnack) catId = 9;
        else if (isDrink) catId = 10;

        var wrapper = new LambdaQueryWrapper<PmsProduct>().eq(PmsProduct::getStatus, 1);
        if (catId != null) {
            wrapper.eq(PmsProduct::getCategoryId, catId);
        }
        wrapper.orderByDesc(PmsProduct::getSales).last("LIMIT 10");
        return productService.list(wrapper);
    }
}
