# -*- coding: utf-8 -*-
"""Add amount column to ticket_items and backfill."""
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
        if not column_exists(conn, "ticket_items", "amount"):
            conn.execute(
                text(
                    "ALTER TABLE ticket_items "
                    "ADD COLUMN amount DECIMAL(12,2) NOT NULL DEFAULT 0.00 "
                    "COMMENT '关联SKU金额=数量*单价' AFTER unit_price"
                )
            )
            print("added ticket_items.amount")
        else:
            print("ticket_items.amount already exists")

        conn.execute(
            text(
                "UPDATE ticket_items "
                "SET amount = ROUND(quantity * unit_price, 2) "
                "WHERE amount IS NULL OR amount = 0"
            )
        )
        print(
            "backfilled=",
            conn.execute(text("SELECT COUNT(*) FROM ticket_items")).scalar(),
        )


if __name__ == "__main__":
    main()
