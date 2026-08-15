package com.minimall.chat;

import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.minimall.modules.order.entity.OmsOrder;
import com.minimall.modules.order.mapper.OmsOrderMapper;
import com.minimall.modules.product.entity.PmsProduct;
import com.minimall.modules.product.service.PmsProductService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

@Slf4j
@Service
public class ChatService {

    private final PmsProductService productService;
    private final OmsOrderMapper orderMapper;

    @Value("${ai.api-key:demo-key}")
    private String apiKey;

    @Value("${ai.model:qwen-plus}")
    private String model;

    @Value("${ai.base-url:https://dashscope.aliyuncs.com/compatible-mode/v1}")
    private String baseUrl;

    // Per-user conversation history
    private final ConcurrentHashMap<Long, JSONArray> history = new ConcurrentHashMap<>();

    public ChatService(PmsProductService productService, OmsOrderMapper orderMapper) {
        this.productService = productService;
        this.orderMapper = orderMapper;
    }

    private static final String SYSTEM_PROMPT = """
        你是 Mini Mall 电商平台的智能客服"小M"。

        商城背景：
        - 全品类电商，主营手机数码、电脑办公、耳机音箱、男装女装、零食饮料
        - 商品价格从几十元到两万元不等
        - 支持：浏览商品、购物车、下单、优惠券、限时秒杀、订单评价
        - 支付方式：微信支付、支付宝

        回复规则：
        - 用中文回复，热情友好，自称"小M"
        - 每条回复控制在80字以内
        - 涉及订单时引导用户提供订单号
        - 推荐商品时提及具体商品名和价格
        - 不要说你是一个AI或语言模型
        - 语气自然，像真人客服
        """;

    public void chat(Long userId, String username, String message, Consumer<String> onChunk) {
        String context = buildContext(userId, message);

        JSONArray messages = history.computeIfAbsent(userId, k -> new JSONArray());

        // Ensure system prompt at index 0
        if (messages.isEmpty() || !"system".equals(messages.getJSONObject(0).getStr("role"))) {
            JSONObject sys = new JSONObject();
            sys.set("role", "system");
            sys.set("content", SYSTEM_PROMPT);
            messages.add(0, sys);
        }

        // Add user message
        JSONObject userMsg = new JSONObject();
        userMsg.set("role", "user");
        userMsg.set("content", context.isEmpty() ? message : message + "\n\n[用户数据：\n" + context + "]");
        messages.add(userMsg);

        // Keep history from growing too large
        while (messages.size() > 20) {
            messages.remove(messages.size() - 2); // Remove old messages, keep system at 0
        }

        // Build request body (OpenAI-compatible = Bailian format)
        JSONObject body = new JSONObject();
        body.set("model", model);
        body.set("messages", messages);
        body.set("max_tokens", 600);
        body.set("temperature", 0.7);
        body.set("stream", true);

        StringBuilder fullResponse = new StringBuilder();

        try {
            HttpResponse resp = HttpRequest.post(baseUrl + "/chat/completions")
                    .header("Authorization", "Bearer " + apiKey)
                    .header("Content-Type", "application/json")
                    .body(body.toString())
                    .timeout(30000)
                    .executeAsync();

            if (resp.getStatus() != 200) {
                String err = resp.body();
                log.error("Bailian API error: status={}, body={}", resp.getStatus(),
                        err != null ? err.substring(0, Math.min(err.length(), 200)) : "null");
                // Fall through to fallback
                throw new RuntimeException("API returned " + resp.getStatus());
            }

            // Parse SSE stream
            String responseBody = resp.body();
            if (responseBody != null) {
                for (String line : responseBody.split("\n")) {
                    line = line.trim();
                    if (!line.startsWith("data: ")) continue;
                    String data = line.substring(6).trim();
                    if ("[DONE]".equals(data)) break;

                    try {
                        JSONObject chunk = JSONUtil.parseObj(data);
                        JSONArray choices = chunk.getJSONArray("choices");
                        if (choices != null && !choices.isEmpty()) {
                            JSONObject choice = choices.getJSONObject(0);
                            JSONObject delta = choice.getJSONObject("delta");
                            if (delta != null) {
                                String text = delta.getStr("content");
                                if (text != null && !text.isEmpty()) {
                                    fullResponse.append(text);
                                    onChunk.accept(text);
                                }
                            }
                        }
                    } catch (Exception ignored) {
                        // Skip unparseable chunks
                    }
                }
            }
        } catch (Exception e) {
            log.warn("AI API unavailable, using fallback: {}", e.getMessage());
            String fallback = getFallbackResponse(message);
            fullResponse.append(fallback);
            onChunk.accept(fallback);
        }

        // Store assistant response
        if (fullResponse.length() > 0) {
            JSONObject assistantMsg = new JSONObject();
            assistantMsg.set("role", "assistant");
            assistantMsg.set("content", fullResponse.toString());
            messages.add(assistantMsg);
        }
    }

    private String buildContext(Long userId, String message) {
        StringBuilder ctx = new StringBuilder();

        if (message.contains("订单") || message.contains("物流") || message.contains("发货")
                || message.contains("退款") || message.contains("支付")) {
            List<OmsOrder> orders = orderMapper.selectList(
                    new LambdaQueryWrapper<OmsOrder>()
                            .eq(OmsOrder::getUserId, userId)
                            .orderByDesc(OmsOrder::getCreateTime)
                            .last("LIMIT 5"));
            if (!orders.isEmpty()) {
                ctx.append("用户最近订单：\n");
                for (OmsOrder o : orders) {
                    String s = switch (o.getStatus()) {
                        case -1 -> "已取消"; case 0 -> "待付款"; case 1 -> "已付款";
                        case 2 -> "已发货"; case 3 -> "已完成"; default -> "未知";
                    };
                    ctx.append(String.format("- %s | ¥%s | %s | %s\n",
                            o.getOrderNo(), o.getPayAmount(), s, o.getCreateTime()));
                }
            }
        }

        if (message.contains("商品") || message.contains("推荐") || message.contains("买")
                || message.contains("手机") || message.contains("耳机") || message.contains("电脑")
                || message.contains("衣服") || message.contains("零食") || message.contains("饮料")) {
            List<PmsProduct> products = productService.list(
                    new LambdaQueryWrapper<PmsProduct>()
                            .eq(PmsProduct::getStatus, 1)
                            .orderByDesc(PmsProduct::getSales)
                            .last("LIMIT 5"));
            if (!products.isEmpty()) {
                ctx.append("商城热卖商品：\n");
                for (PmsProduct p : products) {
                    ctx.append(String.format("- %s | ¥%s | 销量%d\n", p.getName(), p.getPrice(), p.getSales()));
                }
            }
        }

        return ctx.toString();
    }

    private String getFallbackResponse(String message) {
        if (message.contains("你好") || message.contains("在吗") || message.contains("hi")) {
            return "您好！我是客服小M 😊 有什么可以帮您的？\n\n您可以问我：商品推荐、订单查询、优惠活动、支付方式等。";
        }
        if (message.contains("订单")) {
            return "关于订单问题，您可以在「我的订单」查看详情。如需退换货，请告诉我订单号，我帮您处理。";
        }
        if (message.contains("商品") || message.contains("推荐")) {
            return "我们商城有手机数码、电脑办公、男装女装、零食饮料等品类。首页有热卖推荐，搜索也能找到心仪商品哦～";
        }
        if (message.contains("优惠") || message.contains("秒杀")) {
            return "目前有「限时秒杀」和「领券中心」活动。秒杀价超低，优惠券满100减20、满500减50，快去领吧！";
        }
        if (message.contains("支付") || message.contains("付款")) {
            return "我们支持微信支付和支付宝。下单后在订单详情点击「付款」即可完成支付。";
        }
        if (message.contains("退货") || message.contains("退款")) {
            return "如需退换货，请在「我的订单」中取消未付款订单。已付款订单请联系人工客服处理哦。";
        }
        return "收到！我是客服小M。您可以咨询商品、订单、优惠等问题，直接告诉我就行～";
    }
}
