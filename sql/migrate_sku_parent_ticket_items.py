# -*- coding: utf-8 -*-
"""Add parent fields to skus/order_items, create ticket_items, backfill."""
from pathlib import Path
import sys

from sqlalchemy import create_engine, text

sys.path.insert(0, str(Path(__file__).resolve().parent))
from db_config import get_database_url


PARENT_MAP = {
    "SKU-TEE-WHT-M": ("SPU-TEE", "纯棉短袖T恤"),
    "SKU-TEE-BLK-L": ("SPU-TEE", "纯棉短袖T恤"),
    "SKU-PANTS-BLK-L": ("SPU-PANTS", "休闲阔腿裤"),
    "SKU-DRESS-RED-S": ("SPU-DRESS", "碎花连衣裙"),
    "SKU-HOODIE-GRY-XL": ("SPU-HOODIE", "连帽卫衣"),
    "SKU-JKT-NVY-M": ("SPU-JKT", "轻薄羽绒服"),
    "SKU-SHIRT-BLU-M": ("SPU-SHIRT", "牛津纺衬衫"),
    "SKU-SOCK-WHT": ("SPU-SOCK", "运动短袜"),
    "SKU-JEANS-BLU-30": ("SPU-JEANS", "直筒牛仔裤"),
    "SKU-COAT-BEG-M": ("SPU-COAT", "风衣外套"),
}


def column_exists(conn, table, column):
    return conn.execute(
        text(
            "SELECT COUNT(*) FROM information_schema.COLUMNS "
            "WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME=:t AND COLUMN_NAME=:c"
        ),
        {"t": table, "c": column},
    ).scalar() > 0


def table_exists(conn, table):
    return conn.execute(
        text(
            "SELECT COUNT(*) FROM information_schema.TABLES "
            "WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME=:t"
        ),
        {"t": table},
    ).scalar() > 0


def main():
    engine = create_engine(get_database_url())
    with engine.begin() as conn:
        conn.execute(
            text(
                """
                CREATE TABLE IF NOT EXISTS skus (
                    sku_id          VARCHAR(64)     NOT NULL COMMENT 'SKU ID',
                    sku_name        VARCHAR(255)    NOT NULL DEFAULT '' COMMENT 'SKU名称',
                    parent_id       VARCHAR(64)     NULL COMMENT '父体ID（SPU）',
                    parent_name     VARCHAR(255)    NULL COMMENT '父体名称',
                    created_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
                    updated_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
                    PRIMARY KEY (sku_id),
                    KEY idx_parent_id (parent_id)
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='SKU表'
                """
            )
        )

        if not column_exists(conn, "order_items", "parent_id"):
            conn.execute(
                text(
                    "ALTER TABLE order_items "
                    "ADD COLUMN parent_id VARCHAR(64) NULL COMMENT '父体ID' AFTER sku_name, "
                    "ADD COLUMN parent_name VARCHAR(255) NULL COMMENT '父体名称' AFTER parent_id"
                )
            )

        conn.execute(
            text(
                """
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
                    created_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
                    PRIMARY KEY (ticket_item_id),
                    UNIQUE KEY uk_ticket_order_item (ticket_id, order_item_id),
                    KEY idx_ticket_id (ticket_id),
                    KEY idx_order_item_id (order_item_id)
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='工单关联SKU明细'
                """
            )
        )

        # backfill order_items parent
        rows = conn.execute(text("SELECT order_item_id, sku_id, sku_name FROM order_items")).mappings().all()
        for row in rows:
            parent_id, parent_name = PARENT_MAP.get(row["sku_id"], (None, None))
            if parent_id is None:
                # fallback: strip last segment as variant
                parts = str(row["sku_id"]).split("-")
                parent_id = "-".join(parts[:2]) if len(parts) >= 2 else row["sku_id"]
                parent_name = str(row["sku_name"]).split(" ")[0] if row["sku_name"] else parent_id
            conn.execute(
                text(
                    "UPDATE order_items SET parent_id=:pid, parent_name=:pname "
                    "WHERE order_item_id=:id AND (parent_id IS NULL OR parent_id='')"
                ),
                {"pid": parent_id, "pname": parent_name, "id": row["order_item_id"]},
            )

        # upsert skus from order_items
        sku_rows = conn.execute(
            text(
                "SELECT sku_id, MAX(sku_name) AS sku_name, MAX(parent_id) AS parent_id, "
                "MAX(parent_name) AS parent_name FROM order_items GROUP BY sku_id"
            )
        ).mappings().all()
        for s in sku_rows:
            conn.execute(
                text(
                    """
                    INSERT INTO skus (sku_id, sku_name, parent_id, parent_name)
                    VALUES (:sku_id, :sku_name, :parent_id, :parent_name)
                    ON DUPLICATE KEY UPDATE
                        sku_name=VALUES(sku_name),
                        parent_id=VALUES(parent_id),
                        parent_name=VALUES(parent_name)
                    """
                ),
                dict(s),
            )

        # migrate existing ticket.order_item_id -> ticket_items
        legacy = conn.execute(
            text(
                """
                SELECT t.ticket_id, t.order_item_id, oi.sku_id, oi.sku_name,
                       oi.parent_id, oi.parent_name, oi.quantity, oi.unit_price
                FROM tickets t
                INNER JOIN order_items oi ON oi.order_item_id = t.order_item_id
                WHERE t.order_item_id IS NOT NULL
                """
            )
        ).mappings().all()
        for row in legacy:
            conn.execute(
                text(
                    """
                    INSERT IGNORE INTO ticket_items (
                        ticket_id, order_item_id, sku_id, sku_name,
                        parent_id, parent_name, quantity, unit_price
                    ) VALUES (
                        :ticket_id, :order_item_id, :sku_id, :sku_name,
                        :parent_id, :parent_name, :quantity, :unit_price
                    )
                    """
                ),
                dict(row),
            )

        print(
            "skus=",
            conn.execute(text("SELECT COUNT(*) FROM skus")).scalar(),
            "ticket_items=",
            conn.execute(text("SELECT COUNT(*) FROM ticket_items")).scalar(),
            "order_items_with_parent=",
            conn.execute(
                text("SELECT COUNT(*) FROM order_items WHERE parent_id IS NOT NULL")
            ).scalar(),
        )


if __name__ == "__main__":
    main()
