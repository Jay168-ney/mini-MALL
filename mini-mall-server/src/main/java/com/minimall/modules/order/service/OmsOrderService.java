package com.minimall.modules.order.service;

import cn.hutool.core.lang.Snowflake;
import cn.hutool.core.util.IdUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.minimall.common.ErrorCode;
import com.minimall.common.exception.BusinessException;
import com.minimall.modules.cart.entity.OmsCartItem;
import com.minimall.modules.cart.service.OmsCartService;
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
import com.minimall.modules.seckill.service.SeckillService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationContext;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class OmsOrderService extends ServiceImpl<OmsOrderMapper, OmsOrder> {

    private final OmsOrderItemMapper orderItemMapper;
    private final OmsCartService cartService;
    private final PmsProductService productService;
    private final PmsSkuService skuService;
    private final SmsUserCouponService userCouponService;
    private final SmsCouponService couponService;
    private final SeckillService seckillService;
    private final ApplicationContext applicationContext;

    private final Snowflake snowflake = IdUtil.getSnowflake(1, 1);

    @Transactional
    public OmsOrder checkout(Long userId, Map<String, Object> receiverInfo, Long userCouponId) {
        return checkout(userId, receiverInfo, userCouponId, null);
    }

    /**
     * checkout with an optional explicit item payload (buy-now direct checkout).
     * When {@code itemsPayload} is present the order is built from it directly and the
     * cart is left untouched; otherwise the user's checked cart items are used.
     */
    @Transactional
    public OmsOrder checkout(Long userId, Map<String, Object> receiverInfo, Long userCouponId,
                             List<Map<String, Object>> itemsPayload) {
        List<OmsCartItem> cartItems;
        if (itemsPayload != null && !itemsPayload.isEmpty()) {
            cartItems = itemsPayload.stream().map(m -> {
                OmsCartItem ci = new OmsCartItem();
                if (m.get("id") != null) ci.setId(((Number) m.get("id")).longValue());
                ci.setProductId(((Number) m.get("productId")).longValue());
                if (m.get("skuId") != null) ci.setSkuId(((Number) m.get("skuId")).longValue());
                ci.setQuantity(((Number) m.get("quantity")).intValue());
                return ci;
            }).collect(Collectors.toList());
        } else {
            cartItems = cartService.getCheckedItems(userId);
        }
        if (cartItems.isEmpty()) {
            throw new BusinessException(400, "购物车中没有选中商品");
        }

        // Batch-fetch products and SKUs (fixes N+1)
        List<Long> productIds = cartItems.stream().map(OmsCartItem::getProductId).distinct().toList();
        List<Long> skuIds = cartItems.stream().map(OmsCartItem::getSkuId).filter(Objects::nonNull).distinct().toList();
        Map<Long, PmsProduct> productMap = productService.listByIds(productIds).stream()
                .collect(Collectors.toMap(PmsProduct::getId, p -> p));
        Map<Long, PmsSku> skuMap = skuIds.isEmpty() ? Map.of()
                : skuService.listByIds(skuIds).stream().collect(Collectors.toMap(PmsSku::getId, s -> s));

        // Validate products
        for (OmsCartItem ci : cartItems) {
            if (ci.getQuantity() < 1) {
                throw new BusinessException(400, "购买数量无效");
            }
            PmsProduct product = productMap.get(ci.getProductId());
            if (product == null || product.getStatus() == 0) {
                throw new BusinessException(ErrorCode.PRODUCT_OFF_SHELF);
            }
            if (ci.getSkuId() != null) {
                PmsSku sku = skuMap.get(ci.getSkuId());
                if (sku == null || sku.getStock() < ci.getQuantity()) {
                    throw new BusinessException(ErrorCode.STOCK_NOT_ENOUGH);
                }
            } else if (product.getStock() < ci.getQuantity()) {
                throw new BusinessException(ErrorCode.STOCK_NOT_ENOUGH);
            }
        }

        // Build order items (single pass)
        BigDecimal totalAmount = BigDecimal.ZERO;
        List<OmsOrderItem> orderItems = new ArrayList<>();
        for (OmsCartItem ci : cartItems) {
            PmsProduct product = productMap.get(ci.getProductId());
            BigDecimal price = product.getPrice();
            if (ci.getSkuId() != null) {
                PmsSku sku = skuMap.get(ci.getSkuId());
                if (sku != null) price = sku.getPrice();
            }
            OmsOrderItem item = new OmsOrderItem();
            item.setProductId(product.getId());
            item.setSkuId(ci.getSkuId());
            item.setProductName(product.getName());
            item.setProductImage(product.getMainImage());
            item.setPrice(price);
            item.setQuantity(ci.getQuantity());
            item.setTotalAmount(price.multiply(BigDecimal.valueOf(ci.getQuantity())));
            totalAmount = totalAmount.add(item.getTotalAmount());
            orderItems.add(item);
        }

        // Apply coupon
        BigDecimal discountAmount = BigDecimal.ZERO;
        SmsUserCoupon usedUc = null;
        if (userCouponId != null) {
            usedUc = userCouponService.getById(userCouponId);
            if (usedUc == null || !usedUc.getUserId().equals(userId) || usedUc.getStatus() != 0) {
                throw new BusinessException(ErrorCode.COUPON_NOT_FOUND);
            }
            SmsCoupon coupon = couponService.getById(usedUc.getCouponId());
            if (coupon == null || coupon.getStatus() == 0) {
                throw new BusinessException(ErrorCode.COUPON_NOT_FOUND);
            }
            if (LocalDateTime.now().isAfter(coupon.getEndTime())) {
                throw new BusinessException(ErrorCode.COUPON_EXPIRED);
            }
            if (totalAmount.compareTo(coupon.getMinAmount()) < 0) {
                throw new BusinessException(ErrorCode.COUPON_MIN_AMOUNT);
            }
            if (coupon.getType() == 1) {
                discountAmount = coupon.getValue();
            } else {
                // type=2 discount: value=0.9 means 10% off, pay 90%
                BigDecimal rate = coupon.getValue();
                if (rate.compareTo(BigDecimal.ZERO) <= 0 || rate.compareTo(BigDecimal.ONE) >= 0) {
                    throw new BusinessException(500, "折扣券值无效");
                }
                discountAmount = totalAmount.multiply(BigDecimal.ONE.subtract(rate));
            }
            if (discountAmount.compareTo(totalAmount) > 0) {
                discountAmount = totalAmount;
            }
            // Atomic update: only mark used if still status=0
            LambdaUpdateWrapper<SmsUserCoupon> couponUpdate = new LambdaUpdateWrapper<>();
            couponUpdate.eq(SmsUserCoupon::getId, usedUc.getId())
                        .eq(SmsUserCoupon::getStatus, 0)
                        .set(SmsUserCoupon::getStatus, 1)
                        .set(SmsUserCoupon::getUsedTime, LocalDateTime.now());
            if (!userCouponService.update(couponUpdate)) {
                throw new BusinessException(ErrorCode.COUPON_ALREADY_RECEIVED);
            }
            // Track usage on the coupon template (atomic increment)
            couponService.update(null, new LambdaUpdateWrapper<SmsCoupon>()
                    .eq(SmsCoupon::getId, coupon.getId())
                    .setSql("used_count = COALESCE(used_count, 0) + 1"));
        }

        // Validate receiver info (receiverInfo may be null or missing keys)
        String receiverName = receiverInfo == null ? null : (String) receiverInfo.get("name");
        String receiverPhone = receiverInfo == null ? null : (String) receiverInfo.get("phone");
        String receiverAddress = receiverInfo == null ? null : (String) receiverInfo.get("address");
        if (!StringUtils.hasText(receiverName) || !StringUtils.hasText(receiverPhone)
                || !StringUtils.hasText(receiverAddress)) {
            throw new BusinessException(400, "收货信息不完整");
        }

        // Create order
        OmsOrder order = new OmsOrder();
        order.setOrderNo(snowflake.nextIdStr());
        order.setUserId(userId);
        order.setStatus(0);
        order.setReceiverName(receiverName);
        order.setReceiverPhone(receiverPhone);
        order.setReceiverAddress(receiverAddress);
        order.setTotalAmount(totalAmount);
        order.setDiscountAmount(discountAmount);
        order.setPayAmount(totalAmount.subtract(discountAmount));
        order.setCouponId(usedUc != null ? usedUc.getCouponId() : null);
        // Record the exact user-coupon row consumed so a later cancel/refund restores
        // that row, not a sibling copy of the same template.
        order.setUserCouponId(usedUc != null ? usedUc.getId() : null);
        save(order);

        // Save order items
        for (OmsOrderItem item : orderItems) {
            item.setOrderId(order.getId());
            orderItemMapper.insert(item);
        }

        // Deduct stock (atomic UPDATE WHERE stock >= quantity)
        for (OmsCartItem ci : cartItems) {
            deductStock(ci.getProductId(), ci.getQuantity());
            if (ci.getSkuId() != null) {
                deductSkuStock(ci.getSkuId(), ci.getQuantity());
            }
        }
        productService.clearCaches(); // stock changed -> evict cached product/hot lists

        // Clear cart items that came from the cart (buy-now payload items have no id).
        // Removal is user-scoped so a crafted payload can't delete another user's rows.
        List<Long> cartItemIds = cartItems.stream()
                .map(OmsCartItem::getId).filter(Objects::nonNull).distinct().toList();
        if (!cartItemIds.isEmpty()) {
            cartService.remove(new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<OmsCartItem>()
                    .eq(OmsCartItem::getUserId, userId)
                    .in(OmsCartItem::getId, cartItemIds));
        }

        // Async update sales AFTER commit (otherwise a rollback after this point would
        // leave sales incremented for an order that never materialized).
        Map<Long, Integer> productSalesMap = orderItems.stream()
                .collect(Collectors.toMap(OmsOrderItem::getProductId, OmsOrderItem::getQuantity, Integer::sum));
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    applicationContext.getBean(OmsOrderService.class).updateSalesAsync(productSalesMap);
                }
            });
        } else {
            applicationContext.getBean(OmsOrderService.class).updateSalesAsync(productSalesMap);
        }

        return order;
    }

    private void deductStock(Long productId, int quantity) {
        LambdaUpdateWrapper<PmsProduct> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(PmsProduct::getId, productId)
               .ge(PmsProduct::getStock, quantity)
               .setSql("stock = stock - " + quantity);
        if (!productService.update(wrapper)) {
            throw new BusinessException(ErrorCode.STOCK_NOT_ENOUGH);
        }
    }

    private void deductSkuStock(Long skuId, int quantity) {
        LambdaUpdateWrapper<PmsSku> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(PmsSku::getId, skuId)
               .ge(PmsSku::getStock, quantity)
               .setSql("stock = stock - " + quantity);
        if (!skuService.update(wrapper)) {
            throw new BusinessException(ErrorCode.STOCK_NOT_ENOUGH);
        }
    }

    @Async("taskExecutor")
    protected void updateSalesAsync(Map<Long, Integer> productSalesMap) {
        // Atomic increment so concurrent orders can't lose each other's updates.
        for (Map.Entry<Long, Integer> entry : productSalesMap.entrySet()) {
            productService.getBaseMapper().update(null,
                    new LambdaUpdateWrapper<PmsProduct>()
                            .eq(PmsProduct::getId, entry.getKey())
                            .setSql("sales = COALESCE(sales, 0) + " + entry.getValue()));
        }
        productService.clearCaches(); // sales changed -> hot list ordering is stale
    }

    @Transactional
    public void pay(Long userId, Long orderId) {
        OmsOrder order = getById(orderId);
        if (order == null || !order.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.ORDER_NOT_FOUND);
        }
        // Atomic: only mark paid if still unpaid. The 60s timeout task may be
        // cancelling concurrently and has already restored stock — an unconditional
        // update here would produce a paid order whose stock was returned.
        boolean paid = update(new LambdaUpdateWrapper<OmsOrder>()
                .eq(OmsOrder::getId, orderId)
                .eq(OmsOrder::getUserId, userId)
                .eq(OmsOrder::getStatus, 0)
                .set(OmsOrder::getStatus, 1)
                .set(OmsOrder::getPaymentTime, LocalDateTime.now()));
        if (!paid) {
            throw new BusinessException(ErrorCode.ORDER_STATUS_ERROR);
        }
    }

    @Transactional
    public void cancel(Long userId, Long orderId) {
        // Only unpaid orders (status 0) can be cancelled. Paid-but-unshipped goes
        // through refund() instead.
        OmsOrder order = getById(orderId);
        if (order == null || !order.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.ORDER_NOT_FOUND);
        }
        // Atomic: only cancel if still unpaid — prevents double stock restore if the
        // timeout task cancels concurrently.
        boolean cancelled = update(new LambdaUpdateWrapper<OmsOrder>()
                .eq(OmsOrder::getId, orderId)
                .eq(OmsOrder::getUserId, userId)
                .eq(OmsOrder::getStatus, 0)
                .set(OmsOrder::getStatus, -1));
        if (!cancelled) {
            throw new BusinessException(ErrorCode.ORDER_CANNOT_CANCEL);
        }
        restoreOrderResources(order, userId);
    }

    @Transactional
    public void refund(Long userId, Long orderId) {
        // Paid-but-unshipped orders (incl. seckill orders that are auto-paid on
        // creation) can be refunded — otherwise they'd be stuck forever.
        OmsOrder order = getById(orderId);
        if (order == null || !order.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.ORDER_NOT_FOUND);
        }
        boolean refunded = update(new LambdaUpdateWrapper<OmsOrder>()
                .eq(OmsOrder::getId, orderId)
                .eq(OmsOrder::getUserId, userId)
                .eq(OmsOrder::getStatus, 1)
                .set(OmsOrder::getStatus, -1));
        if (!refunded) {
            throw new BusinessException(ErrorCode.ORDER_CANNOT_CANCEL);
        }
        restoreOrderResources(order, userId);
    }

    @Transactional
    public void confirmReceipt(Long userId, Long orderId) {
        OmsOrder order = getById(orderId);
        if (order == null || !order.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.ORDER_NOT_FOUND);
        }
        boolean confirmed = update(new LambdaUpdateWrapper<OmsOrder>()
                .eq(OmsOrder::getId, orderId)
                .eq(OmsOrder::getUserId, userId)
                .eq(OmsOrder::getStatus, 2)
                .set(OmsOrder::getStatus, 3)
                .set(OmsOrder::getFinishTime, LocalDateTime.now()));
        if (!confirmed) {
            throw new BusinessException(ErrorCode.ORDER_STATUS_ERROR);
        }
    }

    /**
     * Restore stock (product + SKU) and the used coupon when an order is cancelled
     * or refunded. Caller must have already transitioned the order status atomically.
     */
    private void restoreOrderResources(OmsOrder order, Long userId) {
        List<OmsOrderItem> items = orderItemMapper.selectList(
                new LambdaQueryWrapper<OmsOrderItem>().eq(OmsOrderItem::getOrderId, order.getId()));
        for (OmsOrderItem item : items) {
            productService.getBaseMapper().update(null,
                    new LambdaUpdateWrapper<PmsProduct>()
                            .eq(PmsProduct::getId, item.getProductId())
                            .setSql("stock = stock + " + item.getQuantity()));
            // Also restore SKU stock
            if (item.getSkuId() != null) {
                skuService.getBaseMapper().update(null,
                        new LambdaUpdateWrapper<PmsSku>()
                                .eq(PmsSku::getId, item.getSkuId())
                                .setSql("stock = stock + " + item.getQuantity()));
            }
        }
        productService.clearCaches(); // stock restored -> evict cached product/hot lists
        // Seckill orders: also give the unit back to the seckill session's stock
        // (DB row + live counter). The per-user grab count is deliberately NOT reset —
        // refunding must not let a user re-grab and farm the seckill reward coupon.
        if (order.getSeckillProductId() != null) {
            seckillService.restoreSeckillStock(order.getSeckillProductId());
        }
        if (order.getCouponId() != null) {
            // Hand the user's coupon back (status 1 -> 0) and decrement template usage.
            // Scope to the exact row the order consumed (user_coupon_id) when available
            // so sibling copies of the same template aren't reset by mistake.
            LambdaQueryWrapper<SmsUserCoupon> wrapper = new LambdaQueryWrapper<SmsUserCoupon>()
                    .eq(SmsUserCoupon::getUserId, userId)
                    .eq(SmsUserCoupon::getCouponId, order.getCouponId())
                    .eq(SmsUserCoupon::getStatus, 1);
            if (order.getUserCouponId() != null) {
                wrapper.eq(SmsUserCoupon::getId, order.getUserCouponId());
            }
            List<SmsUserCoupon> userCoupons = userCouponService.list(wrapper.last("LIMIT 1"));
            if (!userCoupons.isEmpty()) {
                SmsUserCoupon uc = userCoupons.get(0);
                // Conditional update: updateById would skip the null used_time, leaving
                // a stale timestamp on the restored coupon.
                userCouponService.update(new LambdaUpdateWrapper<SmsUserCoupon>()
                        .eq(SmsUserCoupon::getId, uc.getId())
                        .set(SmsUserCoupon::getStatus, 0)
                        .set(SmsUserCoupon::getUsedTime, null));
            }
            couponService.update(null, new LambdaUpdateWrapper<SmsCoupon>()
                    .eq(SmsCoupon::getId, order.getCouponId())
                    .setSql("used_count = GREATEST(COALESCE(used_count, 0) - 1, 0)"));
        }
    }

    @Transactional
    public void ship(Long orderId, String trackingNo, String logisticsCompany) {
        // Atomic: only ship if still paid (status 1) — prevents shipping an order
        // that was cancelled/refunded concurrently.
        boolean shipped = update(new LambdaUpdateWrapper<OmsOrder>()
                .eq(OmsOrder::getId, orderId)
                .eq(OmsOrder::getStatus, 1)
                .set(OmsOrder::getStatus, 2)
                .set(OmsOrder::getDeliveryTime, LocalDateTime.now())
                .set(OmsOrder::getTrackingNo, trackingNo)
                .set(OmsOrder::getLogisticsCompany, logisticsCompany));
        if (!shipped) {
            throw new BusinessException(ErrorCode.ORDER_STATUS_ERROR);
        }
    }

    @Transactional
    public void complete(Long orderId) {
        // Atomic: only complete if still shipped (status 2).
        boolean completed = update(new LambdaUpdateWrapper<OmsOrder>()
                .eq(OmsOrder::getId, orderId)
                .eq(OmsOrder::getStatus, 2)
                .set(OmsOrder::getStatus, 3)
                .set(OmsOrder::getFinishTime, LocalDateTime.now()));
        if (!completed) {
            throw new BusinessException(ErrorCode.ORDER_STATUS_ERROR);
        }
    }
}
