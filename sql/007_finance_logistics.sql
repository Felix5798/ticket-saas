-- 财务打款 + 物流发货
USE saas_erp;

CREATE TABLE IF NOT EXISTS finance_records (
    finance_id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '财务记录ID',
    tenant_id           BIGINT UNSIGNED NOT NULL COMMENT '租户ID',
    ticket_id           BIGINT UNSIGNED NOT NULL COMMENT '工单ID',
    ticket_no           VARCHAR(32)     NOT NULL COMMENT '工单号',
    order_id            BIGINT UNSIGNED NOT NULL COMMENT '订单ID',
    record_type         VARCHAR(32)     NOT NULL DEFAULT '打款' COMMENT '类型：打款',
    amount              DECIMAL(12, 2)  NOT NULL DEFAULT 0.00 COMMENT '金额',
    finance_status      VARCHAR(32)     NOT NULL DEFAULT '待打款' COMMENT '待打款/打款成功',
    paid_at             DATETIME        NULL COMMENT '打款时间',
    operator_user_id    BIGINT UNSIGNED NULL,
    operator_name       VARCHAR(64)     NOT NULL DEFAULT '',
    remark              VARCHAR(512)    NULL,
    created_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (finance_id),
    UNIQUE KEY uk_ticket_id (ticket_id),
    KEY idx_tenant_status (tenant_id, finance_status),
    KEY idx_order_id (order_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='财务打款记录';

CREATE TABLE IF NOT EXISTS logistics_shipments (
    shipment_id         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '发货记录ID',
    tenant_id           BIGINT UNSIGNED NOT NULL COMMENT '租户ID',
    ticket_id           BIGINT UNSIGNED NOT NULL COMMENT '工单ID',
    ticket_no           VARCHAR(32)     NOT NULL COMMENT '工单号',
    order_id            BIGINT UNSIGNED NOT NULL COMMENT '订单ID',
    record_type         VARCHAR(32)     NOT NULL DEFAULT '补发' COMMENT '类型：补发',
    shipment_status     VARCHAR(32)     NOT NULL DEFAULT '待发货' COMMENT '待发货/发货成功',
    shipped_at          DATETIME        NULL COMMENT '发货时间',
    operator_user_id    BIGINT UNSIGNED NULL,
    operator_name       VARCHAR(64)     NOT NULL DEFAULT '',
    remark              VARCHAR(512)    NULL,
    created_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (shipment_id),
    UNIQUE KEY uk_ticket_id (ticket_id),
    KEY idx_tenant_status (tenant_id, shipment_status),
    KEY idx_order_id (order_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='物流发货记录';
