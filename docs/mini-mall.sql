-- ============================================
-- Mini Mall Database Schema v1.0
-- MySQL 8.0+
-- ============================================

CREATE DATABASE IF NOT EXISTS mini_mall
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_unicode_ci;
USE mini_mall;

-- ============================================
-- 1. User (ums_user)
-- ============================================
DROP TABLE IF EXISTS ums_user;
CREATE TABLE ums_user (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '用户ID',
    username    VARCHAR(32)  NOT NULL COMMENT '用户名',
    password    VARCHAR(128) NOT NULL COMMENT '密码(BCrypt)',
    phone       VARCHAR(16)  DEFAULT NULL COMMENT '手机号',
    email       VARCHAR(64)  DEFAULT NULL COMMENT '邮箱',
    avatar      VARCHAR(256) DEFAULT NULL COMMENT '头像URL',
    nickname    VARCHAR(32)  DEFAULT NULL COMMENT '昵称',
    gender      TINYINT      DEFAULT 0 COMMENT '性别 0未知 1男 2女',
    status      TINYINT      DEFAULT 1 COMMENT '状态 1正常 0禁用',
    role        VARCHAR(16)  DEFAULT 'USER' COMMENT '角色 USER/ADMIN',
    last_login_time DATETIME DEFAULT NULL COMMENT '最后登录时间',
    create_time DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted     TINYINT      DEFAULT 0 COMMENT '逻辑删除 1已删除',
    PRIMARY KEY (id),
    UNIQUE KEY uk_username (username),
    KEY idx_phone (phone)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

-- ============================================
-- 2. Category (pms_category)
-- ============================================
DROP TABLE IF EXISTS pms_category;
CREATE TABLE pms_category (
    id          BIGINT      NOT NULL AUTO_INCREMENT COMMENT '分类ID',
    parent_id   BIGINT      DEFAULT 0 COMMENT '父分类ID，0为根',
    name        VARCHAR(32) NOT NULL COMMENT '分类名称',
    level       TINYINT     DEFAULT 1 COMMENT '层级 1/2/3',
    sort        INT         DEFAULT 0 COMMENT '排序',
    icon        VARCHAR(128) DEFAULT NULL COMMENT '图标URL',
    status      TINYINT     DEFAULT 1 COMMENT '状态 1启用 0禁用',
    create_time DATETIME    DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME    DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted     TINYINT     DEFAULT 0,
    PRIMARY KEY (id),
    KEY idx_parent_id (parent_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商品分类表';

-- ============================================
-- 3. Product (pms_product)
-- ============================================
DROP TABLE IF EXISTS pms_product;
CREATE TABLE pms_product (
    id            BIGINT        NOT NULL AUTO_INCREMENT COMMENT '商品ID',
    category_id   BIGINT        NOT NULL COMMENT '分类ID',
    name          VARCHAR(128)  NOT NULL COMMENT '商品名称',
    sub_title     VARCHAR(256)  DEFAULT NULL COMMENT '副标题',
    description   TEXT          DEFAULT NULL COMMENT '商品描述',
    detail        MEDIUMTEXT    DEFAULT NULL COMMENT '商品详情(HTML)',
    main_image    VARCHAR(256)  DEFAULT NULL COMMENT '主图URL',
    images        JSON          DEFAULT NULL COMMENT '轮播图JSON数组',
    price         DECIMAL(10,2) NOT NULL COMMENT '价格',
    original_price DECIMAL(10,2) DEFAULT NULL COMMENT '原价',
    stock         INT           DEFAULT 0 COMMENT '总库存',
    sales         INT           DEFAULT 0 COMMENT '销量',
    status        TINYINT       DEFAULT 1 COMMENT '状态 1上架 0下架',
    is_new        TINYINT       DEFAULT 0 COMMENT '是否新品',
    is_hot        TINYINT       DEFAULT 0 COMMENT '是否热卖',
    version       INT           DEFAULT 1 COMMENT '乐观锁版本号',
    create_time   DATETIME      DEFAULT CURRENT_TIMESTAMP,
    update_time   DATETIME      DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted       TINYINT       DEFAULT 0,
    PRIMARY KEY (id),
    KEY idx_category_id (category_id),
    KEY idx_name (name),
    FULLTEXT KEY ft_name_desc (name, description)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商品表';

-- ============================================
-- 4. SKU (pms_sku)
-- ============================================
DROP TABLE IF EXISTS pms_sku;
CREATE TABLE pms_sku (
    id          BIGINT        NOT NULL AUTO_INCREMENT COMMENT 'SKU ID',
    product_id  BIGINT        NOT NULL COMMENT '商品ID',
    name        VARCHAR(64)   NOT NULL COMMENT 'SKU名称(规格描述)',
    spec        JSON          DEFAULT NULL COMMENT '规格JSON，如{"颜色":"黑","尺寸":"XL"}',
    price       DECIMAL(10,2) NOT NULL COMMENT 'SKU价格',
    stock       INT           DEFAULT 0 COMMENT 'SKU库存',
    status      TINYINT       DEFAULT 1 COMMENT '状态 1启用 0禁用',
    create_time DATETIME      DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME      DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted     TINYINT       DEFAULT 0,
    PRIMARY KEY (id),
    KEY idx_product_id (product_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='SKU表';

-- ============================================
-- 5. Cart Item (oms_cart_item)
-- ============================================
DROP TABLE IF EXISTS oms_cart_item;
CREATE TABLE oms_cart_item (
    id          BIGINT   NOT NULL AUTO_INCREMENT COMMENT '购物车项ID',
    user_id     BIGINT   NOT NULL COMMENT '用户ID',
    product_id  BIGINT   NOT NULL COMMENT '商品ID',
    sku_id      BIGINT   DEFAULT NULL COMMENT 'SKU ID',
    quantity    INT      DEFAULT 1 COMMENT '数量',
    checked     TINYINT  DEFAULT 1 COMMENT '是否选中 1是 0否',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_sku (user_id, sku_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='购物车表';

-- ============================================
-- 6. Order (oms_order)
-- ============================================
DROP TABLE IF EXISTS oms_order;
CREATE TABLE oms_order (
    id              BIGINT        NOT NULL AUTO_INCREMENT COMMENT '订单ID',
    order_no        VARCHAR(32)   NOT NULL COMMENT '订单号',
    user_id         BIGINT        NOT NULL COMMENT '用户ID',
    total_amount    DECIMAL(10,2) NOT NULL COMMENT '商品总金额',
    discount_amount DECIMAL(10,2) DEFAULT 0 COMMENT '优惠金额',
    pay_amount      DECIMAL(10,2) NOT NULL COMMENT '实付金额',
    coupon_id       BIGINT        DEFAULT NULL COMMENT '使用的优惠券ID',
    user_coupon_id  BIGINT        DEFAULT NULL COMMENT '使用的用户优惠券ID(sms_user_coupon.id)',
    seckill_product_id BIGINT     DEFAULT NULL COMMENT '秒杀商品ID(sms_seckill_product.id), 非秒杀单为NULL',
    status          TINYINT       DEFAULT 0 COMMENT '订单状态 -1已取消 0待付款 1已付款 2已发货 3已完成',
    receiver_name   VARCHAR(32)   DEFAULT NULL COMMENT '收货人',
    receiver_phone  VARCHAR(16)   DEFAULT NULL COMMENT '收货电话',
    receiver_address VARCHAR(256) DEFAULT NULL COMMENT '收货地址',
    payment_time    DATETIME      DEFAULT NULL COMMENT '支付时间',
    delivery_time   DATETIME      DEFAULT NULL COMMENT '发货时间',
    finish_time     DATETIME      DEFAULT NULL COMMENT '完成时间',
    tracking_no     VARCHAR(64)   DEFAULT NULL COMMENT '物流单号',
    logistics_company VARCHAR(32) DEFAULT NULL COMMENT '物流公司',
    version         INT           DEFAULT 1 COMMENT '乐观锁版本号',
    create_time     DATETIME      DEFAULT CURRENT_TIMESTAMP,
    update_time     DATETIME      DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted         TINYINT       DEFAULT 0,
    PRIMARY KEY (id),
    UNIQUE KEY uk_order_no (order_no),
    KEY idx_user_id (user_id),
    KEY idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单表';

-- ============================================
-- 7. Order Item (oms_order_item)
-- ============================================
DROP TABLE IF EXISTS oms_order_item;
CREATE TABLE oms_order_item (
    id            BIGINT        NOT NULL AUTO_INCREMENT COMMENT '订单项ID',
    order_id      BIGINT        NOT NULL COMMENT '订单ID',
    product_id    BIGINT        NOT NULL COMMENT '商品ID',
    sku_id        BIGINT        DEFAULT NULL COMMENT 'SKU ID',
    product_name  VARCHAR(128)  NOT NULL COMMENT '商品名称(快照)',
    product_image VARCHAR(256)  DEFAULT NULL COMMENT '商品主图(快照)',
    price         DECIMAL(10,2) NOT NULL COMMENT '成交单价',
    quantity      INT           NOT NULL COMMENT '数量',
    total_amount  DECIMAL(10,2) NOT NULL COMMENT '小计',
    create_time   DATETIME      DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_order_id (order_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单明细表';

-- ============================================
-- 8. Coupon (sms_coupon)
-- ============================================
DROP TABLE IF EXISTS sms_coupon;
CREATE TABLE sms_coupon (
    id             BIGINT        NOT NULL AUTO_INCREMENT COMMENT '优惠券ID',
    name           VARCHAR(64)   NOT NULL COMMENT '优惠券名称',
    type           TINYINT       NOT NULL COMMENT '类型 1满减 2折扣',
    value          DECIMAL(10,2) NOT NULL COMMENT '优惠值(满减金额或折扣率)',
    min_amount     DECIMAL(10,2) DEFAULT 0 COMMENT '最低消费金额',
    total_count    INT           NOT NULL COMMENT '发放总数',
    received_count INT           DEFAULT 0 COMMENT '已领取数',
    used_count     INT           DEFAULT 0 COMMENT '已使用数',
    start_time     DATETIME      NOT NULL COMMENT '开始时间',
    end_time       DATETIME      NOT NULL COMMENT '结束时间',
    status         TINYINT       DEFAULT 1 COMMENT '状态 1启用 0禁用',
    create_time    DATETIME      DEFAULT CURRENT_TIMESTAMP,
    update_time    DATETIME      DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted        TINYINT       DEFAULT 0,
    PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='优惠券表';

-- ============================================
-- 9. User Coupon (sms_user_coupon)
-- ============================================
DROP TABLE IF EXISTS sms_user_coupon;
CREATE TABLE sms_user_coupon (
    id          BIGINT   NOT NULL AUTO_INCREMENT COMMENT '用户优惠券ID',
    user_id     BIGINT   NOT NULL COMMENT '用户ID',
    coupon_id   BIGINT   NOT NULL COMMENT '优惠券ID',
    status      TINYINT  DEFAULT 0 COMMENT '状态 0未使用 1已使用 2已过期',
    used_time   DATETIME DEFAULT NULL COMMENT '使用时间',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_coupon (user_id, coupon_id),
    KEY idx_user_id (user_id),
    KEY idx_coupon_id (coupon_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户优惠券表';

-- ============================================
-- 10. Seckill Session (sms_seckill_session)
-- ============================================
DROP TABLE IF EXISTS sms_seckill_session;
CREATE TABLE sms_seckill_session (
    id          BIGINT      NOT NULL AUTO_INCREMENT COMMENT '场次ID',
    name        VARCHAR(64) NOT NULL COMMENT '场次名称',
    start_time  DATETIME    NOT NULL COMMENT '开始时间',
    end_time    DATETIME    NOT NULL COMMENT '结束时间',
    status      TINYINT     DEFAULT 1 COMMENT '状态 1启用 0禁用',
    create_time DATETIME    DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME    DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted     TINYINT     DEFAULT 0,
    PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='秒杀场次表';

-- ============================================
-- 11. Seckill Product (sms_seckill_product)
-- ============================================
DROP TABLE IF EXISTS sms_seckill_product;
CREATE TABLE sms_seckill_product (
    id              BIGINT        NOT NULL AUTO_INCREMENT COMMENT '秒杀商品ID',
    session_id      BIGINT        NOT NULL COMMENT '场次ID',
    product_id      BIGINT        NOT NULL COMMENT '商品ID',
    sku_id          BIGINT        DEFAULT NULL COMMENT 'SKU ID',
    seckill_price   DECIMAL(10,2) NOT NULL COMMENT '秒杀价',
    stock           INT           NOT NULL COMMENT '秒杀库存',
    limit_per_user  INT           DEFAULT 1 COMMENT '每人限购数量',
    status          TINYINT       DEFAULT 1 COMMENT '状态',
    create_time     DATETIME      DEFAULT CURRENT_TIMESTAMP,
    update_time     DATETIME      DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted         TINYINT       DEFAULT 0,
    PRIMARY KEY (id),
    KEY idx_session_id (session_id),
    KEY idx_product_id (product_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='秒杀商品表';

-- ============================================
-- 12. Review (pms_review)
-- ============================================
DROP TABLE IF EXISTS pms_review;
CREATE TABLE pms_review (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '评价ID',
    user_id     BIGINT       NOT NULL COMMENT '用户ID',
    product_id  BIGINT       NOT NULL COMMENT '商品ID',
    order_id    BIGINT       NOT NULL COMMENT '订单ID',
    rating      TINYINT      NOT NULL COMMENT '评分 1-5',
    content     VARCHAR(512) DEFAULT NULL COMMENT '评价内容',
    images      JSON         DEFAULT NULL COMMENT '评价图片JSON',
    status      TINYINT      DEFAULT 1 COMMENT '状态 1显示 0隐藏',
    create_time DATETIME     DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted     TINYINT      DEFAULT 0,
    PRIMARY KEY (id),
    KEY idx_product_id (product_id),
    KEY idx_user_id (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商品评价表';

-- ============================================
-- Test Data
-- ============================================

-- Admin user (password: admin123, BCrypt encoded - $2a$ encoded by BCryptPasswordEncoder)
-- Note: DataInitializer creates/resets these users on first boot with proper BCrypt hashes
INSERT INTO ums_user (username, password, phone, email, nickname, role, status)
VALUES ('admin', '$2a$10$placeholder_will_be_replaced_by_DataInitializer', '13800000000', 'admin@minimall.com', 'Admin', 'ADMIN', 1);

-- Normal user (password: user123)
INSERT INTO ums_user (username, password, phone, email, nickname, role, status)
VALUES ('testuser', '$2a$10$placeholder_will_be_replaced_by_DataInitializer', '13900000001', 'test@minimall.com', 'TestUser', 'USER', 1);

-- Categories
INSERT INTO pms_category (id, parent_id, name, level, sort) VALUES
(1, 0, '电子产品', 1, 1),
(2, 0, '服装鞋帽', 1, 2),
(3, 0, '食品饮料', 1, 3),
(4, 1, '手机', 2, 1),
(5, 1, '电脑', 2, 2),
(6, 1, '耳机', 2, 3),
(7, 2, '男装', 2, 1),
(8, 2, '女装', 2, 2),
(9, 3, '零食', 2, 1),
(10, 3, '饮料', 2, 2);

-- Products (main_image using picsum.photos for real stock-like images)
INSERT INTO pms_product (category_id, name, sub_title, description, main_image, price, original_price, stock, sales, is_new, is_hot, images) VALUES
(4, '小米14 Pro', '骁龙8Gen3旗舰手机', '<p>徕卡光学镜头，骁龙8Gen3处理器</p><p>6.73英寸 2K AMOLED 微曲屏，120Hz LTPO</p><p>5000万像素徕卡主摄 + 5000万超广角 + 5000万长焦</p>', 'https://picsum.photos/seed/xiaomi14/400/400', 4999.00, 5299.00, 200, 1680, 1, 1, '["https://picsum.photos/seed/xiaomi14-2/400/400","https://picsum.photos/seed/xiaomi14-3/400/400"]'),
(4, 'iPhone 16 Pro', 'Apple旗舰手机', '<p>A18 Pro芯片，钛金属设计</p><p>6.3英寸 Super Retina XDR，ProMotion 120Hz</p><p>4800万像素主摄系统</p>', 'https://picsum.photos/seed/iphone16/400/400', 7999.00, 8499.00, 150, 980, 1, 1, '["https://picsum.photos/seed/iphone16-2/400/400"]'),
(5, 'MacBook Pro 16', 'M3 Max芯片笔记本', '<p>M3 Max芯片，16核CPU + 40核GPU</p><p>16.2英寸 Liquid Retina XDR显示屏</p><p>32GB统一内存 + 1TB固态硬盘</p>', 'https://picsum.photos/seed/macbook/400/400', 19999.00, 21499.00, 80, 320, 0, 1, '["https://picsum.photos/seed/macbook-2/400/400"]'),
(6, 'AirPods Pro 2', '主动降噪耳机', '<p>Apple H2芯片，自适应音频</p><p>主动降噪 + 通透模式 + 自适应均衡</p><p>MagSafe充电盒，续航30小时</p>', 'https://picsum.photos/seed/airpods/400/400', 1899.00, 1999.00, 500, 3200, 0, 1, '["https://picsum.photos/seed/airpods-2/400/400"]'),
(7, '男士商务POLO衫', '纯棉修身短袖', '<p>100%新疆精梳棉，亲肤透气</p><p>修身版型，商务休闲两穿</p><p>多色可选：白/黑/深蓝/灰</p>', 'https://picsum.photos/seed/polo/400/400', 299.00, 399.00, 800, 5600, 1, 0, '["https://picsum.photos/seed/polo-2/400/400"]'),
(8, '女士碎花连衣裙', '夏季新款收腰长裙', '<p>法式复古碎花印花</p><p>轻盈雪纺面料，透气飘逸</p><p>高腰A字裙摆，修饰身材</p>', 'https://picsum.photos/seed/dress/400/400', 399.00, 499.00, 600, 4200, 1, 1, '["https://picsum.photos/seed/dress-2/400/400"]'),
(9, '三只松鼠坚果大礼包', '零食年货礼盒', '<p>碧根果120g + 夏威夷果150g + 腰果100g</p><p>炭烧腰果80g + 多味花生180g</p><p>8袋独立包装，新鲜锁味</p>', 'https://picsum.photos/seed/nuts/400/400', 99.00, 149.00, 2000, 15000, 0, 1, '["https://picsum.photos/seed/nuts-2/400/400"]'),
(10, '元气森林气泡水', '0糖0脂0卡', '<p>白桃味苏打气泡水</p><p>0糖0脂0卡，畅饮无负担</p><p>480ml×12瓶整箱装</p>', 'https://picsum.photos/seed/drink/400/400', 49.90, 59.90, 3000, 22000, 0, 0, '["https://picsum.photos/seed/drink-2/400/400"]');

-- SKUs
INSERT INTO pms_sku (product_id, name, spec, price, stock) VALUES
(1, '小米14 Pro 12+256GB 黑色', '{"颜色":"黑色","内存":"12+256GB"}', 4999.00, 80),
(1, '小米14 Pro 12+256GB 白色', '{"颜色":"白色","内存":"12+256GB"}', 4999.00, 70),
(1, '小米14 Pro 16+512GB 黑色', '{"颜色":"黑色","内存":"16+512GB"}', 5499.00, 50),
(2, 'iPhone 16 Pro 128GB 原色', '{"颜色":"原色钛金属","存储":"128GB"}', 7999.00, 60),
(2, 'iPhone 16 Pro 256GB 蓝色', '{"颜色":"蓝色钛金属","存储":"256GB"}', 8999.00, 50),
(2, 'iPhone 16 Pro 512GB 白色', '{"颜色":"白色钛金属","存储":"512GB"}', 10999.00, 40);

-- Coupon
INSERT INTO sms_coupon (name, type, value, min_amount, total_count, received_count, start_time, end_time) VALUES
('新人满100减20', 1, 20.00, 100.00, 1000, 45, '2026-01-01 00:00:00', '2026-12-31 23:59:59'),
('满500减50', 1, 50.00, 500.00, 500, 128, '2026-08-01 00:00:00', '2026-08-31 23:59:59'),
('全场9折券', 2, 0.90, 0.00, 200, 56, '2026-08-01 00:00:00', '2026-08-31 23:59:59');

-- Seckill session + product (dates auto-extend by DataInitializer on boot)
INSERT INTO sms_seckill_session (id, name, start_time, end_time) VALUES
(1, '今日秒杀专场', DATE_ADD(NOW(), INTERVAL -1 HOUR), DATE_ADD(NOW(), INTERVAL 3 HOUR));

INSERT INTO sms_seckill_product (session_id, product_id, seckill_price, stock, limit_per_user) VALUES
(1, 1, 3999.00, 20, 1),
(1, 2, 6999.00, 10, 1),
(1, 4, 1499.00, 30, 2);
