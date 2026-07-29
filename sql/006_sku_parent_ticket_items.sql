-- SKU 父体字段 + 工单多明细关联
USE saas_erp;

CREATE TABLE IF NOT EXISTS skus (
    sku_id          VARCHAR(64)     NOT NULL COMMENT 'SKU ID',
    sku_name        VARCHAR(255)    NOT NULL DEFAULT '' COMMENT 'SKU名称',
    parent_id       VARCHAR(64)     NULL COMMENT '父体ID（SPU）',
    parent_name     VARCHAR(255)    NULL COMMENT '父体名称',
    created_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (sku_id),
    KEY idx_parent_id (parent_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='SKU表';

-- order_items 增加父体字段（若不存在请用 migrate 脚本）
-- ALTER TABLE order_items
--   ADD COLUMN parent_id VARCHAR(64) NULL COMMENT '父体ID' AFTER sku_name,
--   ADD COLUMN parent_name VARCHAR(255) NULL COMMENT '父体名称' AFTER parent_id;

CREATE TABLE IF NOT EXISTS ticket_items (
    ticket_item_id  BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '工单明细ID',
    ticket_id       BIGINT UNSIGNED NOT NULL COMMENT '工单ID',
    order_item_id   BIGINT UNSIGNED NOT NULL COMMENT '订单明细ID',
    sku_id          VARCHAR(64)     NOT NULL DEFAULT '' COMMENT 'SKU ID',
    sku_name        VARCHAR(255)    NOT NULL DEFAULT '' COMMENT 'SKU名称',
    parent_id       VARCHAR(64)     NULL COMMENT '父体ID',
    parent_name     VARCHAR(255)    NULL COMMENT '父体名称',
    quantity        INT UNSIGNED    NOT NULL DEFAULT 1 COMMENT '数量',
    unit_price      DECIMAL(12, 2)  NOT NULL DEFAULT 0.00 COMMENT '单价',
    amount          DECIMAL(12, 2)  NOT NULL DEFAULT 0.00 COMMENT '关联SKU金额=数量*单价',
    created_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (ticket_item_id),
    UNIQUE KEY uk_ticket_order_item (ticket_id, order_item_id),
    KEY idx_ticket_id (ticket_id),
    KEY idx_order_item_id (order_item_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='工单关联SKU明细';
