# Mini Mall 上线标准 — 详细修改计划

生成时间: 2026-08-11

---

## 🔴 P0 — 阻塞上线（必须做）

| # | 项目 | 现状 | 改法 |
|---|------|------|------|
| 1 | **真实支付** | payOrder() 只改数据库状态 | 对接微信 JSAPI / 支付宝当面付，回调验签 |
| 2 | **HTTPS + 域名** | localhost 开发 | Nginx 反向代理 + Let's Encrypt 证书 + 真实域名 |
| 3 | **Redis 生产部署** | dev 跳过了 Redis | 生产环境必须启 Redis：token 黑名单、refresh token、秒杀、缓存 |
| 4 | **接口限流** | 无任何限流 | 秒杀接口加令牌桶/漏桶，普通接口 IP 级 QPS 限制 |
| 5 | **SQL 注入风险** | `.setSql("stock = stock + " + qty)` 整数拼接 | 全部改为 MyBatis-Plus `LambdaUpdateWrapper.setSql` 用参数化 |

---

## 🟡 P1 — 上线前应做

| # | 项目 | 现状 | 改法 |
|---|------|------|------|
| 6 | **订单超时取消** | 有 `OrderTimeoutTask` 但未验证 | 确认 `@EnableScheduling` 生效，加监控日志 |
| 7 | **库存超卖防护** | 部分有原子 UPDATE WHERE，部分依赖 Redis | 统一为 DB 原子操作 `WHERE stock >= qty`，失败即回滚 |
| 8 | **支付回调幂等** | 无 | 订单状态机严格流转 + 乐观锁 version 防重复回调 |
| 9 | **日志脱敏** | 日志打印完整请求参数 | 手机号、密码、地址等 PII 字段脱敏 |
| 10 | **配置外部化** | 密码、密钥写在 yml | 所有敏感配置走环境变量 `${...}` |
| 11 | **健康检查** | 无 | 加 `/actuator/health` + Docker healthcheck |
| 12 | **优雅关闭** | 默认 | `server.shutdown=graceful` + `spring.lifecycle.timeout-per-shutdown-phase=30s` |

---

## 🟢 P2 — 上线后迭代

| # | 项目 | 现状 | 改法 |
|---|------|------|------|
| 13 | **管理端操作日志** | 无审计 | AOP 切面记录 admin 增删改操作（谁/何时/做了什么） |
| 14 | **通知服务** | 无 | 下单/发货/退款通过短信或小程序模板消息通知 |
| 15 | **物流追踪** | 只有 ship/complete 状态 | 订单表加 `tracking_no`、`logistics_company` 字段 |
| 16 | **退款流程** | cancel 只还库存不退钱 | 对接支付退款接口，退款单表 |
| 17 | **数据导出** | admin 无导出 | 订单/商品列表支持 Excel 导出 |
| 18 | **商品评价审核** | 评价直接发布 | review 表加 `status=0` 待审核状态 |
| 19 | **搜索优化** | `LIKE '%keyword%'` | MySQL FULLTEXT 或 Elasticsearch |
| 20 | **图片 CDN** | 本地 `uploads/` 目录 | 对接阿里云 OSS / 七牛，CDN 加速 |
| 21 | **异常监控** | 无 | 接入 Sentry / 阿里云 ARMS |
| 22 | **前后端 E2E 测试** | 仅 10 个单元测试 | Playwright 覆盖核心流程 |

---

## 📊 改动量估算

| 优先级 | 文件数 | 工作量 |
|--------|--------|--------|
| P0 | ~8 个 | 3-5 天 |
| P1 | ~10 个 | 2-3 天 |
| P2 | ~15 个 | 5-7 天 |

---

## 🚀 建议上线路径

1. 先做完 **P0**（支付 + HTTPS + Redis + 限流）
2. 测试环境跑通完整购物流程（下单→支付→回调→发货→完成）
3. 做 **P1** 安全加固
4. 灰度 10% 流量 → 全量
5. P2 按周迭代
