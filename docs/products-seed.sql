-- Clear old products
DELETE FROM pms_product WHERE deleted = 0;

-- ============ 手机 (4) ============
INSERT INTO pms_product (category_id, name, sub_title, description, main_image, images, price, original_price, stock, sales, is_new, is_hot, status) VALUES
(4, '小米14 Pro', '骁龙8Gen3 | 徕卡光学镜头', '<p>第三代骁龙8处理器</p><p>6.73英寸2K AMOLED微曲屏</p><p>5000万徕卡光学三摄</p><p>120W有线+50W无线快充</p>', '/uploads/products/01-xiaomi14pro.jpg', '["/uploads/products/01-xiaomi14pro.jpg"]', 4999.00, 5299.00, 200, 1680, 1, 1, 1),
(4, 'iPhone 16 Pro', 'A18 Pro芯片 | 钛金属设计', '<p>A18 Pro仿生芯片</p><p>6.3英寸超视网膜XDR显示屏</p><p>4800万像素融合式摄像头</p><p>USB-C接口 支持USB 3</p>', '/uploads/products/02-iphone16pro.jpg', '["/uploads/products/02-iphone16pro.jpg"]', 7999.00, 8499.00, 150, 980, 1, 1, 1),
(4, '华为 Mate 60 Pro', '麒麟9000S | 卫星通话', '<p>麒麟9000S芯片</p><p>6.82英寸OLED曲面屏</p><p>5000万超光变主摄</p><p>卫星通话+北斗卫星消息</p>', '/uploads/products/03-huaweimate60.jpg', '["/uploads/products/03-huaweimate60.jpg"]', 6999.00, 7299.00, 100, 2340, 1, 1, 1),
(4, 'OPPO Find X7 Ultra', '哈苏影像大师 | 双潜望', '<p>骁龙8Gen3处理器</p><p>双潜望长焦四摄系统</p><p>哈苏专业人像模式</p><p>100W超级闪充</p>', '/uploads/products/04-oppofindx7.jpg', '["/uploads/products/04-oppofindx7.jpg"]', 5999.00, 6299.00, 180, 890, 0, 1, 1);

-- ============ 电脑 (4) ============
INSERT INTO pms_product (category_id, name, sub_title, description, main_image, images, price, original_price, stock, sales, is_new, is_hot, status) VALUES
(5, 'MacBook Pro 16', 'M3 Max芯片 | 16英寸XDR屏', '<p>M3 Max芯片 16核CPU+40核GPU</p><p>16.2英寸Liquid Retina XDR</p><p>32GB统一内存+1TB固态</p><p>最长22小时电池续航</p>', '/uploads/products/05-macbookpro.jpg', '["/uploads/products/05-macbookpro.jpg"]', 19999.00, 21499.00, 80, 320, 0, 1, 1),
(5, 'ThinkPad X1 Carbon', '商用旗舰 | 14英寸2.8K', '<p>酷睿Ultra 7处理器</p><p>14英寸2.8K OLED屏</p><p>32GB LPDDR5x内存</p><p>重仅1.09kg 轻薄便携</p>', '/uploads/products/06-thinkpadx1.jpg', '["/uploads/products/06-thinkpadx1.jpg"]', 10999.00, 11999.00, 60, 450, 1, 0, 1),
(5, '华为 MateBook X Pro', '3.1K OLED | 微绒机身', '<p>酷睿Ultra 9处理器</p><p>14.2英寸3.1K OLED原色屏</p><p>微绒金属机身设计</p><p>超级终端多设备协同</p>', '/uploads/products/07-matebookxpro.jpg', '["/uploads/products/07-matebookxpro.jpg"]', 11999.00, 12999.00, 50, 280, 1, 1, 1),
(5, 'ROG 幻16 Air', 'RTX4070 | 2.5K 240Hz', '<p>AMD锐龙9处理器</p><p>RTX 4070 8GB显卡</p><p>16英寸2.5K 240Hz屏幕</p><p>冰川散热架构3.0</p>', '/uploads/products/08-rogflow.jpg', '["/uploads/products/08-rogflow.jpg"]', 14999.00, 15999.00, 40, 180, 1, 1, 1);

-- ============ 耳机 (4) ============
INSERT INTO pms_product (category_id, name, sub_title, description, main_image, images, price, original_price, stock, sales, is_new, is_hot, status) VALUES
(6, 'AirPods Pro 2', 'H2芯片 | 主动降噪 | 自适应音频', '<p>Apple H2芯片 算力翻倍</p><p>2倍主动降噪深度</p><p>自适应透明模式</p><p>MagSafe充电盒 续航30小时</p>', '/uploads/products/09-airpodspro2.jpg', '["/uploads/products/09-airpodspro2.jpg"]', 1899.00, 1999.00, 500, 3200, 0, 1, 1),
(6, 'Sony WH-1000XM5', '降噪标杆 | 30h续航', '<p>集成处理器V1+QN1双芯降噪</p><p>30mm驱动单元高解析度音频</p><p>轻量化设计仅250g</p><p>快充3分钟播放3小时</p>', '/uploads/products/10-sonywh1000xm5.jpg', '["/uploads/products/10-sonywh1000xm5.jpg"]', 2499.00, 2999.00, 300, 1850, 0, 1, 1),
(6, 'Bose QC45', '消噪耳罩 | 24h续航', '<p>TriPort声学结构</p><p>主动消噪+通透模式</p><p>24小时超长续航</p><p>舒适记忆海绵耳罩</p>', '/uploads/products/11-boseqc45.jpg', '["/uploads/products/11-boseqc45.jpg"]', 2299.00, 2499.00, 200, 980, 0, 0, 1),
(6, 'Samsung Galaxy Buds3', '360音效 | IP57防水', '<p>Galaxy AI智能降噪</p><p>360度环绕音效</p><p>IP57级防水防尘</p><p>无线充电 续航29小时</p>', '/uploads/products/12-galaxybuds3.jpg', '["/uploads/products/12-galaxybuds3.jpg"]', 1299.00, 1499.00, 400, 650, 1, 0, 1);

-- ============ 男装 (4) ============
INSERT INTO pms_product (category_id, name, sub_title, description, main_image, images, price, original_price, stock, sales, is_new, is_hot, status) VALUES
(7, '男士商务POLO衫', '纯棉免烫 | 修身版型', '<p>100%新疆精梳长绒棉</p><p>免烫工艺 水洗不皱</p><p>修身版型 商务休闲两穿</p><p>四色可选 尺码M-3XL</p>', '/uploads/products/13-polo-shirt.jpg', '["/uploads/products/13-polo-shirt.jpg"]', 299.00, 399.00, 800, 5600, 0, 1, 1),
(7, '男士修身牛仔裤', '弹力舒适 | 经典版型', '<p>98%棉+2%氨纶微弹面料</p><p>经典五袋款设计</p><p>中腰直筒 显瘦修腿</p><p>多色可选 四季可穿</p>', '/uploads/products/14-jeans.jpg', '["/uploads/products/14-jeans.jpg"]', 359.00, 459.00, 600, 3200, 1, 1, 1),
(7, '男士轻薄羽绒服', '90%白鹅绒 | 可收纳', '<p>90%白鹅绒填充</p><p>20D超轻防撕裂面料</p><p>可收纳至收纳袋 方便携带</p><p>立领设计防风保暖</p>', '/uploads/products/15-jacket.jpg', '["/uploads/products/15-jacket.jpg"]', 699.00, 899.00, 300, 1200, 0, 0, 1),
(7, '男士纯棉圆领T恤', '230g重磅棉 | 不变形', '<p>230g/㎡重磅新疆棉</p><p>双纱编织 久洗不变形</p><p>宽松版型 百搭基础款</p><p>12色可选 尺码S-4XL</p>', '/uploads/products/16-tshirt.jpg', '["/uploads/products/16-tshirt.jpg"]', 129.00, 169.00, 1500, 8900, 1, 1, 1);

-- ============ 女装 (4) ============
INSERT INTO pms_product (category_id, name, sub_title, description, main_image, images, price, original_price, stock, sales, is_new, is_hot, status) VALUES
(8, '法式碎花连衣裙', '雪纺面料 | 收腰显瘦', '<p>轻盈雪纺印花面料</p><p>法式复古方领设计</p><p>高腰A字裙摆 遮肉显瘦</p><p>四色碎花可选</p>', '/uploads/products/17-dress-floral.jpg', '["/uploads/products/17-dress-floral.jpg"]', 399.00, 499.00, 500, 4200, 1, 1, 1),
(8, '真丝飘带衬衫', '100%桑蚕丝 | 垂感优雅', '<p>100%6A级桑蚕丝</p><p>领口飘带蝴蝶结设计</p><p>珍珠光泽质感</p><p>五色可选 通勤百搭</p>', '/uploads/products/18-blouse.jpg', '["/uploads/products/18-blouse.jpg"]', 599.00, 799.00, 300, 1800, 0, 1, 1),
(8, '高腰A字半身裙', '西装面料 | 显瘦百搭', '<p>TR西装面料 挺括有型</p><p>高腰设计 拉长腿部比例</p><p>隐形侧拉链 穿着平整</p><p>黑/灰/卡其三色</p>', '/uploads/products/19-skirt.jpg', '["/uploads/products/19-skirt.jpg"]', 259.00, 329.00, 400, 2500, 1, 0, 1),
(8, '针织V领开衫', '羊毛混纺 | 慵懒风', '<p>30%羊毛+70%腈纶混纺</p><p>V领设计 修饰脸型</p><p>纽扣门襟 可当外套</p><p>6色可选 春秋必备</p>', '/uploads/products/20-cardigan.jpg', '["/uploads/products/20-cardigan.jpg"]', 329.00, 429.00, 350, 2100, 0, 1, 1);

-- ============ 零食 (4) ============
INSERT INTO pms_product (category_id, name, sub_title, description, main_image, images, price, original_price, stock, sales, is_new, is_hot, status) VALUES
(9, '坚果零食大礼包', '8袋装 | 年货送礼', '<p>碧根果+夏威夷果+腰果+核桃</p><p>炭烧腰果+多味花生+瓜子仁+开心果</p><p>独立小包装 新鲜锁味</p><p>精美礼盒装 送礼体面</p>', '/uploads/products/21-nuts.jpg', '["/uploads/products/21-nuts.jpg"]', 99.00, 149.00, 2000, 15000, 0, 1, 1),
(9, '进口薯片组合装', '8口味 | 原切土豆', '<p>8种人气口味混合装</p><p>原切土豆片 非膨化</p><p>独立小包 方便分享</p><p>保质期9个月</p>', '/uploads/products/22-chips.jpg', '["/uploads/products/22-chips.jpg"]', 69.90, 89.90, 1500, 8900, 1, 1, 1),
(9, '比利时黑巧克力', '72%可可 | 丝滑醇厚', '<p>比利时进口可可豆</p><p>72%可可含量 微苦回甘</p><p>独立包装 随时享用</p><p>礼盒装 520g</p>', '/uploads/products/23-chocolate.jpg', '["/uploads/products/23-chocolate.jpg"]', 128.00, 168.00, 800, 4500, 0, 0, 1),
(9, '内蒙风干牛肉干', '原切整条 | 独立包装', '<p>内蒙古草原黄牛肉</p><p>传统风干工艺 肉质紧实</p><p>原味/麻辣/孜然三味可选</p><p>500g量贩装</p>', '/uploads/products/24-beef-jerky.jpg', '["/uploads/products/24-beef-jerky.jpg"]', 89.00, 119.00, 1000, 6200, 0, 1, 1);

-- ============ 饮料 (4) ============
INSERT INTO pms_product (category_id, name, sub_title, description, main_image, images, price, original_price, stock, sales, is_new, is_hot, status) VALUES
(10, '元气森林苏打气泡水', '0糖0脂0卡 | 12瓶装', '<p>白桃味苏打气泡水</p><p>0糖0脂0卡路里</p><p>赤藓糖醇天然代糖</p><p>480ml×12瓶整箱</p>', '/uploads/products/25-sparkling.jpg', '["/uploads/products/25-sparkling.jpg"]', 49.90, 59.90, 3000, 22000, 0, 0, 1),
(10, '明前西湖龙井', '特级 | 2026新茶', '<p>西湖核心产区明前采摘</p><p>特级一芽一叶嫩芽</p><p>豆香浓郁 回甘持久</p><p>100g铁罐装 送礼体面</p>', '/uploads/products/26-green-tea.jpg', '["/uploads/products/26-green-tea.jpg"]', 268.00, 368.00, 500, 2800, 1, 1, 1),
(10, '冷萃咖啡液', '12颗装 | 3秒即溶', '<p>哥伦比亚精品阿拉比卡豆</p><p>低温冷萃 20小时慢速萃取</p><p>3秒即溶 冷水/牛奶均可</p><p>12颗×30ml装 随身便携</p>', '/uploads/products/27-coffee.jpg', '["/uploads/products/27-coffee.jpg"]', 79.00, 99.00, 1200, 6800, 1, 1, 1),
(10, '泰国进口椰子水', '100%纯椰汁 | 24瓶', '<p>泰国Nam Hom香水椰</p><p>100%纯天然无添加</p><p>富含电解质 运动补水</p><p>330ml×24瓶整箱</p>', '/uploads/products/28-coconut.jpg', '["/uploads/products/28-coconut.jpg"]', 89.00, 119.00, 2000, 9500, 0, 0, 1);
