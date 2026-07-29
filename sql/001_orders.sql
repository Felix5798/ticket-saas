-- 订单与订单明细建表 + 样例数据
-- 库: saas_erp
-- 注意: order 为 MySQL 保留字，表名使用 orders / order_items

USE saas_erp;

DROP TABLE IF EXISTS order_items;
DROP TABLE IF EXISTS orders;

CREATE TABLE orders (
    order_id            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '订单ID',
    amount              DECIMAL(12, 2)  NOT NULL DEFAULT 0.00 COMMENT '订单金额',
    buyer_name          VARCHAR(64)     NOT NULL DEFAULT '' COMMENT '买家姓名',
    buyer_mobile        VARCHAR(32)     NOT NULL DEFAULT '' COMMENT '买家手机号',
    buyer_address       VARCHAR(512)    NOT NULL DEFAULT '' COMMENT '买家地址',
    merchant_id         BIGINT UNSIGNED NOT NULL COMMENT '商户ID',
    merchant_name       VARCHAR(128)    NOT NULL DEFAULT '' COMMENT '商户名称',
    platform_id         INT UNSIGNED    NOT NULL COMMENT '平台ID',
    platform_name       VARCHAR(64)     NOT NULL DEFAULT '' COMMENT '平台名称',
    ordered_at          DATETIME        NOT NULL COMMENT '下单时间',
    order_status        VARCHAR(32)     NOT NULL DEFAULT '待发货' COMMENT '订单状态：待付款/待发货/已发货/已签收/售后中/已完结',
    pre_aftersale_status VARCHAR(32)    NULL COMMENT '进入售后中之前的订单状态',
    reason              VARCHAR(255)    NULL COMMENT '原因',
    remark              VARCHAR(512)    NULL COMMENT '备注',
    shipping_fee        DECIMAL(12, 2)  NOT NULL DEFAULT 0.00 COMMENT '物流费用',
    created_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (order_id),
    KEY idx_merchant_id (merchant_id),
    KEY idx_platform_id (platform_id),
    KEY idx_ordered_at (ordered_at),
    KEY idx_order_status (order_status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单表';

CREATE TABLE order_items (
    order_item_id       BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '订单明细ID',
    order_id            BIGINT UNSIGNED NOT NULL COMMENT '订单ID',
    sku_id              VARCHAR(64)     NOT NULL COMMENT 'SKU ID',
    sku_name            VARCHAR(255)    NOT NULL DEFAULT '' COMMENT 'SKU名称',
    parent_id           VARCHAR(64)     NULL COMMENT '父体ID（SPU）',
    parent_name         VARCHAR(255)    NULL COMMENT '父体名称',
    quantity            INT UNSIGNED    NOT NULL DEFAULT 1 COMMENT '数量',
    unit_price          DECIMAL(12, 2)  NOT NULL DEFAULT 0.00 COMMENT '单价',
    created_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (order_item_id),
    KEY idx_order_id (order_id),
    KEY idx_sku_id (sku_id),
    KEY idx_parent_id (parent_id),
    CONSTRAINT fk_order_items_order
        FOREIGN KEY (order_id) REFERENCES orders (order_id)
        ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单明细表';

-- 样例订单
INSERT INTO orders (
    order_id, amount, buyer_name, buyer_mobile, buyer_address,
    merchant_id, merchant_name, platform_id, platform_name,
    ordered_at, order_status, reason, remark, shipping_fee
) VALUES
(10001, 299.00, '张三', '13800001111', '浙江省杭州市西湖区文三路100号',
 2001, '优衣仓旗舰店', 1, '淘宝',
 '2026-07-20 10:15:00', '待发货', NULL, '尽快发货', 0.00),
(10002, 458.00, '李四', '13900002222', '广东省深圳市南山区科技园南路8号',
 2001, '优衣仓旗舰店', 2, '抖音',
 '2026-07-21 14:30:00', '已发货', NULL, NULL, 12.00),
(10003, 168.00, '王五', '13700003333', '上海市浦东新区张江路66号',
 2002, '潮流服饰专营店', 3, '小红书',
 '2026-07-22 09:05:00', '售后中', '尺码不合适', '申请换货', 8.00),
(10004, 520.00, '赵六', '13600004444', '北京市朝阳区建国路88号',
 2002, '潮流服饰专营店', 4, '视频号',
 '2026-07-23 16:40:00', '已完成', NULL, '好评返现', 0.00),
(10005, 189.00, '陈七', '13500005555', '江苏省南京市鼓楼区中山路12号',
 2001, '优衣仓旗舰店', 1, '淘宝',
 '2026-07-24 11:20:00', '待发货', '缺货延期', '等补货后再发', 10.00);

-- 样例明细
INSERT INTO order_items (
    order_item_id, order_id, sku_id, sku_name, quantity, unit_price
) VALUES
(1, 10001, 'SKU-TEE-WHT-M', '纯棉短袖T恤 白色 M', 1, 99.00),
(2, 10001, 'SKU-PANTS-BLK-L', '休闲阔腿裤 黑色 L', 1, 200.00),
(3, 10002, 'SKU-DRESS-RED-S', '碎花连衣裙 红色 S', 2, 229.00),
(4, 10003, 'SKU-HOODIE-GRY-XL', '连帽卫衣 灰色 XL', 1, 168.00),
(5, 10004, 'SKU-JKT-NVY-M', '轻薄羽绒服 藏青 M', 1, 520.00),
(6, 10005, 'SKU-SHIRT-BLU-M', '牛津纺衬衫 蓝色 M', 1, 129.00),
(7, 10005, 'SKU-SOCK-WHT', '运动短袜 白色 均码', 2, 30.00);
