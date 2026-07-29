# -*- coding: utf-8 -*-
"""Create finance_records and logistics_shipments tables."""
from pathlib import Path
import sys

from sqlalchemy import create_engine, text

sys.path.insert(0, str(Path(__file__).resolve().parent))
from db_config import get_database_url


def table_exists(conn, table):
    return conn.execute(
        text(
            "SELECT COUNT(*) FROM information_schema.TABLES "
            "WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME=:t"
        ),
        {"t": table},
    ).scalar() > 0


def main():
    engine = create_engine(
        get_database_url(),
        pool_pre_ping=True,
        connect_args={
            "connect_timeout": 10,
            "read_timeout": 60,
            "write_timeout": 60,
            "ssl_disabled": True,
        },
    )
    with engine.begin() as conn:
        if not table_exists(conn, "finance_records"):
            conn.execute(
                text(
                    """
                    CREATE TABLE finance_records (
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
                    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='财务打款记录'
                    """
                )
            )
            print("created finance_records")
        else:
            print("finance_records exists")

        if not table_exists(conn, "logistics_shipments"):
            conn.execute(
                text(
                    """
                    CREATE TABLE logistics_shipments (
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
                    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='物流发货记录'
                    """
                )
            )
            print("created logistics_shipments")
        else:
            print("logistics_shipments exists")


if __name__ == "__main__":
    main()
