-- 租户审批设置（主账号可配置）
USE saas_erp;

CREATE TABLE IF NOT EXISTS tenant_approval_settings (
    tenant_id              BIGINT UNSIGNED NOT NULL COMMENT '租户ID',
    sub_can_approve        TINYINT(1)      NOT NULL DEFAULT 0 COMMENT '是否允许子账号自行审批',
    defect_main_required   TINYINT(1)      NOT NULL DEFAULT 1 COMMENT '瑕疵：是否启用主账号审批（按金额阈值）',
    defect_threshold       DECIMAL(12, 2)  NOT NULL DEFAULT 0.00 COMMENT '瑕疵：关联SKU金额大于该值需主账号审批',
    reship_main_required   TINYINT(1)      NOT NULL DEFAULT 1 COMMENT '补发：是否启用主账号审批（按金额阈值）',
    reship_threshold       DECIMAL(12, 2)  NOT NULL DEFAULT 0.00 COMMENT '补发：关联SKU金额大于该值需主账号审批',
    payment_main_required  TINYINT(1)      NOT NULL DEFAULT 1 COMMENT '打款：是否启用主账号审批（按金额阈值）',
    payment_threshold      DECIMAL(12, 2)  NOT NULL DEFAULT 0.00 COMMENT '打款：打款金额大于该值需主账号审批',
    created_at             DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at             DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (tenant_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='租户工单审批设置';
