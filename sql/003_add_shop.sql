-- 为订单/工单增加店铺字段（保留商户字段）
USE saas_erp;

ALTER TABLE orders
    ADD COLUMN shop_id BIGINT UNSIGNED NULL COMMENT '店铺ID' AFTER merchant_name,
    ADD COLUMN shop_name VARCHAR(128) NOT NULL DEFAULT '' COMMENT '店铺名称' AFTER shop_id;

ALTER TABLE tickets
    ADD COLUMN shop_id BIGINT UNSIGNED NULL COMMENT '店铺ID' AFTER merchant_name,
    ADD COLUMN shop_name VARCHAR(128) NOT NULL DEFAULT '' COMMENT '店铺名称' AFTER shop_id;

UPDATE orders
SET shop_id = merchant_id * 10 + platform_id,
    shop_name = CONCAT(merchant_name, '-', platform_name)
WHERE shop_id IS NULL OR shop_name = '';

UPDATE tickets
SET shop_id = merchant_id * 10 + platform_id,
    shop_name = CONCAT(merchant_name, '-', platform_name)
WHERE shop_id IS NULL OR shop_name = '';

ALTER TABLE orders
    MODIFY COLUMN shop_id BIGINT UNSIGNED NOT NULL,
    ADD KEY idx_shop_id (shop_id);

ALTER TABLE tickets
    MODIFY COLUMN shop_id BIGINT UNSIGNED NOT NULL,
    ADD KEY idx_shop_id (shop_id);
