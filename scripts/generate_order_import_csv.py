#!/usr/bin/env python3
"""
生成与「下载模板」一致的订单导入 CSV（UTF-8 BOM，便于 Excel 打开）。

表头与 backend OrderService.buildImportTemplateXlsx 一致：
  order_group, username, status, product_id, quantity, option_value_ids, paid_at, cancelled_at

若无可用 Python，可用 Node：
  node scripts/generate_order_import_csv.mjs --count 30000 --output fixtures/order-import-30000.csv --username 顾客名

用法示例（Python）：
  python scripts/generate_order_import_csv.py -n 30000 -o fixtures/order-import-30000.csv -u 你的顾客用户名 -p 1,2,3

说明：
  - 每行一条独立订单（order_group 为空）。
  - 导入前须在库中存在对应顾客账号与可售商品；status 与时间字段须满足 OrderService 校验。
"""
from __future__ import annotations

import argparse
import csv
import random
from datetime import datetime, timedelta
from pathlib import Path

HEADER = [
    "order_group",
    "username",
    "status",
    "product_id",
    "quantity",
    "option_value_ids",
    "paid_at",
    "cancelled_at",
]

STATUSES = ("PENDING_PAYMENT", "PAID", "CANCELLED", "USER_CANCELLED_AFTER_PAY")


def pick_status(rng: random.Random) -> str:
    x = rng.random()
    if x < 0.38:
        return "PAID"
    if x < 0.68:
        return "PENDING_PAYMENT"
    if x < 0.88:
        return "CANCELLED"
    return "USER_CANCELLED_AFTER_PAY"


def random_dt(rng: random.Random) -> datetime:
    start = datetime(2025, 1, 1, 8, 0, 0)
    end = datetime(2026, 5, 9, 20, 0, 0)
    delta = end - start
    secs = rng.randint(0, int(delta.total_seconds()))
    return start + timedelta(seconds=secs)


def fmt_ts(dt: datetime) -> str:
    return dt.strftime("%Y-%m-%d %H:%M:%S")


def build_row(
    rng: random.Random,
    username: str,
    product_ids: list[int],
) -> list[str]:
    status = pick_status(rng)
    product_id = rng.choice(product_ids)
    qty = rng.randint(1, 5)

    paid_raw = ""
    cancelled_raw = ""

    if status == "PAID":
        if rng.random() < 0.5:
            paid_raw = fmt_ts(random_dt(rng))
    elif status == "CANCELLED":
        if rng.random() < 0.6:
            cancelled_raw = fmt_ts(random_dt(rng))
    elif status == "USER_CANCELLED_AFTER_PAY":
        paid = random_dt(rng)
        paid_raw = fmt_ts(paid)
        cancel = paid + timedelta(minutes=rng.randint(1, 120))
        cancelled_raw = fmt_ts(cancel)

    return [
        "",
        username,
        status,
        str(product_id),
        str(qty),
        "",
        paid_raw,
        cancelled_raw,
    ]


def main() -> None:
    ap = argparse.ArgumentParser(description="生成订单导入 CSV")
    ap.add_argument("-n", "--count", type=int, default=30000, help="数据行数（不含表头）")
    ap.add_argument("-o", "--output", type=Path, default=Path("fixtures/order-import-30000.csv"))
    ap.add_argument("-u", "--username", required=True, help="顾客登录名（须在库中存在且为 CUSTOMER）")
    ap.add_argument(
        "-p",
        "--product-ids",
        default="1",
        help="可售商品 id 列表，逗号分隔，行内随机选用（默认 1）",
    )
    ap.add_argument("--seed", type=int, default=None, help="随机种子，便于复现同一文件")
    args = ap.parse_args()

    product_ids = [int(x.strip()) for x in args.product_ids.split(",") if x.strip()]
    if not product_ids:
        raise SystemExit("product-ids 不能为空")

    rng = random.Random(args.seed)

    args.output.parent.mkdir(parents=True, exist_ok=True)

    with args.output.open("w", encoding="utf-8-sig", newline="") as f:
        w = csv.writer(f)
        w.writerow(HEADER)
        for _ in range(args.count):
            w.writerow(build_row(rng, args.username.strip(), product_ids))

    print(f"已写入 {args.count} 行 -> {args.output.resolve()}")


if __name__ == "__main__":
    main()
