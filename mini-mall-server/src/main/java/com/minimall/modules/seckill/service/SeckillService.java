package com.minimall.modules.seckill.service;

import cn.hutool.core.lang.Snowflake;
import cn.hutool.core.util.IdUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.minimall.common.ErrorCode;
import com.minimall.common.exception.BusinessException;
import com.minimall.modules.coupon.entity.SmsCoupon;
import com.minimall.modules.coupon.entity.SmsUserCoupon;
import com.minimall.modules.coupon.service.SmsCouponService;
import com.minimall.modules.coupon.service.SmsUserCouponService;
import com.minimall.modules.order.entity.OmsOrder;
import com.minimall.modules.order.entity.OmsOrderItem;
import com.minimall.modules.order.mapper.OmsOrderItemMapper;
import com.minimall.modules.order.mapper.OmsOrderMapper;
import com.minimall.modules.product.entity.PmsProduct;
import com.minimall.modules.product.service.PmsProductService;
import com.minimall.modules.seckill.entity.SmsSeckillProduct;
import com.minimall.modules.seckill.entity.SmsSeckillSession;
import com.minimall.modules.seckill.mapper.SmsSeckillProductMapper;
import com.minimall.modules.seckill.mapper.SmsSeckillSessionMapper;
import com.minimall.modules.seckill.vo.SeckillProductVO;
import com.minimall.modules.seckill.vo.SeckillResultVO;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.data.redis.connection.DataType;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

@Slf4j
@Service
public class SeckillService {

    private final SmsSeckillSessionMapper sessionMapper;
    private final SmsSeckillProductMapper seckillProductMapper;
    private final PmsProductService productService;
    private final OmsOrderMapper orderMapper;
    private final OmsOrderItemMapper orderItemMapper;
    private final ApplicationContext applicationContext;
    private final SmsCouponService couponService;
    private final SmsUserCouponService userCouponService;

    @Autowired(required = false)
    private RedissonClient redissonClient;

    @Autowired(required = false)
    private RedisTemplate<String, Object> redisTemplate;

    public SeckillService(SmsSeckillSessionMapper sessionMapper, SmsSeckillProductMapper seckillProductMapper,
                          PmsProductService productService, OmsOrderMapper orderMapper,
                          OmsOrderItemMapper orderItemMapper, ApplicationContext applicationContext,
                          SmsCouponService couponService, SmsUserCouponService userCouponService) {
        this.sessionMapper = sessionMapper;
        this.seckillProductMapper = seckillProductMapper;
        this.productService = productService;
        this.orderMapper = orderMapper;
        this.orderItemMapper = orderItemMapper;
        this.applicationContext = applicationContext;
        this.couponService = couponService;
        this.userCouponService = userCouponService;
    }

    // Whether Redis is actually available (dev profile may run without it -> in-memory fallback)
    private boolean redisAvailable() {
        return redisTemplate != null && redissonClient != null;
    }

    private static final String STOCK_KEY_PREFIX = "seckill:stock:";
    private static final String USER_KEY_PREFIX = "seckill:user:";
    private static final String SECKILL_COUPON_NAME = "秒杀成功券";

    private final Snowflake snowflake = IdUtil.getSnowflake(2, 1);

    // In-memory fallback store (dev, single instance, no Redis)
    // stockMap:   productId -> remaining stock
    // userMap:    productId -> (userId -> grabbed count), enforces limitPerUser
    private final Map<Long, AtomicInteger> stockMap = new ConcurrentHashMap<>();
    private final Map<Long, Map<Long, Integer>> userMap = new ConcurrentHashMap<>();

    // Static Lua script instance (single allocation)
    private static final DefaultRedisScript<Long> SECKILL_SCRIPT;
    private static final DefaultRedisScript<Long> SECKILL_RELEASE_SCRIPT;

    static {
        // Per-user grab count lives in a HASH (field = raw userId string) so limitPerUser>1 works
        // AND the key can carry a TTL (the old SET never expired -> stale keys + permanent bans).
        SECKILL_SCRIPT = new DefaultRedisScript<>();
        SECKILL_SCRIPT.setScriptText("""
                local stockKey = KEYS[1]
                local userKey = KEYS[2]
                local userId = ARGV[1]
                local limit = tonumber(ARGV[2])
                local ttl = tonumber(ARGV[3])

                local stock = tonumber(redis.call('get', stockKey) or '0')
                if stock <= 0 then
                    return -1
                end

                local count = tonumber(redis.call('hget', userKey, userId) or '0')
                if count >= limit then
                    return -2
                end

                redis.call('decr', stockKey)
                redis.call('hincrby', userKey, userId, 1)
                redis.call('expire', stockKey, ttl)
                redis.call('expire', userKey, ttl)
                return 1
                """);
        SECKILL_SCRIPT.setResultType(Long.class);

        // Roll back one grab: decrement the user's count (drop when it hits 0) and refund stock.
        SECKILL_RELEASE_SCRIPT = new DefaultRedisScript<>();
        SECKILL_RELEASE_SCRIPT.setScriptText("""
                local count = redis.call('hincrby', KEYS[1], ARGV[1], -1)
                if tonumber(count) <= 0 then
                    redis.call('hdel', KEYS[1], ARGV[1])
                end
                redis.call('incr', KEYS[2])
                return 1
                """);
        SECKILL_RELEASE_SCRIPT.setResultType(Long.class);
    }

    /**
     * Atomically try to grab one unit of a seckill product for the user.
     * Return codes: 1=ok, -1=stock empty, -2=per-user limit reached (already grabbed limitPerUser times).
     * Capacity is governed by the stock counter; the per-user hash only enforces limitPerUser.
     */
    private int tryAcquire(Long seckillProductId, Long userId, int limit, long ttlSeconds) {
        if (redisAvailable()) {
            Long result = redisTemplate.execute(SECKILL_SCRIPT,
                    List.of(STOCK_KEY_PREFIX + seckillProductId, USER_KEY_PREFIX + seckillProductId),
                    String.valueOf(userId), String.valueOf(limit), String.valueOf(ttlSeconds));
            return result == null ? -1 : result.intValue();
        }
        synchronized (stockMap) {
            AtomicInteger stock = stockMap.get(seckillProductId);
            if (stock == null || stock.get() <= 0) return -1;
            Map<Long, Integer> users = userMap.computeIfAbsent(seckillProductId, k -> new ConcurrentHashMap<>());
            int count = users.getOrDefault(userId, 0);
            if (count >= limit) return -2;
            stock.decrementAndGet();
            users.put(userId, count + 1);
            return 1;
        }
    }

    /**
     * Restore one unit of seckill stock (DB row + live counter) when a seckill order
     * is refunded/cancelled. The per-user grab count is deliberately NOT reset —
     * refunding must not let a user re-grab and farm the seckill reward coupon.
     */
    public void restoreSeckillStock(Long seckillProductId) {
        // Give the unit back to the live counter only if the key still exists
        // (a refund after the session's counter TTL expired must not resurrect it).
        if (redisAvailable()) {
            String stockKey = STOCK_KEY_PREFIX + seckillProductId;
            try {
                if (Boolean.TRUE.equals(redisTemplate.hasKey(stockKey))) {
                    redisTemplate.opsForValue().increment(stockKey);
                }
            } catch (Exception e) {
                log.error("Seckill stock restore (redis) failed", e);
            }
        } else {
            synchronized (stockMap) {
                AtomicInteger stock = stockMap.get(seckillProductId);
                if (stock != null) stock.incrementAndGet();
            }
        }
        // Restore the DB row count (createSeckillOrder decremented it exactly once).
        seckillProductMapper.update(null, new LambdaUpdateWrapper<SmsSeckillProduct>()
                .eq(SmsSeckillProduct::getId, seckillProductId)
                .setSql("stock = stock + 1"));
    }

    /** Refund one unit after a DB-side failure. */
    private void releaseAcquire(Long seckillProductId, Long userId) {
        if (redisAvailable()) {
            try {
                redisTemplate.execute(SECKILL_RELEASE_SCRIPT,
                        List.of(USER_KEY_PREFIX + seckillProductId, STOCK_KEY_PREFIX + seckillProductId),
                        String.valueOf(userId));
            } catch (Exception e) {
                log.error("Seckill rollback failed", e);
            }
            return;
        }
        synchronized (stockMap) {
            AtomicInteger stock = stockMap.get(seckillProductId);
            if (stock != null) stock.incrementAndGet();
            Map<Long, Integer> users = userMap.get(seckillProductId);
            if (users != null) {
                int c = users.getOrDefault(userId, 0) - 1;
                if (c <= 0) {
                    users.remove(userId);
                } else {
                    users.put(userId, c);
                }
            }
        }
    }

    /**
     * Load Redis/in-memory stock from DB. Idempotent: only fills keys that are absent,
     * so repeated calls (admin button, auto-creation, product listing) never reset live stock.
     */
    public void preWarmStock(Long sessionId) {
        SmsSeckillSession session = sessionMapper.selectById(sessionId);
        if (session == null) return;
        Duration ttl = Duration.between(LocalDateTime.now(), session.getEndTime()).plusHours(1);
        if (ttl.isNegative() || ttl.toSeconds() < 60) ttl = Duration.ofHours(2);

        List<SmsSeckillProduct> products = seckillProductMapper.selectList(
                new LambdaQueryWrapper<SmsSeckillProduct>().eq(SmsSeckillProduct::getSessionId, sessionId));
        for (SmsSeckillProduct sp : products) {
            if (redisAvailable()) {
                String stockKey = STOCK_KEY_PREFIX + sp.getId();
                String userKey = USER_KEY_PREFIX + sp.getId();
                if (!Boolean.TRUE.equals(redisTemplate.hasKey(stockKey))) {
                    redisTemplate.opsForValue().set(stockKey, sp.getStock(), ttl);
                }
                // Keep the per-user HASH clean + expiring. Legacy SET keys (from the old
                // sismember-based script) would break the HGET-based Lua, so drop them;
                // otherwise renew the TTL so the hash never lingers after the session.
                if (Boolean.TRUE.equals(redisTemplate.hasKey(userKey))) {
                    DataType type = redisTemplate.type(userKey);
                    if (type != DataType.HASH) {
                        redisTemplate.delete(userKey);
                    } else {
                        redisTemplate.expire(userKey, ttl);
                    }
                }
            } else {
                synchronized (stockMap) {
                    if (stockMap.containsKey(sp.getId())) continue;
                    stockMap.put(sp.getId(), new AtomicInteger(sp.getStock()));
                    userMap.remove(sp.getId());
                }
            }
            log.info("Seckill stock pre-warmed: seckillProductId={}, stock={}", sp.getId(), sp.getStock());
        }
    }

    public SeckillResultVO executeSeckill(Long userId, Long skSeckillProductId) {
        SmsSeckillProduct skProduct = seckillProductMapper.selectById(skSeckillProductId);
        if (skProduct == null || skProduct.getStatus() == 0) {
            throw new BusinessException(400, "秒杀商品不存在");
        }
        SmsSeckillSession session = sessionMapper.selectById(skProduct.getSessionId());
        if (session == null || session.getStatus() == 0) {
            throw new BusinessException(ErrorCode.SECKILL_ENDED);
        }
        LocalDateTime now = LocalDateTime.now();
        if (now.isBefore(session.getStartTime())) {
            throw new BusinessException(ErrorCode.SECKILL_NOT_STARTED);
        }
        if (now.isAfter(session.getEndTime())) {
            throw new BusinessException(ErrorCode.SECKILL_ENDED);
        }

        // limitPerUser comes from the seckill product config (admin-editable), default 1.
        int limit = skProduct.getLimitPerUser() == null || skProduct.getLimitPerUser() < 1
                ? 1 : skProduct.getLimitPerUser();
        // Per-user dedup hash lives for the session + 1h buffer, never forever.
        long ttlSeconds = Math.max(60,
                Duration.between(LocalDateTime.now(), session.getEndTime()).plusHours(1).toSeconds());

        // Ensure the stock counter is loaded before trying to acquire — executing directly
        // (without first listing the session's products) must not report "sold out" on a
        // product that still has DB stock. Idempotent, so repeated calls are cheap.
        preWarmStock(skProduct.getSessionId());

        if (redisAvailable()) {
            RLock lock = redissonClient.getLock("seckill:lock:" + skSeckillProductId + ":" + userId);
            try {
                if (!lock.tryLock(2, 5, TimeUnit.SECONDS)) {
                    throw new BusinessException(500, "请勿重复提交");
                }
                return doExecute(userId, skProduct, limit, ttlSeconds);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new BusinessException(500, "系统繁忙");
            } finally {
                if (lock.isHeldByCurrentThread()) {
                    lock.unlock();
                }
            }
        } else {
            // In-memory fallback (single-instance dev): serialized within this JVM
            synchronized (this) {
                return doExecute(userId, skProduct, limit, ttlSeconds);
            }
        }
    }

    private SeckillResultVO doExecute(Long userId, SmsSeckillProduct skProduct, int limit, long ttlSeconds) {
        int result = tryAcquire(skProduct.getId(), userId, limit, ttlSeconds);
        if (result != 1) {
            throw acquireError(result);
        }
        String orderNo = snowflake.nextIdStr();
        // Proxy call so @Transactional + @Async apply
        SmsCoupon coupon = applicationContext.getBean(SeckillService.class)
                .createSeckillOrder(userId, skProduct, orderNo);
        SeckillResultVO vo = new SeckillResultVO();
        vo.setOrderNo(orderNo);
        if (coupon != null) {
            vo.setCouponId(coupon.getId());
            vo.setCouponName(coupon.getName());
            vo.setCouponValue(coupon.getValue());
        }
        return vo;
    }

    private BusinessException acquireError(int result) {
        if (result == -1) {
            return new BusinessException(ErrorCode.SECKILL_STOCK_EMPTY);
        }
        return new BusinessException(ErrorCode.SECKILL_REPEATED);
    }

    // Called through proxy (not self-invocation) for @Transactional to work
    @Transactional
    public SmsCoupon createSeckillOrder(Long userId, SmsSeckillProduct skProduct, String orderNo) {
        try {
            PmsProduct product = productService.getById(skProduct.getProductId());
            if (product == null) {
                throw new BusinessException(400, "商品不存在，抢购失败");
            }
            // Atomic stock deduction
            LambdaUpdateWrapper<PmsProduct> wrapper = new LambdaUpdateWrapper<>();
            wrapper.eq(PmsProduct::getId, skProduct.getProductId())
                   .ge(PmsProduct::getStock, 1)
                   .setSql("stock = stock - 1, sales = sales + 1");
            if (!productService.update(wrapper)) {
                throw new BusinessException(ErrorCode.SECKILL_STOCK_EMPTY);
            }
            productService.clearCaches(); // stock+sales changed -> evict cached product/hot lists
            // Decrement seckill stock in DB too (check result to prevent oversell)
            LambdaUpdateWrapper<SmsSeckillProduct> skWrapper = new LambdaUpdateWrapper<>();
            skWrapper.eq(SmsSeckillProduct::getId, skProduct.getId())
                     .ge(SmsSeckillProduct::getStock, 1)
                     .setSql("stock = stock - 1");
            if (seckillProductMapper.update(null, skWrapper) == 0) {
                throw new BusinessException(ErrorCode.SECKILL_STOCK_EMPTY);
            }

            OmsOrder order = new OmsOrder();
            order.setOrderNo(orderNo);
            order.setUserId(userId);
            order.setStatus(1);
            // Marks this as a seckill order so a later refund can return the unit to
            // the session's stock instead of only restoring the product/SKU stock.
            order.setSeckillProductId(skProduct.getId());
            order.setTotalAmount(skProduct.getSeckillPrice());
            order.setPayAmount(skProduct.getSeckillPrice());
            order.setDiscountAmount(BigDecimal.ZERO);
            order.setPaymentTime(LocalDateTime.now());
            orderMapper.insert(order);

            OmsOrderItem item = new OmsOrderItem();
            item.setOrderId(order.getId());
            item.setProductId(product.getId());
            item.setProductName(product.getName());
            item.setProductImage(product.getMainImage());
            item.setPrice(skProduct.getSeckillPrice());
            item.setQuantity(1);
            item.setTotalAmount(skProduct.getSeckillPrice());
            orderItemMapper.insert(item);

            // Issue the seckill success coupon
            SmsCoupon coupon = grantSeckillCoupon(userId);

            log.info("Seckill order created: orderNo={}, userId={}, coupon={}", orderNo, userId,
                    coupon == null ? "none" : coupon.getName());
            return coupon;
        } catch (Exception e) {
            log.error("Seckill order creation failed, rolling back stock", e);
            rollbackSeckill(skProduct.getId(), userId);
            if (e instanceof BusinessException be) {
                throw be;
            }
            throw new BusinessException(500, "下单失败，库存已退还");
        }
    }

    private void rollbackSeckill(Long seckillProductId, Long userId) {
        releaseAcquire(seckillProductId, userId);
    }

    /** Grant one 秒杀成功券 to the user (direct insert, one per successful grab). */
    private SmsCoupon grantSeckillCoupon(Long userId) {
        SmsCoupon coupon = couponService.getOne(new LambdaQueryWrapper<SmsCoupon>()
                .eq(SmsCoupon::getName, SECKILL_COUPON_NAME)
                .last("LIMIT 1"));
        if (coupon == null) {
            log.warn("Seckill coupon template missing, skip issuing");
            return null;
        }
        SmsUserCoupon uc = new SmsUserCoupon();
        uc.setUserId(userId);
        uc.setCouponId(coupon.getId());
        uc.setStatus(0);
        userCouponService.save(uc);
        // Atomic increment on the template counter
        couponService.update(null, new LambdaUpdateWrapper<SmsCoupon>()
                .eq(SmsCoupon::getId, coupon.getId())
                .setSql("received_count = received_count + 1"));
        return coupon;
    }

    private void ensureSeckillCoupon() {
        long count = couponService.count(new LambdaQueryWrapper<SmsCoupon>()
                .eq(SmsCoupon::getName, SECKILL_COUPON_NAME));
        if (count > 0) return;
        SmsCoupon c = new SmsCoupon();
        c.setName(SECKILL_COUPON_NAME);
        c.setType(1); // full-reduction
        c.setValue(new BigDecimal("5"));
        c.setMinAmount(BigDecimal.ZERO);
        c.setTotalCount(100000);
        c.setReceivedCount(0);
        c.setUsedCount(0);
        c.setStatus(1);
        c.setStartTime(LocalDateTime.now().minusHours(1));
        c.setEndTime(LocalDateTime.now().plusDays(365));
        couponService.save(c);
        log.info("Seckill coupon template created: {}", SECKILL_COUPON_NAME);
    }

    /**
     * Return only currently-live sessions, and ensure a session always exists
     * (auto-creates one with a rolling 24h window if none is active).
     */
    public List<SmsSeckillSession> getActiveSessions() {
        List<SmsSeckillSession> active = queryActiveSessions();
        if (active.isEmpty()) {
            ensureSessionLocked();
            active = queryActiveSessions();
        }
        return active;
    }

    private List<SmsSeckillSession> queryActiveSessions() {
        LocalDateTime now = LocalDateTime.now();
        return sessionMapper.selectList(new LambdaQueryWrapper<SmsSeckillSession>()
                .eq(SmsSeckillSession::getStatus, 1)
                .le(SmsSeckillSession::getStartTime, now)
                .ge(SmsSeckillSession::getEndTime, now)
                .orderByAsc(SmsSeckillSession::getStartTime));
    }

    private synchronized void ensureSessionLocked() {
        if (!queryActiveSessions().isEmpty()) return;
        try {
            LocalDateTime now = LocalDateTime.now();
            SmsSeckillSession session = new SmsSeckillSession();
            session.setName("限时秒杀");
            session.setStartTime(now);
            session.setEndTime(now.plusHours(24));
            session.setStatus(1);
            sessionMapper.insert(session);

            List<PmsProduct> products = productService.list(new LambdaQueryWrapper<PmsProduct>()
                    .eq(PmsProduct::getStatus, 1)
                    .gt(PmsProduct::getStock, 0)
                    .orderByDesc(PmsProduct::getSales)
                    .last("LIMIT 4"));
            for (PmsProduct p : products) {
                SmsSeckillProduct sp = new SmsSeckillProduct();
                sp.setSessionId(session.getId());
                sp.setProductId(p.getId());
                sp.setSeckillPrice(p.getPrice().multiply(new BigDecimal("0.5")));
                sp.setStock(p.getStock() > 50 ? 50 : p.getStock());
                sp.setLimitPerUser(1);
                sp.setStatus(1);
                seckillProductMapper.insert(sp);
            }
            preWarmStock(session.getId());
            ensureSeckillCoupon();
            log.info("Auto-created seckill session id={}, products={}", session.getId(), products.size());
        } catch (Exception e) {
            log.error("Auto-create seckill session failed", e);
        }
    }

    public List<SeckillProductVO> getSessionProducts(Long sessionId) {
        List<SmsSeckillProduct> list = seckillProductMapper.selectList(new LambdaQueryWrapper<SmsSeckillProduct>()
                .eq(SmsSeckillProduct::getSessionId, sessionId)
                .eq(SmsSeckillProduct::getStatus, 1));
        preWarmStock(sessionId); // idempotent: only fills missing keys

        // Batch-fetch products so the H5 card shows a real name/image instead of a placeholder
        List<Long> productIds = list.stream().map(SmsSeckillProduct::getProductId).distinct().toList();
        Map<Long, PmsProduct> productMap = productIds.isEmpty() ? Map.of()
                : productService.listByIds(productIds).stream()
                        .collect(Collectors.toMap(PmsProduct::getId, p -> p));

        return list.stream().map(sp -> {
            SeckillProductVO vo = new SeckillProductVO();
            BeanUtils.copyProperties(sp, vo);
            PmsProduct p = productMap.get(sp.getProductId());
            if (p != null) {
                vo.setProductName(p.getName());
                vo.setProductImage(p.getMainImage());
            }
            return vo;
        }).toList();
    }
}
