#!/usr/bin/env python3
"""Sinh data/extra_cards.js: thẻ (tiếng Anh) của các set có trên tcgcsv nhưng chưa có trong data/cards.js.

Thứ tự trường lấy từ window.RB_FIELDS của cards.js (không viết cứng); thêm "en" (mô tả tiếng Anh) và
"untr" (=1: chưa dịch). Chỉ dùng thư viện chuẩn.

  python tools/fetch_new_sets.py                       # ghi data/extra_cards.js
  python tools/fetch_new_sets.py --assume-missing RAD  # giả lập set RAD chưa có (không ghi file, trừ khi có --out)
"""
import argparse
import html
import os
import re
import sys
import json
from concurrent.futures import ThreadPoolExecutor

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import rb_common as C  # noqa: E402

EXTRA_TAIL = ["en", "untr"]
DOM_LETTER = {"fury": "F", "calm": "C", "mind": "M", "body": "B", "chaos": "X", "order": "O"}
# group không phải set thẻ đơn (booster/bundle/promo/judge/organized play)
SKIP_RE = re.compile(r"\b(promo\w*|judge|organized play|bundles?|booster|display|kit|decks?)\b", re.I)
NO_COST_TYPES = {"Legend", "Battlefield", "Rune"}


def clean_desc(s):
    if not s:
        return ""
    s = re.sub(r"<\s*br\s*/?>", "\n", s, flags=re.I)
    s = re.sub(r"<[^>]+>", "", s)
    s = html.unescape(s).replace("\r", "")
    s = re.sub(r"[ \t]+\n", "\n", s)
    s = re.sub(r"\n{3,}", "\n\n", s)
    return s.strip()


def clean_name(s):
    s = (s or "").strip()
    while True:  # bỏ hậu tố ngoặc: "(Signature)", "(R02a)", "(K/DA Special Art Card)"
        t = re.sub(r"\s*\([^()]*\)\s*$", "", s)
        if t == s or not t:
            break
        s = t
    return s


def dom_of(v):
    out = ""
    for part in (v or "").split(";"):
        out += DOM_LETTER.get(part.strip().lower(), "")
    return out or "N"


def num_str(v):
    return "" if v in (None, "") else str(v).strip()


def best_image(p, cache):
    """URL ảnh lớn của TCGplayer: thử _in_1000x1000.jpg, rồi _400w.jpg; không có ảnh -> ''."""
    u = p.get("imageUrl") or ""
    if not u:
        return ""
    big = u.replace("_200w.jpg", "_in_1000x1000.jpg")
    mid = u.replace("_200w.jpg", "_400w.jpg")
    for cand in (big, mid):
        try:
            C.http_get(cand, tries=2, timeout=20, method="HEAD")
            return cand
        except Exception:  # noqa: BLE001
            continue
    return mid


def build_row(fields, group, p, code, strict_num, number):
    abbr = group["abbreviation"]
    m = re.match(r"^(?P<n>[A-Za-z]*)(?P<d>\d+)(?P<l>[a-z]?)(?P<s>\*?)(?:/(?P<t>[A-Za-z]*)(?P<td>\d+))?$", number.strip())
    base = 0
    if m:
        has_total = m.group("td") is not None
        over = has_total and m.group("n") == "" and m.group("t") == "" and int(m.group("d")) > int(m.group("td"))
        base = 1 if (not m.group("l") and not m.group("s") and not over) else 0
    typ = C.ext(p, "Card Type") or ""
    name = clean_name(p.get("name"))
    champ = ""
    if typ == "Legend" and ", " in name:
        champ, name = name.split(", ", 1)
    nocost = typ in NO_COST_TYPES
    vals = {
        "code": code,
        "set": re.sub(r"[^A-Z0-9]", "", abbr.upper()),
        "setName": group["name"],
        "name": name,
        "type": typ,
        "rarity": C.ext(p, "Rarity") or "",
        "variant": "Gốc" if base else "Biến thể",
        "base": base,
        "u": "",  # điền sau (cần kiểm HTTP)
        "dom": dom_of(C.ext(p, "Domain")),
        "e": "" if nocost else num_str(C.ext(p, "Energy Cost")),
        "p": "" if nocost else num_str(C.ext(p, "Power Cost")),
        "m": "" if nocost else num_str(C.ext(p, "Might")),
        "champ": champ,
        "landscape": 1 if typ == "Battlefield" else 0,
        "h": 0,
        "en": clean_desc(C.ext(p, "Description")),
        "untr": 1,
    }
    return vals


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--assume-missing", default="", help="mã set (phẩy) coi như chưa có trong cards.js, để thử giả lập")
    ap.add_argument("--out", default=None, help="đường dẫn ghi (mặc định data/extra_cards.js; giả lập thì mặc định không ghi)")
    ap.add_argument("--no-image-check", action="store_true")
    args = ap.parse_args()

    fields, rows = C.parse_cards_js()
    i_set = fields.index("set")
    known = {r[i_set].upper() for r in rows}
    sim = {s.strip().upper() for s in args.assume_missing.split(",") if s.strip()}
    known -= sim
    # OGS (Proving Grounds) thuộc OGN: coi OGN có thì đã đủ; OGS có riêng trong cột set của app
    if "OGN" in known:
        known.add("OGS")
    out_path = args.out or (None if sim else os.path.join(C.DATA, "extra_cards.js"))
    all_fields = fields + EXTRA_TAIL

    try:
        groups = C.tcg_results("/groups")
        if not groups:
            raise RuntimeError("danh sách group rỗng")
        gdata = []
        for g in groups:
            ab = (g.get("abbreviation") or "").upper()
            if ab in known:
                gdata.append((g, None, "đã có trong cards.js"))
                continue
            if SKIP_RE.search(g["name"]):
                gdata.append((g, None, "không phải set thẻ đơn (promo/bundle/booster...)"))
                continue
            gdata.append((g, C.tcg_results("/%d/products" % g["groupId"]), None))
    except Exception as e:  # noqa: BLE001
        print("LỖI tcgcsv: %s -> không ghi đè extra_cards.js" % e, file=sys.stderr)
        return 1

    out_rows, skipped, odd, dup = [], [], [], 0
    seen = set()
    pending = []  # (row_dict, product)
    for g, products, why in gdata:
        label = "%s (%s)" % (g.get("abbreviation"), g["name"])
        if why:
            skipped.append((label, why))
            continue
        n_gen = 0
        for p in products:
            number = C.ext(p, "Number")
            if not number:
                continue
            res = C.number_to_code(g["abbreviation"], number)
            if not res:
                odd.append("%s %s (%s)" % (g["abbreviation"], number, p.get("name")))
                continue
            code, strict = res
            if code in seen:
                dup += 1
                continue
            seen.add(code)
            pending.append((build_row(fields, g, p, code, strict, number), p))
            n_gen += 1
        if n_gen == 0:
            skipped.append((label, "không có sản phẩm mang số thẻ hợp lệ (presale/sealed)"))

    if args.no_image_check:
        for row, p in pending:
            row["u"] = (p.get("imageUrl") or "").replace("_200w.jpg", "_in_1000x1000.jpg")
    else:
        with ThreadPoolExecutor(max_workers=8) as ex:
            urls = list(ex.map(lambda rp: best_image(rp[1], None), pending))
        for (row, _), u in zip(pending, urls):
            row["u"] = u
    for row, _ in pending:
        out_rows.append([row.get(f, "") for f in all_fields])
    unknown = [f for f in all_fields if f not in pending[0][0]] if pending else []
    out_rows.sort(key=lambda r: r[0])

    text = "window.RB_EXTRA_FIELDS=%s;\nwindow.RB_EXTRA_CARDS=%s;\n" % (
        json.dumps(all_fields, ensure_ascii=False, separators=(",", ":")),
        json.dumps(out_rows, ensure_ascii=False, separators=(",", ":")))
    if out_path:
        C.write_atomic(out_path, text)

    # ---- thống kê ----
    print("Set đã có trong cards.js: %s%s" % (", ".join(sorted(known)), ("  [giả lập thiếu: %s]" % ", ".join(sorted(sim))) if sim else ""))
    print("Trường (RB_FIELDS + thêm): %s" % ", ".join(all_fields))
    if unknown:
        print("CẢNH BÁO: trường lạ chưa ánh xạ (để trống): %s" % ", ".join(unknown))
    print("Group bỏ qua / không sinh:")
    for label, why in skipped:
        print("  - %s: %s" % (label, why))
    by = {}
    for r in out_rows:
        by[r[fields.index("set")]] = by.get(r[fields.index("set")], 0) + 1
    print("Số hàng sinh: %d %s | trùng mã bỏ: %d | Number lạ bỏ: %d" % (len(out_rows), by, dup, len(odd)))
    if odd:
        print("  mẫu Number lạ: " + "; ".join(odd[:8]))
    print("Ghi: %s" % (out_path or "(không ghi — chế độ giả lập)"))
    if out_rows:
        print("Hàng mẫu:")
        sample = out_rows[0]
        print(json.dumps(dict(zip(all_fields, sample)), ensure_ascii=False, indent=1))
    return 0


if __name__ == "__main__":
    sys.exit(main())
