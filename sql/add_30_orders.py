# -*- coding: utf-8 -*-
"""追加 30 条演示订单（多数可创建工单：已发货/已签收/已完结）。"""
from datetime import datetime, timedelta
from decimal import Decimal
from pathlib import Path
import sys

from sqlalchemy import create_engine, text

sys.path.insert(0, str(Path(__file__).resolve().parent))
from db_config import get_database_url
from seed_demo_data import MERCHANTS, SHOPS, SKUS

# 30 条：约 87% 可建工单（已发货仅补发，已签收/已完结全部类型）
STATUSES = (
    ["待付款"] * 2
    + ["待发货"] * 2
    + ["已发货"] * 8
    + ["已签收"] * 10
    + ["已完结"] * 8
)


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
    buyers = ["张三", "李四", "王五", "赵六", "陈七", "周八", "吴九", "郑十"]
    cities = [
        "浙江省杭州市西湖区文三路",
        "广东省深圳市南山区科技园南路",
        "上海市浦东新区张江路",
        "北京市朝阳区建国路",
        "江苏省南京市鼓楼区中山路",
        "四川省成都市武侯区天府大道",
        "湖北省武汉市江汉区解放大道",
        "重庆市渝中区民权路",
    ]

    with engine.connect() as conn:
        max_id = conn.execute(text("SELECT COALESCE(MAX(order_id), 10000) FROM orders")).scalar()
    start = int(max_id) + 1
    base_time = datetime(2026, 7, 1, 10, 0, 0)

    with engine.begin() as conn:
        for i in range(30):
            n = start + i
            order_id = n
            shop_id, shop_name, merchant_id, platform_id, platform_name = SHOPS[i % len(SHOPS)]
            merchant_name = MERCHANTS[merchant_id]
            buyer = buyers[i % len(buyers)]
            mobile = ("1%s%s" % (3 + (i % 7), 100000000 + n * 19))[:11]
            address = "%s%s号" % (cities[i % len(cities)], n)
            ordered_at = base_time + timedelta(hours=i * 3, minutes=(i * 11) % 60)
            order_status = STATUSES[i]

            n_items = 1 + (i % 3)
            chosen = [SKUS[(i + j) % len(SKUS)] for j in range(n_items)]
            amount = Decimal("0.00")
            item_rows = []
            for j, (sku_id, sku_name, parent_id, parent_name, price) in enumerate(chosen):
                qty = 1 if j == 0 else 1 + (i + j) % 2
                unit = Decimal(str(price))
                amount += unit * qty
                item_rows.append((sku_id, sku_name, parent_id, parent_name, qty, unit))

            shipping = Decimal("0.00") if amount >= 299 else Decimal(str(6 + (i % 4) * 2))

            conn.execute(
                text(
                    """
                    INSERT INTO orders (
                        order_id, amount, buyer_name, buyer_mobile, buyer_address,
                        merchant_id, merchant_name, shop_id, shop_name,
                        platform_id, platform_name,
                        ordered_at, order_status, pre_aftersale_status, reason, remark, shipping_fee
                    ) VALUES (
                        :order_id, :amount, :buyer_name, :buyer_mobile, :buyer_address,
                        :merchant_id, :merchant_name, :shop_id, :shop_name,
                        :platform_id, :platform_name,
                        :ordered_at, :order_status, NULL, NULL, NULL, :shipping_fee
                    )
                    """
                ),
                dict(
                    order_id=order_id,
                    amount=amount,
                    buyer_name=buyer,
                    buyer_mobile=mobile,
                    buyer_address=address,
                    merchant_id=merchant_id,
                    merchant_name=merchant_name,
                    shop_id=shop_id,
                    shop_name=shop_name,
                    platform_id=platform_id,
                    platform_name=platform_name,
                    ordered_at=ordered_at,
                    order_status=order_status,
                    shipping_fee=shipping,
                ),
            )

            for sku_id, sku_name, parent_id, parent_name, qty, unit in item_rows:
                conn.execute(
                    text(
                        """
                        INSERT INTO order_items (
                            order_id, sku_id, sku_name, parent_id, parent_name, quantity, unit_price
                        ) VALUES (
                            :order_id, :sku_id, :sku_name, :parent_id, :parent_name, :quantity, :unit_price
                        )
                        """
                    ),
                    dict(
                        order_id=order_id,
                        sku_id=sku_id,
                        sku_name=sku_name,
                        parent_id=parent_id,
                        parent_name=parent_name,
                        quantity=qty,
                        unit_price=unit,
                    ),
                )
        print("inserted orders", start, "-", start + 29)

    with engine.connect() as conn:
        print("orders=", conn.execute(text("SELECT COUNT(*) FROM orders")).scalar())
        rows = conn.execute(
            text(
                """
                SELECT order_status, COUNT(*) c FROM orders
                WHERE order_id BETWEEN :a AND :b
                GROUP BY order_status ORDER BY c DESC
                """
            ),
            {"a": start, "b": start + 29},
        ).all()
        for st, c in rows:
            print(" ", st, c)


if __name__ == "__main__":
    main()
