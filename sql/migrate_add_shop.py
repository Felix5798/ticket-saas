from pathlib import Path
import sys

from sqlalchemy import create_engine, text

sys.path.insert(0, str(Path(__file__).resolve().parent))
from db_config import get_database_url

DATABASE_URL = get_database_url()



def column_exists(conn, table, column):
    rows = conn.execute(
        text(
            "SELECT COUNT(*) FROM information_schema.COLUMNS "
            "WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME=:t AND COLUMN_NAME=:c"
        ),
        {"t": table, "c": column},
    ).scalar()
    return rows > 0


def main():
    engine = create_engine(DATABASE_URL)
    with engine.begin() as conn:
        for table in ("orders", "tickets"):
            if not column_exists(conn, table, "shop_id"):
                conn.execute(
                    text(
                        "ALTER TABLE %s ADD COLUMN shop_id BIGINT UNSIGNED NULL "
                        "COMMENT 'shop id' AFTER merchant_name" % table
                    )
                )
            if not column_exists(conn, table, "shop_name"):
                conn.execute(
                    text(
                        "ALTER TABLE %s ADD COLUMN shop_name VARCHAR(128) NOT NULL DEFAULT '' "
                        "COMMENT 'shop name' AFTER shop_id" % table
                    )
                )

            conn.execute(
                text(
                    "UPDATE %s SET "
                    "shop_id = merchant_id * 10 + platform_id, "
                    "shop_name = CONCAT(merchant_name, '-', platform_name) "
                    "WHERE shop_id IS NULL OR shop_name = ''" % table
                )
            )
            conn.execute(
                text(
                    "ALTER TABLE %s MODIFY COLUMN shop_id BIGINT UNSIGNED NOT NULL" % table
                )
            )

            idx = conn.execute(
                text(
                    "SELECT COUNT(*) FROM information_schema.STATISTICS "
                    "WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME=:t AND INDEX_NAME='idx_shop_id'"
                ),
                {"t": table},
            ).scalar()
            if idx == 0:
                conn.execute(text("ALTER TABLE %s ADD KEY idx_shop_id (shop_id)" % table))

        print("done")
        print(conn.execute(text(
            "SELECT order_id, merchant_id, merchant_name, shop_id, shop_name FROM orders LIMIT 3"
        )).fetchall())


if __name__ == "__main__":
    main()
