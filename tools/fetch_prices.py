#!/usr/bin/env python3
"""Lấy giá Market TCGplayer (qua tcgcsv.com) + tỷ giá USD->VND, ghi data/prices.json.

Chỉ dùng thư viện chuẩn. Lỗi tcgcsv -> thoát mã 1, KHÔNG ghi đè file cũ.
Lỗi tỷ giá -> giữ "r" cũ (nếu chưa có file cũ thì thoát mã 1).
"""
import argparse
import datetime
import json
import os
import sys
from collections import Counter, defaultdict

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import rb_common as C  # noqa: E402

RATE_URL = "https://open.er-api.com/v6/latest/USD"
SETS = ["RAD", "VEN", "UNL", "SFD", "OGN", "OGS"]


def app_codes():
    _, rows = C.parse_cards_js()
    codes = {r[0]: r[1] for r in rows}  # code -> set
    _, extra = C.parse_extra_js()
    for r in extra:
        codes.setdefault(r[0], r[1] if len(r) > 1 else "")
    return codes


def fetch_tcg_prices():
    """-> (prices{code:[n,f]}, strict_codes set, unmatched[list], n_products)."""
    groups = C.tcg_results("/groups")
    if not groups:
        raise RuntimeError("danh sách group rỗng")
    prices, strict_codes, unmatched = {}, set(), []
    n_products = 0
    for g in groups:
        gid, abbr = g["groupId"], g.get("abbreviation") or ""
        products = C.tcg_results("/%d/products" % gid)
        pr = C.tcg_results("/%d/prices" % gid)
        by_pid = defaultdict(dict)
        for row in pr:
            sub = row.get("subTypeName")
            idx = 0 if sub == "Normal" else 1 if sub == "Foil" else None
            if idx is None:
                continue
            mp = row.get("marketPrice")
            by_pid[row["productId"]][idx] = float(mp) if isinstance(mp, (int, float)) else None
        for p in products:
            num = C.ext(p, "Number")
            if not num:
                continue
            n_products += 1
            res = C.number_to_code(abbr, num)
            if not res:
                unmatched.append("%s %s (%s)" % (abbr, num, p.get("name")))
                continue
            code, strict = res
            cur = prices.setdefault(code, [None, None])
            for i in (0, 1):
                v = by_pid.get(p["productId"], {}).get(i)
                if cur[i] is None and v is not None:
                    cur[i] = v
            if strict:
                strict_codes.add(code)
    return prices, strict_codes, unmatched, n_products


def fetch_rate(old):
    try:
        d = C.get_json(RATE_URL)
        r = float(d["rates"]["VND"])
        if d.get("result") not in (None, "success") or r < 1000:
            raise ValueError("tỷ giá bất thường: %r" % r)
        return round(r, 2), True
    except Exception as e:  # noqa: BLE001
        print("CẢNH BÁO: lỗi tỷ giá (%s) -> giữ tỷ giá cũ" % e, file=sys.stderr)
        if old and isinstance(old.get("r"), (int, float)):
            return old["r"], False
        raise RuntimeError("lỗi tỷ giá và chưa có tỷ giá cũ để giữ")


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--out", default=os.path.join(C.DATA, "prices.json"))
    ap.add_argument("--no-write", action="store_true", help="chỉ in thống kê")
    args = ap.parse_args()

    old = None
    if os.path.exists(args.out):
        try:
            old = json.loads(C.read_text(args.out))
        except Exception:  # noqa: BLE001
            old = None

    try:
        tcg, strict_codes, unmatched, n_products = fetch_tcg_prices()
    except Exception as e:  # noqa: BLE001
        print("LỖI tcgcsv: %s -> không ghi đè %s" % (e, args.out), file=sys.stderr)
        return 1
    if not tcg:
        print("LỖI: tcgcsv không trả về mã nào -> không ghi đè", file=sys.stderr)
        return 1
    try:
        rate, fresh = fetch_rate(old)
    except Exception as e:  # noqa: BLE001
        print("LỖI: %s" % e, file=sys.stderr)
        return 1

    codes = app_codes()
    kept = {c: tcg[c] for c in codes if c in tcg}
    # chỉ giữ mã có ít nhất một giá? Giữ cả mã [null,null] để biết "có sản phẩm nhưng chưa có giá"
    out = {
        "d": datetime.datetime.now(datetime.timezone.utc).strftime("%Y-%m-%d"),
        "r": rate,
        "src": "tcgcsv/open.er-api",
        "p": {c: kept[c] for c in sorted(kept)},
    }
    if not args.no_write:
        C.write_atomic(args.out, json.dumps(out, ensure_ascii=False, separators=(",", ":")) + "\n")

    # ---- thống kê ----
    print("Sản phẩm có Number: %d | mã tcgcsv: %d | tỷ giá: %s (%s)" % (
        n_products, len(tcg), rate, "mới" if fresh else "giữ cũ"))
    print("Mã trong app (cards.js + extra): %d | có mặt trong tcgcsv: %d | ghi vào prices.json: %d" % (
        len(codes), len(kept), len(out["p"])))
    per = defaultdict(lambda: [0, 0, 0, 0])  # tổng, có sản phẩm, có >=1 giá, khớp theo quy tắc gốc
    for c, s in codes.items():
        a = per[s]
        a[0] += 1
        if c in tcg:
            a[1] += 1
        if c in tcg and any(v is not None for v in tcg[c]):
            a[2] += 1
        if c in strict_codes and any(v is not None for v in tcg[c]):
            a[3] += 1
    print("\n%-6s %6s %12s %14s %18s" % ("Set", "Mã app", "Có SP", "Có >=1 giá", "Có giá (quy tắc gốc)"))
    tot = [0, 0, 0, 0]
    for s in SETS + sorted(k for k in per if k not in SETS):
        if s not in per:
            continue
        a = per[s]
        print("%-6s %6d %6d %4.0f%% %8d %4.0f%% %10d %4.0f%%" % (
            s, a[0], a[1], 100 * a[1] / a[0], a[2], 100 * a[2] / a[0], a[3], 100 * a[3] / a[0]))
        if s in SETS:
            for i in range(4):
                tot[i] += a[i]
    print("%-6s %6d %6d %4.0f%% %8d %4.0f%% %10d %4.0f%%" % (
        "5 SET", tot[0], tot[1], 100 * tot[1] / tot[0], tot[2], 100 * tot[2] / tot[0], tot[3], 100 * tot[3] / tot[0]))
    miss = [c for c in codes if c not in tcg]
    nop = [c for c in codes if c in tcg and all(v is None for v in tcg[c])]
    print("\nMã app KHÔNG có sản phẩm tcgcsv: %d, mẫu: %s" % (len(miss), ", ".join(miss[:15])))
    print("Mã app có sản phẩm nhưng chưa có giá nào: %d, mẫu: %s" % (len(nop), ", ".join(nop[:15])))
    print("Number tcgcsv không quy được về mã (bỏ qua): %d, mẫu: %s" % (
        len(unmatched), "; ".join(unmatched[:10])))
    print("Mã tcgcsv không có trong app (bỏ): %d" % len([c for c in tcg if c not in codes]))
    return 0


if __name__ == "__main__":
    sys.exit(main())
