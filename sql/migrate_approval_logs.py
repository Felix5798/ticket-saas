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
        if not column_exists(conn, "tickets", "approved_at"):
            conn.execute(text(
                "ALTER TABLE tickets ADD COLUMN approved_at DATETIME NULL "
                "COMMENT 'approval time' AFTER updated_at"
            ))
        if not column_exists(conn, "tickets", "creator_user_id"):
            conn.execute(text(
                "ALTER TABLE tickets ADD COLUMN creator_user_id BIGINT UNSIGNED NULL "
                "COMMENT 'creator user id' AFTER tenant_id"
            ))
        if not column_exists(conn, "tickets", "creator_name"):
            conn.execute(text(
                "ALTER TABLE tickets ADD COLUMN creator_name VARCHAR(64) NOT NULL DEFAULT '' "
                "COMMENT 'creator name' AFTER creator_user_id"
            ))

        conn.execute(text(
            """
            CREATE TABLE IF NOT EXISTS ticket_approval_logs (
                log_id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
                ticket_id       BIGINT UNSIGNED NOT NULL,
                tenant_id       BIGINT UNSIGNED NOT NULL,
                action          VARCHAR(32)     NOT NULL,
                from_status     VARCHAR(32)     NULL,
                to_status       VARCHAR(32)     NOT NULL,
                operator_user_id BIGINT UNSIGNED NULL,
                operator_name   VARCHAR(64)     NOT NULL DEFAULT '',
                operator_account_type VARCHAR(16) NOT NULL DEFAULT '',
                remark          VARCHAR(512)    NULL,
                created_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
                PRIMARY KEY (log_id),
                KEY idx_ticket_id (ticket_id),
                KEY idx_tenant_id (tenant_id),
                KEY idx_created_at (created_at)
            ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4
            """
        ))

        # backfill creator for old tickets: use tenant MAIN user if exists
        conn.execute(text(
            """
            UPDATE tickets t
            LEFT JOIN users u ON u.tenant_id = t.tenant_id AND u.account_type = 'MAIN'
            SET t.creator_user_id = COALESCE(t.creator_user_id, u.user_id),
                t.creator_name = CASE
                    WHEN t.creator_name IS NULL OR t.creator_name = '' THEN COALESCE(u.display_name, '系统')
                    ELSE t.creator_name
                END
            WHERE t.creator_user_id IS NULL OR t.creator_name = ''
            """
        ))

        # seed timeline for existing tickets if empty
        count = conn.execute(text("SELECT COUNT(*) FROM ticket_approval_logs")).scalar()
        if count == 0:
            tickets = conn.execute(text(
                "SELECT ticket_id, tenant_id, ticket_status, creator_user_id, creator_name, created_at "
                "FROM tickets"
            )).mappings().all()
            for t in tickets:
                conn.execute(text(
                    """
                    INSERT INTO ticket_approval_logs (
                        ticket_id, tenant_id, action, from_status, to_status,
                        operator_user_id, operator_name, operator_account_type, remark, created_at
                    ) VALUES (
                        :ticket_id, :tenant_id, '创建工单', NULL, '已创建',
                        :operator_user_id, :operator_name, 'MAIN', '历史数据回填', :created_at
                    )
                    """
                ), {
                    "ticket_id": t["ticket_id"],
                    "tenant_id": t["tenant_id"],
                    "operator_user_id": t["creator_user_id"],
                    "operator_name": t["creator_name"] or "系统",
                    "created_at": t["created_at"],
                })
                if t["ticket_status"] and t["ticket_status"] != "已创建":
                    conn.execute(text(
                        """
                        INSERT INTO ticket_approval_logs (
                            ticket_id, tenant_id, action, from_status, to_status,
                            operator_user_id, operator_name, operator_account_type, remark
                        ) VALUES (
                            :ticket_id, :tenant_id, '状态迁移', '已创建', :to_status,
                            :operator_user_id, :operator_name, 'MAIN', '历史数据回填'
                        )
                        """
                    ), {
                        "ticket_id": t["ticket_id"],
                        "tenant_id": t["tenant_id"],
                        "to_status": t["ticket_status"],
                        "operator_user_id": t["creator_user_id"],
                        "operator_name": t["creator_name"] or "系统",
                    })

        print("done")
        print("tickets cols ok, logs=", conn.execute(text("SELECT COUNT(*) FROM ticket_approval_logs")).scalar())


if __name__ == "__main__":
    main()
