-- 工单审批时间 / 创建人 + 审批操作历史表
USE saas_erp;

ALTER TABLE tickets
    ADD COLUMN creator_user_id BIGINT UNSIGNED NULL COMMENT '创建人用户ID' AFTER tenant_id,
    ADD COLUMN creator_name VARCHAR(64) NOT NULL DEFAULT '' COMMENT '创建人名称' AFTER creator_user_id,
    ADD COLUMN approved_at DATETIME NULL COMMENT '审批时间' AFTER updated_at;

CREATE TABLE IF NOT EXISTS ticket_approval_logs (
    log_id                  BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '日志ID',
    ticket_id               BIGINT UNSIGNED NOT NULL COMMENT '工单ID',
    tenant_id               BIGINT UNSIGNED NOT NULL COMMENT '租户ID',
    action                  VARCHAR(32)     NOT NULL COMMENT '操作：创建工单/发起审批/审批通过/审批驳回/开始操作/操作完毕',
    from_status             VARCHAR(32)     NULL COMMENT '原状态',
    to_status               VARCHAR(32)     NOT NULL COMMENT '新状态',
    operator_user_id        BIGINT UNSIGNED NULL COMMENT '操作人用户ID',
    operator_name           VARCHAR(64)     NOT NULL DEFAULT '' COMMENT '操作人名称',
    operator_account_type   VARCHAR(16)     NOT NULL DEFAULT '' COMMENT '操作人账号类型',
    remark                  VARCHAR(512)    NULL COMMENT '备注',
    created_at              DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '操作时间',
    PRIMARY KEY (log_id),
    KEY idx_ticket_id (ticket_id),
    KEY idx_tenant_id (tenant_id),
    KEY idx_created_at (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='工单审批操作历史';
