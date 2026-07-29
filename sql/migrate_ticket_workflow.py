# -*- coding: utf-8 -*-
"""Migrate legacy ticket statuses to new workflow statuses."""
from pathlib import Path
import sys

from sqlalchemy import create_engine, text

sys.path.insert(0, str(Path(__file__).resolve().parent))
from db_config import get_database_url


def main():
    engine = create_engine(get_database_url())
    mapping = [
        ("待处理", "已创建"),
        ("处理中", "审批中"),
        ("已完成", "操作完毕"),
        ("已关闭", "操作完毕"),
    ]
    with engine.begin() as conn:
        for old, new in mapping:
            result = conn.execute(
                text("UPDATE tickets SET ticket_status=:new WHERE ticket_status=:old"),
                {"old": old, "new": new},
            )
            print("update %s -> %s, rows=%s" % (old, new, result.rowcount))
        rows = conn.execute(
            text("SELECT ticket_status, COUNT(*) FROM tickets GROUP BY ticket_status")
        ).fetchall()
        print("status counts:", rows)


if __name__ == "__main__":
    main()
