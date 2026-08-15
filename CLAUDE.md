# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

# Mini Mall

轻量级全栈电商平台，前后端分离：Spring Boot 后端 + Vue 3 管理端 + Vue 3 移动端商城（H5）。

```
mini-mall/
├── mini-mall-server/     # Java 后端 — Spring Boot 3.5.6
├── mini-mall-admin/      # 管理后台 — Vue 3 + Element Plus（端口 3000）
├── mini-mall-h5/         # 移动端商城 — Vue 3 + Vant 4（端口 3001）
└── docs/                 # 数据库脚本（mini-mall.sql 含种子数据）
```

三者共享同一套 `/api` 接口，前端通过 Vite proxy 转发到后端 8080。仓库根目录在 `mini-mall/`（含 `.git`）。

---

## 本地开发 — 构建与运行

**关键环境（Windows）**：
- **JDK 21**：`C:/Users/you/.jdks/ms-21.0.11`（pom 要求 Java 21；**不能用 JDK 26 构建**，会失败）
- **Maven**：`D:/maven/apache-maven-3.9.14`（非 PATH 默认，需显式路径或用 `mvn` 所在目录）
- MySQL 8（库名 `mini_mall`）、Node 20+。**dev 模式不需要 Redis**（见下）。

```bash
# 1. 后端（默认 profile 就是 dev，端口 8080）
cd mini-mall-server
mvn package                                        # 先 kill 占用 jar 的 Java 进程（Windows 文件锁）
java -jar target/mini-mall-server-1.0.0.jar        # 默认 active=dev，无需 --spring.profiles.active

# 2. 管理后台（3000）
cd mini-mall-admin && npm install && npm run dev

# 3. 移动端 H5（3001）
cd mini-mall-h5 && npm install && npm run dev
```

**重建后端流程**：`taskkill //F //PID <pid>` 杀掉旧进程 → `mvn package` → 重启 jar。不 kill 直接 `mvn package` 会因 Windows jar 文件锁失败（报文件被占用）。

**dev 模式没有 Redis**（`application-dev.yml`）：缓存注解实际不生效、验证码绕过、refresh token 校验、秒杀库存全部走内存兜底。Redis+Redisson 只在生产 profile 启用。

**测试账号**：`admin / admin123`（ROLE_ADMIN）、`testuser / user123`（ROLE_USER）。dev 验证码固定 `8888`。

---

## 后端架构

### 包结构

```
com.minimall
├── MiniMallApplication.java        # 启动类（@EnableCaching + @EnableAsync + @EnableScheduling）
├── config/                          # SecurityConfig, Redis, Redisson, CORS, MyBatis-Plus
├── common/                          # Result, ErrorCode, PageResult, BusinessException, GlobalExceptionHandler
├── security/                        # JwtTokenProvider, JwtAuthenticationFilter, UserPrincipal
├── admin/controller/                # 管理端接口（/api/admin/**，@PreAuthorize ROLE_ADMIN）
└── modules/
    ├── user/        # 用户/登录（AuthController, UmsUserService）
    ├── product/     # 分类/商品/SKU（CategoryController, ProductController）
    ├── cart/        # 购物车（CartController）
    ├── order/       # 订单（OrderController, OmsOrderService）
    ├── coupon/      # 优惠券（CouponController）
    ├── seckill/     # 秒杀（SeckillController, SeckillService）
    └── review/      # 评价（ReviewController）
```

每个模块：`controller → entity → mapper → service`。

### 分层约定

- Service 直接继承 MyBatis-Plus `ServiceImpl<Mapper, Entity>`，无单独 Impl 类。
- 依赖注入用 `@RequiredArgsConstructor` + `final` 字段（构造器注入，不用 `@Autowired`）。
- Controller 只做参数解析和调用 Service，不含业务逻辑。

### 统一返回 / 错误码 / 查询

- 所有接口返回 `Result<T>`：`Result.ok(data)` / `Result.fail(...)`；`ErrorCode` 枚举按模块分段（1xxx 用户、2xxx 商品、3xxx 订单、4xxx 秒杀、5xxx 优惠券）；`BusinessException` 由 `GlobalExceptionHandler` 捕获包装。
- 查询用 `LambdaQueryWrapper` / `LambdaUpdateWrapper`（类型安全）。
- **商品列表/搜索端点是 `GET /api/products/search`（`?page=&size=&keyword=&categoryId=`）——没有裸的 `GET /api/products`**。父分类 `categoryId` 会被后端自动展开为全部子分类（`expandCategoryIds`）。其他端点：`/products/{id}`、`/products/hot`、`/products/new`、`/products/{id}/skus`、`/products/{id}/extra`。

---

## 鉴权与 401 自动刷新（关键）

- 无状态 JWT：access 30 分钟，refresh 7 天（refresh token 存 `refresh:{userId}`，Redis 有则比对，**无 Redis 时回退为 JWT 签名/type/subject 校验**）。
- 应用级 401 以 **HTTP 200 `{"code":401}`** 返回（不是 HTTP 401），前端在响应拦截器里识别。
- 刷新端点：`POST /api/auth/refresh?refreshToken=..&userId=..` → 返回新的 `{accessToken, refreshToken}`。
- **前端刷新+重放模式**（`api/request.js`，H5 与 admin 一致）：
  1. 收到 `code===401` 且该请求未重试过（`cfg._retried` 守卫）→ 调用共享的 `refreshing` promise（并发 401 只刷新一次）→ 刷新成功后重放原请求。
  2. 刷新本身失败 / 再次 401 → `clearSession()` 清 localStorage 并跳登录页。
- localStorage 键：H5 用 `token`（access）+ `refreshToken` + `userId`；admin 用 `accessToken` + `refreshToken` + `userId` + `username` + `role`。
- 接口权限：`/api/auth/**` 公开；`/api/admin/**` 需 ROLE_ADMIN；`/api/upload` 需登录（非管理员）；其余需登录。可用 `@AuthenticationPrincipal UserPrincipal` 取当前用户（userId/username/role）。

## 订单状态机（关键）

`oms_order.status`：**-1=已取消 0=待支付 1=已支付 2=已发货 3=已完成**。秒杀订单创建即自动支付（status 1）。

| 操作 | 迁移 | 说明 |
|------|------|------|
| cancel | 0→-1 | 仅待支付可取消；`OrderTimeoutTask`（`@Scheduled` 60s）自动取消超时未支付订单 |
| refund | 1→-1 | 已支付未发货（含秒杀自动支付订单）走退款 |
| confirmReceipt | 2→3 | 买家确认收货，写 `finish_time` |
| ship / complete | 1→2 / 2→3 | 管理端发货/确认完成 |

所有状态迁移用带状态条件的原子 `LambdaUpdateWrapper`（`eq(status, X)`），失败即抛错——防止超时任务与手动操作并发时重复恢复库存。取消/退款会恢复商品+SKU 库存、退还已用优惠券（`restoreOrderResources`）。

## 结算（checkout）

`POST /api/orders/checkout`，body `{receiverInfo:{name,phone,address}, userCouponId?, items?}`。
- `items` 存在时直接按负载建单（**buy-now 直达结算**，不读购物车）；缺失时用 `cartService.getCheckedItems(userId)`。
- 购物车清理按用户维度：只删除 `items` 中带 `id` 且属于该用户的购物车行（防越权删别人行）。buy-now 的 items 不带 id，购物车不受影响。
- 建单流程：批量查商品/SKU（避免 N+1）→ 校验上下架/库存（原子 `WHERE stock>=qty`）→ 建订单+明细 → 扣库存 → 用券（原子 `status=0→1` 防超领，模板 `used_count` 原子 +1）→ 事务提交后异步 `sales` +1（`TransactionSynchronizationManager.afterCommit`，避免回滚后销售数据错乱）。

## 秒杀

- **dev 无 Redis 走内存兜底**：`tryAcquire/releaseAcquire` 对 Redis 与内存态走同一语义（synchronized + `Map` 库存/用户），Lua 脚本仅 Redis 用。不要求 Redis 也能跑通。
- 无活跃场次时自动创建（`ensureActiveSession`，24h 窗口）+ 预热库存 + 保证"秒杀成功券"模板存在；`getActiveSessions` 只返回时间窗内场次。
- 抢购成功自动给用户发"秒杀成功券"（直接插入 `SmsUserCoupon`，允许同用户多张）。
- 成功返回 `SeckillResultVO {orderNo, couponId, couponName, couponValue}`。

## 其他后端要点

- 缓存：`@Cacheable/@CacheEvict`（key 前缀 `cache:`，TTL 30min）；**dev 无 Redis 时是 no-op**。库存/销量变化后调用 `productService.clearCaches()` 清缓存。
- ID：数据库自增；订单号用 Hutool Snowflake。
- 逻辑删除：`deleted` 字段（`@TableLogic`）；商品表 `version` 乐观锁。
- 登录防爆破：内存态按用户名记录失败次数，5 次失败锁 15 分钟（dev 验证码 8888 绕过真实验证码，故必须有此防线）。
- **安全红线**：Bailian（百炼）API key 曾误提交后已移除，现为 `${BAILIAN_API_KEY:demo-key}` 占位符——**不得重新引入真实 key**。

---

## 前端编码约定

### 公共模式

- Axios 封装（`api/request.js`）：`baseURL: '/api'`，请求拦截器注入 Bearer token，响应拦截器按 `code === 200` 判断成功、`code === 401` 走刷新重放（见上文）。
- 路由守卫 `beforeEach` 检查登录态，未登录跳登录页。
- Pinia store 持久化到 localStorage。
- H5 为 Vant 4 + 移动端布局；admin 为 Element Plus + `MainLayout.vue` 侧边栏。均为 Hash 路由。

### H5 常用模式

- 分页列表用 `van-list`：`v-model:loading` + `:finished` + `finished-text` + `:immediate-check="false"`（首页显式加载）+ `@load`。
- 富文本渲染用 `sanitizeHtml()`（`product/index.vue` 内联正则过滤 script/iframe/object/embed/on* 事件/javascript: 协议）后再 `v-html`。
- 图片占位：`https://placehold.co/{w}x{h}/{hex}/{color}/white?text=...`。
- 品牌色 `--brand: #e53e3e`（CSS 变量）。购物车/立即购买直达结算经 `sessionStorage.checkoutItems`（含 productName/productImage/price 用于结算页展示）。

---

## Windows / git-bash 下测试的坑（重要）

- 本机设置了 `HTTP_PROXY=127.0.0.1:7897`，curl 必须带 **`--noproxy '*'`**，否则被代理拦截。
- **Vite dev server 只绑定 IPv6 `[::1]`**：curl `http://localhost:3000` 会走 IPv4 失败返回 000，需用 `http://[::1]:3001`。后端 8080 绑定 `0.0.0.0`（IPv4 可用）。
- git-bash 终端 GBK 会把 curl JSON 里的中文参数弄乱 → 用 ASCII 或显式 percent-encoded UTF-8（如 `元气` = `%E5%85%83%E6%B0%94`）。
- Windows 原生 curl.exe 无法解析 MSYS 路径（`/tmp/x`）用于 `-F` 上传 → 用相对路径。
- bash 里 `UID` 是只读变量，自定义变量用 `MYUID` 等。
- 后端日志在 `mini-mall-server/server.log`（后台 nohup 启动时）。

---

## 数据库

MySQL 8，库名 `mini_mall`，12 张表：

| 前缀 | 模块 | 表 |
|------|------|-----|
| `ums_` | 用户 | user |
| `pms_` | 商品 | category, product, sku, review |
| `oms_` | 订单/购物车 | cart_item, order, order_item |
| `sms_` | 营销 | coupon, user_coupon, seckill_session, seckill_product |

所有表含 `create_time`、`update_time`、`deleted`（逻辑删除）；商品表含 `version`（乐观锁）。

SQL 文件：`docs/mini-mall.sql`（含种子数据）。
