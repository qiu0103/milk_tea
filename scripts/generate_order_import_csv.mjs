/**
 * Node 版本：生成订单导入 CSV（与 Python 脚本同逻辑）。
 *用法: node scripts/generate_order_import_csv.mjs --count 30000 --output fixtures/order-import-30000.csv --username NAME [--products 1,2] [--seed 42]
 */

import fs from "node:fs";
import path from "node:path";
import { fileURLToPath } from "node:url";

const __dirname = path.dirname(fileURLToPath(import.meta.url));

const HEADER = [
  "order_group",
  "username",
  "status",
  "product_id",
  "quantity",
  "option_value_ids",
  "paid_at",
  "cancelled_at",
];

function parseArgs(argv) {
  const o = {
    count: 30000,
    output: "fixtures/order-import-30000.csv",
    username: "",
    products: "1",
    seed: null,
  };
  for (let i = 2; i < argv.length; i++) {
    const a = argv[i];
    const next = argv[i + 1];
    if (a === "-n" || a === "--count") {
      o.count = parseInt(next, 10);
      i++;
    } else if (a === "-o" || a === "--output") {
      o.output = next;
      i++;
    } else if (a === "-u" || a === "--username") {
      o.username = next;
      i++;
    } else if (a === "-p" || a === "--products") {
      o.products = next;
      i++;
    } else if (a === "--seed") {
      o.seed = parseInt(next, 10);
      i++;
    }
  }
  return o;
}

class RNG {
  constructor(seed) {
    this.s = seed == null ? Date.now() : seed >>> 0;
  }
  next() {
    this.s ^= this.s << 13;
    this.s ^= this.s >>> 17;
    this.s ^= this.s << 5;
    return (this.s >>> 0) / 0xffffffff;
  }
  randInt(a, b) {
    return a + Math.floor(this.next() * (b - a + 1));
  }
  choice(arr) {
    return arr[this.randInt(0, arr.length - 1)];
  }
}

function pickStatus(rng) {
  const x = rng.next();
  if (x < 0.38) return "PAID";
  if (x < 0.68) return "PENDING_PAYMENT";
  if (x < 0.88) return "CANCELLED";
  return "USER_CANCELLED_AFTER_PAY";
}

function randomDt(rng) {
  const start = new Date("2025-01-01T08:00:00");
  const end = new Date("2026-05-09T20:00:00");
  const secs = rng.randInt(0, Math.floor((end - start) / 1000));
  return new Date(start.getTime() + secs * 1000);
}

function fmtTs(d) {
  const pad = (n) => String(n).padStart(2, "0");
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}:${pad(d.getSeconds())}`;
}

function csvEscape(s) {
  if (/[,"\n\r]/.test(s)) return `"${s.replace(/"/g, '""')}"`;
  return s;
}

function rowToCsv(cells) {
  return cells.map(csvEscape).join(",") + "\n";
}

function buildRow(rng, username, productIds) {
  const status = pickStatus(rng);
  const productId = rng.choice(productIds);
  const qty = rng.randInt(1, 5);
  let paidRaw = "";
  let cancelledRaw = "";

  if (status === "PAID") {
    if (rng.next() < 0.5) paidRaw = fmtTs(randomDt(rng));
  } else if (status === "CANCELLED") {
    if (rng.next() < 0.6) cancelledRaw = fmtTs(randomDt(rng));
  } else if (status === "USER_CANCELLED_AFTER_PAY") {
    const paid = randomDt(rng);
    paidRaw = fmtTs(paid);
    const cancel = new Date(paid.getTime() + rng.randInt(60, 120 * 60) * 1000);
    cancelledRaw = fmtTs(cancel);
  }

  return ["", username, status, String(productId), String(qty), "", paidRaw, cancelledRaw];
}

function main() {
  const args = parseArgs(process.argv);
  if (!args.username) {
    console.error("必选: --username 顾客登录名（须已在库中存在）");
    process.exit(1);
  }
  const productIds = args.products
    .split(",")
    .map((x) => parseInt(x.trim(), 10))
    .filter((n) => !Number.isNaN(n));
  if (!productIds.length) {
    console.error("product-ids 无效");
    process.exit(1);
  }

  const rng = new RNG(args.seed);
  const root = path.resolve(__dirname, "..");
  const outPath = path.isAbsolute(args.output) ? args.output : path.join(root, args.output);

  fs.mkdirSync(path.dirname(outPath), { recursive: true });

  const fd = fs.openSync(outPath, "w");
  try {
    fs.writeSync(fd, "\ufeff"); // UTF-8 BOM
    fs.writeSync(fd, rowToCsv(HEADER));
    const u = args.username.trim();
    for (let i = 0; i < args.count; i++) {
      fs.writeSync(fd, rowToCsv(buildRow(rng, u, productIds)));
    }
  } finally {
    fs.closeSync(fd);
  }
  console.log(`已写入 ${args.count} 行 -> ${outPath}`);
}

main();
