# -*- coding: utf-8 -*-
"""
重建演示数据：100 条订单 + 明细 + 8 条工单
- 保留商户字段
- 增加店铺字段：一个商户可在多平台开多个店铺
状态关系：
- 工单已创建/审批中 -> 订单售后中
- 工单操作完毕 -> 订单已完成
"""
from datetime import datetime, timedelta
from decimal import Decimal
from pathlib import Path
import sys

from sqlalchemy import create_engine, text

sys.path.insert(0, str(Path(__file__).resolve().parent))
from db_config import get_database_url

DATABASE_URL = get_database_url()


# merchant_id -> merchant_name
MERCHANTS = {
    2001: "优衣仓商户",
    2002: "潮流服饰商户",
    2003: "森系女装商户",
    2004: "男士商务商户",
}

# (shop_id, shop_name, merchant_id, platform_id, platform_name)
SHOPS = [
    (20011, "优衣仓淘宝旗舰店", 2001, 1, "淘宝"),
    (20012, "优衣仓抖音官方店", 2001, 2, "抖音"),
    (20023, "潮流服饰小红书店", 2002, 3, "小红书"),
    (20024, "潮流服饰视频号店", 2002, 4, "视频号"),
    (20031, "森系女装淘宝店", 2003, 1, "淘宝"),
    (20032, "森系女装抖音店", 2003, 2, "抖音"),
    (20043, "男士商务小红书店", 2004, 3, "小红书"),
    (20044, "男士商务视频号店", 2004, 4, "视频号"),
]


def main():
    engine = create_engine(DATABASE_URL)

    buyers = [
        "张三", "李四", "王五", "赵六", "陈七", "周八", "吴九", "郑十",
        "孙十一", "钱十二", "冯十三", "褚十四", "卫十五", "蒋十六", "沈十七", "韩十八",
        "杨十九", "朱二十",
    ]
    cities = [
        "浙江省杭州市西湖区文三路",
        "广东省深圳市南山区科技园",
        "上海市浦东新区张江路",
        "北京市朝阳区建国路",
        "江苏省南京市鼓楼区中山路",
        "四川省成都市武侯区天府大道",
        "湖北省武汉市江汉区解放大道",
        "重庆市渝中区民权路",
    ]
    skus = [
        ("SKU-TEE-WHT-M", "纯棉短袖T恤 白色 M", 99),
        ("SKU-TEE-BLK-L", "纯棉短袖T恤 黑色 L", 99),
        ("SKU-PANTS-BLK-L", "休闲阔腿裤 黑色 L", 200),
        ("SKU-DRESS-RED-S", "碎花连衣裙 红色 S", 229),
        ("SKU-HOODIE-GRY-XL", "连帽卫衣 灰色 XL", 168),
        ("SKU-JKT-NVY-M", "轻薄羽绒服 藏青 M", 520),
        ("SKU-SHIRT-BLU-M", "牛津纺衬衫 蓝色 M", 129),
        ("SKU-SOCK-WHT", "运动短袜 白色 均码", 30),
        ("SKU-JEANS-BLU-30", "直筒牛仔裤 蓝色 30", 189),
        ("SKU-COAT-BEG-M", "风衣外套 米色 M", 359),
    ]

    ticket_orders = {
        10001: ("售后中", "退货申请中"),
        10002: ("售后中", "瑕疵审批中"),
        10003: ("售后中", "少发补发中"),
        10004: ("售后中", "赔付审批中"),
        10005: ("已完成", "退货已完结"),
        10006: ("已完成", "赔付已完成"),
        10007: ("售后中", "瑕疵待操作"),
        10008: ("售后中", "补发操作中"),
    }

    tickets_def = [
        (10001, "退货", "已创建", "尺码不合适", "待买家寄回", 199.00, None),
        (10002, "瑕疵", "审批中", "衣领有线头/轻微污渍", "质检确认中", None, "客服小王"),
        (10003, "补发", "已创建", "少发一件配件", "待仓库出库", None, None),
        (10004, "打款", "审批中", "物流延误补偿", "财务审核中", 20.00, "客服小李"),
        (10005, "退货", "操作完毕", "七天无理由退货", "已退款到原路", 168.00, "客服小王"),
        (10006, "打款", "操作完毕", "质量问题赔付", "已打款到支付宝", 50.00, "客服小李"),
        (10007, "瑕疵", "审批完毕", "色差申诉", "待开始操作", None, "客服小赵"),
        (10008, "补发", "操作中", "漏发同款", "仓库补发中", None, "客服小钱"),
    ]

    with engine.begin() as conn:
        conn.execute(text("SET FOREIGN_KEY_CHECKS=0"))
        conn.execute(text("TRUNCATE TABLE tickets"))
        conn.execute(text("TRUNCATE TABLE order_items"))
        conn.execute(text("TRUNCATE TABLE orders"))
        conn.execute(text("SET FOREIGN_KEY_CHECKS=1"))

        base_time = datetime(2026, 6, 1, 9, 0, 0)
        first_item_by_order = {}

        for i in range(1, 101):
            order_id = 10000 + i
            shop_id, shop_name, merchant_id, platform_id, platform_name = SHOPS[(i - 1) % len(SHOPS)]
            merchant_name = MERCHANTS[merchant_id]
            buyer = buyers[(i - 1) % len(buyers)]
            mobile = ("1%s%s" % (3 + (i % 7), 100000000 + i * 17))[:11]
            address = "%s%s号" % (cities[(i - 1) % len(cities)], i)
            ordered_at = base_time + timedelta(hours=i * 5, minutes=(i * 7) % 60)

            if order_id in ticket_orders:
                order_status, remark = ticket_orders[order_id]
                reason = remark
            else:
                r = (i * 37) % 100
                if r < 30:
                    order_status = "待发货"
                elif r < 70:
                    order_status = "已发货"
                else:
                    order_status = "已完成"
                reason = None
                remark = None

            n_items = 1 + (i % 3)
            chosen = [skus[(i + j) % len(skus)] for j in range(n_items)]
            amount = Decimal("0.00")
            item_rows = []
            for j, (sku_id, sku_name, price) in enumerate(chosen):
                qty = 1 if j == 0 else 1 + (i + j) % 2
                unit = Decimal(str(price))
                amount += unit * qty
                item_rows.append((sku_id, sku_name, qty, unit))

            shipping = Decimal("0.00") if amount >= 299 else Decimal(str(6 + (i % 4) * 2))
            if order_status == "待发货" and i % 5 == 0:
                reason = reason or "缺货待补"

            conn.execute(
                text(
                    """
                    INSERT INTO orders (
                        order_id, amount, buyer_name, buyer_mobile, buyer_address,
                        merchant_id, merchant_name, shop_id, shop_name,
                        platform_id, platform_name,
                        ordered_at, order_status, reason, remark, shipping_fee
                    ) VALUES (
                        :order_id, :amount, :buyer_name, :buyer_mobile, :buyer_address,
                        :merchant_id, :merchant_name, :shop_id, :shop_name,
                        :platform_id, :platform_name,
                        :ordered_at, :order_status, :reason, :remark, :shipping_fee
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
                    reason=reason,
                    remark=remark,
                    shipping_fee=shipping,
                ),
            )

            for sku_id, sku_name, qty, unit in item_rows:
                conn.execute(
                    text(
                        """
                        INSERT INTO order_items (order_id, sku_id, sku_name, quantity, unit_price)
                        VALUES (:order_id, :sku_id, :sku_name, :quantity, :unit_price)
                        """
                    ),
                    dict(
                        order_id=order_id,
                        sku_id=sku_id,
                        sku_name=sku_name,
                        quantity=qty,
                        unit_price=unit,
                    ),
                )

            item_id = conn.execute(
                text("SELECT MIN(order_item_id) FROM order_items WHERE order_id=:oid"),
                {"oid": order_id},
            ).scalar()
            first_item_by_order[order_id] = item_id

        for idx, (oid, ttype, tstatus, reason, remark, amount, handler) in enumerate(tickets_def, start=1):
            o = conn.execute(
                text(
                    """
                    SELECT merchant_id, merchant_name, shop_id, shop_name,
                           platform_id, platform_name, buyer_name
                    FROM orders WHERE order_id=:oid
                    """
                ),
                {"oid": oid},
            ).mappings().first()
            ticket_no = "TK20260729%03d" % idx
            conn.execute(
                text(
                    """
                    INSERT INTO tickets (
                        ticket_id, ticket_no, tenant_id, order_id, order_item_id, ticket_type, ticket_status,
                        reason, remark, amount, handler_name,
                        merchant_id, merchant_name, shop_id, shop_name,
                        platform_id, platform_name, buyer_name
                    ) VALUES (
                        :ticket_id, :ticket_no, :tenant_id, :order_id, :order_item_id, :ticket_type, :ticket_status,
                        :reason, :remark, :amount, :handler_name,
                        :merchant_id, :merchant_name, :shop_id, :shop_name,
                        :platform_id, :platform_name, :buyer_name
                    )
                    """
                ),
                dict(
                    ticket_id=idx,
                    ticket_no=ticket_no,
                    tenant_id=o["merchant_id"],
                    order_id=oid,
                    order_item_id=first_item_by_order[oid],
                    ticket_type=ttype,
                    ticket_status=tstatus,
                    reason=reason,
                    remark=remark,
                    amount=amount,
                    handler_name=handler,
                    merchant_id=o["merchant_id"],
                    merchant_name=o["merchant_name"],
                    shop_id=o["shop_id"],
                    shop_name=o["shop_name"],
                    platform_id=o["platform_id"],
                    platform_name=o["platform_name"],
                    buyer_name=o["buyer_name"],
                ),
            )

        print("orders=", conn.execute(text("SELECT COUNT(*) FROM orders")).scalar())
        print("items=", conn.execute(text("SELECT COUNT(*) FROM order_items")).scalar())
        print("tickets=", conn.execute(text("SELECT COUNT(*) FROM tickets")).scalar())
        print(conn.execute(text(
            "SELECT order_id, merchant_name, shop_id, shop_name FROM orders LIMIT 4"
        )).fetchall())


if __name__ == "__main__":
    main()
