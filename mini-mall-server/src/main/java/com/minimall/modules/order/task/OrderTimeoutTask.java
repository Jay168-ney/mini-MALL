package com.minimall.modules.order.task;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.minimall.modules.coupon.entity.SmsCoupon;
import com.minimall.modules.coupon.entity.SmsUserCoupon;
import com.minimall.modules.coupon.service.SmsCouponService;
import com.minimall.modules.coupon.service.SmsUserCouponService;
import com.minimall.modules.order.entity.OmsOrder;
import com.minimall.modules.order.entity.OmsOrderItem;
import com.minimall.modules.order.mapper.OmsOrderItemMapper;
import com.minimall.modules.order.mapper.OmsOrderMapper;
import com.minimall.modules.product.entity.PmsProduct;
import com.minimall.modules.product.entity.PmsSku;
import com.minimall.modules.product.service.PmsProductService;
import com.minimall.modules.product.service.PmsSkuService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 定时任务：自动取消超时未支付订单（30分钟）
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OrderTimeoutTask {

    private final OmsOrderMapper orderMapper;
    private final OmsOrderItemMapper orderItemMapper;
    private final PmsProductService productService;
    private final PmsSkuService skuService;
    private final SmsUserCouponService userCouponService;
    private final SmsCouponService couponService;

    private static final int TIMEOUT_MINUTES = 30;

    /**
     * 每 60 秒扫描一次超时未支付订单
     */
    @Scheduled(fixedDelay = 60_000)
    @Transactional
    public void cancelTimeoutOrders() {
        LocalDateTime deadline = LocalDateTime.now().minusMinutes(TIMEOUT_MINUTES);

        List<OmsOrder> timeoutOrders = orderMapper.selectList(
                new LambdaQueryWrapper<OmsOrder>()
                        .eq(OmsOrder::getStatus, 0)
                        .lt(OmsOrder::getCreateTime, deadline));

        if (timeoutOrders.isEmpty()) {
            return;
        }

        for (OmsOrder order : timeoutOrders) {
            cancelOrder(order);
        }

        log.info("Auto-cancelled {} timeout orders (created before {})", timeoutOrders.size(), deadline);
    }

    private void cancelOrder(OmsOrder order) {
        // Conditional update: only cancel if still unpaid (status=0). If a manual
        // cancel/pay won the race, skip — otherwise stock/coupon would be restored twice.
        int updated = orderMapper.update(null,
                new LambdaUpdateWrapper<OmsOrder>()
                        .eq(OmsOrder::getId, order.getId())
                        .eq(OmsOrder::getStatus, 0)
                        .set(OmsOrder::getStatus, -1));
        if (updated == 0) {
            return;
        }

        // 归还库存
        List<OmsOrderItem> items = orderItemMapper.selectList(
                new LambdaQueryWrapper<OmsOrderItem>().eq(OmsOrderItem::getOrderId, order.getId()));
        for (OmsOrderItem item : items) {
            productService.update(null,
                    new LambdaUpdateWrapper<PmsProduct>()
                            .eq(PmsProduct::getId, item.getProductId())
                            .setSql("stock = stock + " + item.getQuantity()));
            // Also restore SKU stock
            if (item.getSkuId() != null) {
                skuService.update(null,
                        new LambdaUpdateWrapper<PmsSku>()
                                .eq(PmsSku::getId, item.getSkuId())
                                .setSql("stock = stock + " + item.getQuantity()));
            }
        }
        productService.clearCaches(); // stock restored -> evict cached product/hot lists

        // 归还优惠券（精确到订单使用的那张券；旧订单无 user_coupon_id 时回退按模板查找）
        if (order.getCouponId() != null) {
            LambdaQueryWrapper<SmsUserCoupon> wrapper = new LambdaQueryWrapper<SmsUserCoupon>()
                    .eq(SmsUserCoupon::getUserId, order.getUserId())
                    .eq(SmsUserCoupon::getCouponId, order.getCouponId())
                    .eq(SmsUserCoupon::getStatus, 1);
            if (order.getUserCouponId() != null) {
                wrapper.eq(SmsUserCoupon::getId, order.getUserCouponId());
            }
            SmsUserCoupon uc = userCouponService.list(wrapper.last("LIMIT 1")).stream()
                    .findFirst().orElse(null);
            if (uc != null) {
                // Conditional update: updateById would skip the null used_time, leaving
                // a stale timestamp on the restored coupon.
                userCouponService.update(new LambdaUpdateWrapper<SmsUserCoupon>()
                        .eq(SmsUserCoupon::getId, uc.getId())
                        .set(SmsUserCoupon::getStatus, 0)
                        .set(SmsUserCoupon::getUsedTime, null));
                // 同步回退模板使用数（与手动取消路径一致，避免 used_count 虚高）
                couponService.update(null, new LambdaUpdateWrapper<SmsCoupon>()
                        .eq(SmsCoupon::getId, order.getCouponId())
                        .setSql("used_count = GREATEST(COALESCE(used_count, 0) - 1, 0)"));
            }
        }

        log.debug("Timeout order {} auto-cancelled, stock+sku+coupon restored", order.getOrderNo());
    }
}
