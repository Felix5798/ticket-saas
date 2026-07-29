# -*- coding: utf-8 -*-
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
    engine = create_engine(get_database_url())
    with engine.begin() as conn:
        conn.execute(
            text(
                """
                CREATE TABLE IF NOT EXISTS users (
                    user_id         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
                    email           VARCHAR(128)    NOT NULL,
                    password_hash   VARCHAR(128)    NOT NULL,
                    tenant_id       BIGINT UNSIGNED NOT NULL,
                    tenant_name     VARCHAR(128)    NOT NULL DEFAULT '',
                    account_type    VARCHAR(16)     NOT NULL DEFAULT 'SUB',
                    display_name    VARCHAR(64)     NOT NULL DEFAULT '',
                    status          VARCHAR(16)     NOT NULL DEFAULT 'ACTIVE',
                    created_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
                    updated_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                    PRIMARY KEY (user_id),
                    UNIQUE KEY uk_email (email),
                    KEY idx_tenant_id (tenant_id)
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4
                """
            )
        )

        if not column_exists(conn, "tickets", "tenant_id"):
            conn.execute(
                text(
                    "ALTER TABLE tickets ADD COLUMN tenant_id BIGINT UNSIGNED NULL "
                    "COMMENT 'tenant id' AFTER ticket_no"
                )
            )

        conn.execute(
            text(
                "UPDATE tickets SET tenant_id = merchant_id "
                "WHERE tenant_id IS NULL"
            )
        )
        conn.execute(text("ALTER TABLE tickets MODIFY COLUMN tenant_id BIGINT UNSIGNED NOT NULL"))

        idx = conn.execute(
            text(
                "SELECT COUNT(*) FROM information_schema.STATISTICS "
                "WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='tickets' AND INDEX_NAME='idx_tenant_id'"
            )
        ).scalar()
        if idx == 0:
            conn.execute(text("ALTER TABLE tickets ADD KEY idx_tenant_id (tenant_id)"))

        print("users/tickets tenant migration done")
        print("tickets sample", conn.execute(text(
            "SELECT ticket_id, tenant_id, merchant_id FROM tickets LIMIT 3"
        )).fetchall())


if __name__ == "__main__":
    main()
