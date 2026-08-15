package com.minimall.modules.search;

import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.minimall.common.Result;
import com.minimall.modules.product.entity.PmsProduct;
import com.minimall.modules.product.service.PmsProductService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Base64;
import java.util.Arrays;
import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/ai")
public class ImageSearchController {

    private final PmsProductService productService;

    @Value("${ai.api-key:demo-key}")
    private String apiKey;

    @Value("${ai.base-url:https://dashscope.aliyuncs.com/compatible-mode/v1}")
    private String baseUrl;

    public ImageSearchController(PmsProductService productService) {
        this.productService = productService;
    }

    @PostMapping("/image-search")
    public Result<List<PmsProduct>> imageSearch(@RequestParam("image") MultipartFile image) {
        if (image.isEmpty()) return Result.fail("请上传图片");

        try {
            // 1. Encode image to base64
            String base64 = Base64.getEncoder().encodeToString(image.getBytes());
            String dataUri = "data:" + image.getContentType() + ";base64," + base64;

            // 2. Build product catalog for RAG
            List<PmsProduct> allProducts = productService.list(
                    new LambdaQueryWrapper<PmsProduct>()
                            .eq(PmsProduct::getStatus, 1)
                            .select(PmsProduct::getId, PmsProduct::getName, PmsProduct::getPrice,
                                    PmsProduct::getSubTitle, PmsProduct::getCategoryId)
                            .last("LIMIT 50"));

            StringBuilder catalog = new StringBuilder();
            for (PmsProduct p : allProducts) {
                catalog.append(String.format("ID:%d %s | ¥%s | %s\n",
                        p.getId(), p.getName(), p.getPrice(),
                        p.getSubTitle() != null ? p.getSubTitle() : ""));
            }

            // 3. Call qwen-vl to understand the image
            JSONArray messages = new JSONArray();
            messages.add(new JSONObject() {{
                set("role", "user");
                set("content", new JSONArray() {{
                    add(new JSONObject() {{
                        set("type", "image_url");
                        set("image_url", new JSONObject() {{
                            set("url", dataUri);
                        }});
                    }});
                    add(new JSONObject() {{
                        set("type", "text");
                        set("text", String.format(
                            "这个图片里是什么商品？请用一句话描述（品牌+品类+特征）。然后从以下商品库中找到最匹配的1-5个商品ID。\n商品库：\n%s\n\n只返回匹配的商品ID列表，格式：ID1,ID2,ID3。找不到就返回空。", catalog));
                    }});
                }});
            }});

            JSONObject body = new JSONObject();
            body.set("model", "qwen-vl-plus");
            body.set("messages", messages);
            body.set("max_tokens", 150);

            HttpResponse resp = HttpRequest.post(baseUrl + "/chat/completions")
                    .header("Authorization", "Bearer " + apiKey)
                    .header("Content-Type", "application/json")
                    .body(body.toString())
                    .timeout(30000)
                    .executeAsync();

            if (resp.getStatus() != 200) {
                log.warn("VL API error: {}", resp.body());
                return Result.ok(List.of());
            }

            String content = JSONUtil.parseObj(resp.body())
                    .getJSONArray("choices").getJSONObject(0)
                    .getJSONObject("message").getStr("content").trim();

            log.info("Image search result: {}", content);

            // 4. Parse IDs and return products
            List<Long> ids = Arrays.stream(content.split("[,\\s]+"))
                    .map(String::trim).filter(s -> s.matches("\\d+"))
                    .map(Long::parseLong).distinct().limit(5).toList();

            if (ids.isEmpty()) return Result.ok(List.of());
            return Result.ok(productService.listByIds(ids));

        } catch (Exception e) {
            log.error("Image search error", e);
            return Result.fail("图片识别失败，请重试");
        }
    }
}
