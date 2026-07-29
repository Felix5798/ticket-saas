# -*- coding: utf-8 -*-
"""
重建演示数据：130 条订单 + 明细 + 8 条工单
使用短事务 + DELETE（避免 TRUNCATE 元数据锁把远端库卡死）
"""
# 订单状态偏可建工单：已发货/已签收/已完结 占多数
from datetime import datetime, timedelta
from decimal import Decimal
from pathlib import Path
import sys

from sqlalchemy import create_engine, text

sys.path.insert(0, str(Path(__file__).resolve().parent))
from db_config import get_database_url

MERCHANTS = {
    2001: "优衣仓商户",
    2002: "潮流服饰商户",
    2003: "森系女装商户",
    2004: "男士商务商户",
}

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

SKUS = [
    ("SKU-TEE-WHT-M", "纯棉短袖T恤 白色 M", "SPU-TEE", "纯棉短袖T恤", 99),
    ("SKU-TEE-BLK-L", "纯棉短袖T恤 黑色 L", "SPU-TEE", "纯棉短袖T恤", 99),
    ("SKU-PANTS-BLK-L", "休闲阔腿裤 黑色 L", "SPU-PANTS", "休闲阔腿裤", 200),
    ("SKU-DRESS-RED-S", "碎花连衣裙 红色 S", "SPU-DRESS", "碎花连衣裙", 229),
    ("SKU-HOODIE-GRY-XL", "连帽卫衣 灰色 XL", "SPU-HOODIE", "连帽卫衣", 168),
    ("SKU-JKT-NVY-M", "轻薄羽绒服 藏青 M", "SPU-JKT", "轻薄羽绒服", 520),
    ("SKU-SHIRT-BLU-M", "牛津纺衬衫 蓝色 M", "SPU-SHIRT", "牛津纺衬衫", 129),
    ("SKU-SOCK-WHT", "运动短袜 白色 均码", "SPU-SOCK", "运动短袜", 30),
    ("SKU-JEANS-BLU-30", "直筒牛仔裤 蓝色 30", "SPU-JEANS", "直筒牛仔裤", 189),
    ("SKU-COAT-BEG-M", "风衣外套 米色 M", "SPU-COAT", "风衣外套", 359),
]

TICKET_ORDERS = {
    10001: ("售后中", "瑕疵申请中", "已签收"),
    10002: ("售后中", "瑕疵审批中", "已签收"),
    10003: ("已发货", "少发补发中", None),
    10004: ("售后中", "赔付审批中", "已签收"),
    10005: ("已完结", "打款已完结", None),
    10006: ("已完结", "赔付已完成", None),
    10007: ("售后中", "瑕疵待操作", "已签收"),
    10008: ("售后中", "补发操作中", "已签收"),
}

TICKETS_DEF = [
    (10001, "瑕疵", "已创建", "尺码不合适", "待确认处理方案", 199.00, None),
    (10002, "瑕疵", "审批中", "衣领有线头/轻微污渍", "质检确认中", None, "客服小王"),
    (10003, "补发", "已创建", "少发一件配件", "待仓库出库", None, None),
    (10004, "打款", "审批中", "物流延误补偿", "财务审核中", 20.00, "客服小李"),
    (10005, "打款", "操作完毕", "质量问题赔付", "已退款到原路", 168.00, "客服小王"),
    (10006, "打款", "操作完毕", "质量问题赔付", "已打款到支付宝", 50.00, "客服小李"),
    (10007, "瑕疵", "审批完毕", "色差申诉", "待开始操作", None, "客服小赵"),
    (10008, "补发", "操作中", "漏发同款", "仓库补发中", None, "客服小钱"),
]


def make_engine():
    return create_engine(
        get_database_url(),
        pool_pre_ping=True,
        connect_args={
            "connect_timeout": 10,
            "read_timeout": 60,
            "write_timeout": 60,
            "ssl_disabled": True,
        },
    )


def clear_demo_tables(conn):
    # DELETE 比 TRUNCATE 更不容易长时间抢 metadata lock
    for table in (
        "ticket_approval_logs",
        "finance_records",
        "logistics_shipments",
        "ticket_items",
        "tickets",
        "order_items",
        "orders",
        "skus",
    ):
        try:
            conn.execute(text("DELETE FROM " + table))
            print("cleared", table)
        except Exception as ex:
            print("skip clear", table, ex)


def main():
    engine = make_engine()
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

    with engine.begin() as conn:
        clear_demo_tables(conn)

        for sku_id, sku_name, parent_id, parent_name, _price in SKUS:
            conn.execute(
                text(
                    """
                    INSERT INTO skus (sku_id, sku_name, parent_id, parent_name)
                    VALUES (:sku_id, :sku_name, :parent_id, :parent_name)
                    """
                ),
                dict(
                    sku_id=sku_id,
                    sku_name=sku_name,
                    parent_id=parent_id,
                    parent_name=parent_name,
                ),
            )
        print("skus inserted", len(SKUS))

    first_item_by_order = {}
    items_by_order = {}
    base_time = datetime(2026, 6, 1, 9, 0, 0)

    # 分批提交订单，降低长事务风险
    batch = []
    for i in range(1, 131):
        batch.append(i)
        if len(batch) < 20 and i < 130:
            continue
        with engine.begin() as conn:
            for n in batch:
                order_id = 10000 + n
                shop_id, shop_name, merchant_id, platform_id, platform_name = SHOPS[(n - 1) % len(SHOPS)]
                merchant_name = MERCHANTS[merchant_id]
                buyer = buyers[(n - 1) % len(buyers)]
                mobile = ("1%s%s" % (3 + (n % 7), 100000000 + n * 17))[:11]
                address = "%s%s号" % (cities[(n - 1) % len(cities)], n)
                ordered_at = base_time + timedelta(hours=n * 5, minutes=(n * 7) % 60)

                if order_id in TICKET_ORDERS:
                    order_status, remark, pre_aftersale = TICKET_ORDERS[order_id]
                    reason = remark
                else:
                    # 约 85% 可建工单：待付款/待发货各约 7.5%，其余为已发货/已签收/已完结
                    r = (n * 37) % 100
                    if r < 8:
                        order_status = "待付款"
                    elif r < 15:
                        order_status = "待发货"
                    elif r < 40:
                        order_status = "已发货"
                    elif r < 70:
                        order_status = "已签收"
                    else:
                        order_status = "已完结"
                    reason = None
                    remark = None
                    pre_aftersale = None

                n_items = 1 + (n % 3)
                chosen = [SKUS[(n + j) % len(SKUS)] for j in range(n_items)]
                amount = Decimal("0.00")
                item_rows = []
                for j, (sku_id, sku_name, parent_id, parent_name, price) in enumerate(chosen):
                    qty = 1 if j == 0 else 1 + (n + j) % 2
                    unit = Decimal(str(price))
                    amount += unit * qty
                    item_rows.append((sku_id, sku_name, parent_id, parent_name, qty, unit))

                shipping = Decimal("0.00") if amount >= 299 else Decimal(str(6 + (n % 4) * 2))
                if order_status == "待发货" and n % 5 == 0:
                    reason = reason or "缺货待补"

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
                            :ordered_at, :order_status, :pre_aftersale_status, :reason, :remark, :shipping_fee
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
                        pre_aftersale_status=pre_aftersale,
                        reason=reason,
                        remark=remark,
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

                item_rows_db = conn.execute(
                    text(
                        """
                        SELECT order_item_id, sku_id, sku_name, parent_id, parent_name, quantity, unit_price
                        FROM order_items WHERE order_id=:oid ORDER BY order_item_id
                        """
                    ),
                    {"oid": order_id},
                ).mappings().all()
                first_item_by_order[order_id] = item_rows_db[0]["order_item_id"]
                items_by_order[order_id] = [dict(x) for x in item_rows_db]
            print("orders batch", batch[0], "-", batch[-1])
        batch = []

    with engine.begin() as conn:
        for idx, (oid, ttype, tstatus, reason, remark, amount, handler) in enumerate(TICKETS_DEF, start=1):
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
                        platform_id, platform_name, buyer_name,
                        creator_user_id, creator_name
                    ) VALUES (
                        :ticket_id, :ticket_no, :tenant_id, :order_id, :order_item_id, :ticket_type, :ticket_status,
                        :reason, :remark, :amount, :handler_name,
                        :merchant_id, :merchant_name, :shop_id, :shop_name,
                        :platform_id, :platform_name, :buyer_name,
                        :creator_user_id, :creator_name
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
                    creator_user_id=None,
                    creator_name=handler or "系统",
                ),
            )
            linked = items_by_order[oid]
            take = linked if idx <= 3 else linked[:1]
            for item in take:
                conn.execute(
                    text(
                        """
                        INSERT INTO ticket_items (
                            ticket_id, order_item_id, sku_id, sku_name,
                            parent_id, parent_name, quantity, unit_price, amount
                        ) VALUES (
                            :ticket_id, :order_item_id, :sku_id, :sku_name,
                            :parent_id, :parent_name, :quantity, :unit_price, :amount
                        )
                        """
                    ),
                    dict(
                        ticket_id=idx,
                        order_item_id=item["order_item_id"],
                        sku_id=item["sku_id"],
                        sku_name=item["sku_name"],
                        parent_id=item["parent_id"],
                        parent_name=item["parent_name"],
                        quantity=item["quantity"],
                        unit_price=item["unit_price"],
                        amount=(Decimal(str(item["unit_price"])) * Decimal(str(item["quantity"]))).quantize(Decimal("0.01")),
                    ),
                )
            # 基础审批日志
            conn.execute(
                text(
                    """
                    INSERT INTO ticket_approval_logs (
                        ticket_id, tenant_id, action, from_status, to_status,
                        operator_user_id, operator_name, operator_account_type, remark
                    ) VALUES (
                        :ticket_id, :tenant_id, '创建工单', NULL, '已创建',
                        NULL, :operator_name, 'SUB', :remark
                    )
                    """
                ),
                dict(
                    ticket_id=idx,
                    tenant_id=o["merchant_id"],
                    operator_name=handler or "系统",
                    remark=remark,
                ),
            )
        print("tickets inserted", len(TICKETS_DEF))

    with engine.connect() as conn:
        print("orders=", conn.execute(text("SELECT COUNT(*) FROM orders")).scalar())
        print("items=", conn.execute(text("SELECT COUNT(*) FROM order_items")).scalar())
        print("skus=", conn.execute(text("SELECT COUNT(*) FROM skus")).scalar())
        print("tickets=", conn.execute(text("SELECT COUNT(*) FROM tickets")).scalar())
        print("ticket_items=", conn.execute(text("SELECT COUNT(*) FROM ticket_items")).scalar())


if __name__ == "__main__":
    main()
