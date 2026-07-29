-- 用户表 + 工单租户字段
USE saas_erp;

CREATE TABLE IF NOT EXISTS users (
    user_id         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '用户ID',
    email           VARCHAR(128)    NOT NULL COMMENT '企业邮箱',
    password_hash   VARCHAR(128)    NOT NULL COMMENT '密码哈希',
    tenant_id       BIGINT UNSIGNED NOT NULL COMMENT '租户ID',
    tenant_name     VARCHAR(128)    NOT NULL DEFAULT '' COMMENT '租户名称',
    account_type    VARCHAR(16)     NOT NULL DEFAULT 'SUB' COMMENT '账号类型：MAIN主账号/SUB子账号',
    display_name    VARCHAR(64)     NOT NULL DEFAULT '' COMMENT '显示名称',
    status          VARCHAR(16)     NOT NULL DEFAULT 'ACTIVE' COMMENT '状态',
    created_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (user_id),
    UNIQUE KEY uk_email (email),
    KEY idx_tenant_id (tenant_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='租户用户表';

-- 工单增加租户ID（若已存在则跳过，由迁移脚本处理）
-- ALTER TABLE tickets ADD COLUMN tenant_id BIGINT UNSIGNED NULL COMMENT '租户ID' AFTER ticket_no;
