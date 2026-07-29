-- 客服工单表 + 样例数据
USE saas_erp;

DROP TABLE IF EXISTS tickets;

CREATE TABLE tickets (
    ticket_id           BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '工单ID',
    ticket_no           VARCHAR(32)     NOT NULL COMMENT '工单编号',
    order_id            BIGINT UNSIGNED NOT NULL COMMENT '关联订单ID',
    order_item_id       BIGINT UNSIGNED NULL COMMENT '关联订单明细ID（可选）',
    ticket_type         VARCHAR(32)     NOT NULL COMMENT '工单类型：打款/瑕疵/补发/退货',
    ticket_status       VARCHAR(32)     NOT NULL DEFAULT '待处理' COMMENT '工单状态',
    reason              VARCHAR(255)    NULL COMMENT '原因',
    remark              VARCHAR(512)    NULL COMMENT '备注',
    amount              DECIMAL(12, 2)  NULL COMMENT '打款/退款金额（打款类使用）',
    handler_name        VARCHAR(64)     NULL COMMENT '处理人',
    merchant_id         BIGINT UNSIGNED NOT NULL COMMENT '商户ID',
    merchant_name       VARCHAR(128)    NOT NULL DEFAULT '' COMMENT '商户名称',
    platform_id         INT UNSIGNED    NOT NULL COMMENT '平台ID',
    platform_name       VARCHAR(64)     NOT NULL DEFAULT '' COMMENT '平台名称',
    buyer_name          VARCHAR(64)     NOT NULL DEFAULT '' COMMENT '买家姓名',
    created_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (ticket_id),
    UNIQUE KEY uk_ticket_no (ticket_no),
    KEY idx_order_id (order_id),
    KEY idx_ticket_type (ticket_type),
    KEY idx_ticket_status (ticket_status),
    KEY idx_created_at (created_at),
    CONSTRAINT fk_tickets_order
        FOREIGN KEY (order_id) REFERENCES orders (order_id)
        ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='客服工单表';

INSERT INTO tickets (
    ticket_id, ticket_no, order_id, order_item_id, ticket_type, ticket_status,
    reason, remark, amount, handler_name,
    merchant_id, merchant_name, platform_id, platform_name, buyer_name
) VALUES
(1, 'TK20260729001', 10003, 4, '瑕疵', '处理中',
 '尺码不合适/有线头', '待确认换货还是退款', NULL, '客服小王',
 2002, '潮流服饰专营店', 3, '小红书', '王五'),
(2, 'TK20260729002', 10002, 3, '补发', '待处理',
 '少发一件', '补发同款红色S', NULL, NULL,
 2001, '优衣仓旗舰店', 2, '抖音', '李四'),
(3, 'TK20260729003', 10004, 5, '打款', '已完成',
 '质量问题赔付', '已打款到支付宝', 50.00, '客服小李',
 2002, '潮流服饰专营店', 4, '视频号', '赵六'),
(4, 'TK20260729004', 10005, 6, '退货', '待处理',
 '不想要了', '待买家寄回', 129.00, NULL,
 2001, '优衣仓旗舰店', 1, '淘宝', '陈七');
