# -*- coding: utf-8 -*-
"""Add pre_aftersale_status and remap order statuses."""
from pathlib import Path
import sys

from sqlalchemy import create_engine, text

sys.path.insert(0, str(Path(__file__).resolve().parent))
from db_config import get_database_url


def column_exists(conn, table, column):
    return conn.execute(
        text(
            "SELECT COUNT(*) FROM information_schema.COLUMNS "
            "WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME=:t AND COLUMN_NAME=:c"
        ),
        {"t": table, "c": column},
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
        if not column_exists(conn, "orders", "pre_aftersale_status"):
            conn.execute(
                text(
                    "ALTER TABLE orders "
                    "ADD COLUMN pre_aftersale_status VARCHAR(32) NULL "
                    "COMMENT '进入售后中之前的订单状态' AFTER order_status"
                )
            )
            print("added orders.pre_aftersale_status")
        else:
            print("pre_aftersale_status exists")

        # remap legacy statuses
        mapping = [
            ("已完成", "已完结"),
            ("已完成", "已完结"),  # noop safe
        ]
        updated = conn.execute(
            text("UPDATE orders SET order_status='已完结' WHERE order_status='已完成'")
        ).rowcount
        print("remapped 已完成->已完结", updated)

        # 售后中且无 pre 状态的，默认回到已签收
        conn.execute(
            text(
                "UPDATE orders SET pre_aftersale_status='已签收' "
                "WHERE order_status='售后中' AND (pre_aftersale_status IS NULL OR pre_aftersale_status='')"
            )
        )
        print(
            "status counts=",
            conn.execute(
                text("SELECT order_status, COUNT(*) FROM orders GROUP BY order_status")
            ).fetchall(),
        )


if __name__ == "__main__":
    main()
