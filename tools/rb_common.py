"""Tiện ích dùng chung cho tools/*.py (chỉ thư viện chuẩn)."""
import json
import os
import re
import sys
import time
import urllib.request

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
DATA = os.path.join(ROOT, "data")
TCGCSV = "https://tcgcsv.com/tcgplayer/89"
UA = "riftbound-vn-data-bot/1.0 (+https://github.com/meonheo/riftbound-vn)"

try:  # in tiếng Việt trên console Windows
    sys.stdout.reconfigure(encoding="utf-8")
    sys.stderr.reconfigure(encoding="utf-8")
except Exception:
    pass


def http_get(url, tries=4, timeout=40, method="GET"):
    """Trả về bytes; ném lỗi sau `tries` lần thử (nghỉ tăng dần)."""
    last = None
    for i in range(tries):
        try:
            req = urllib.request.Request(url, headers={"User-Agent": UA}, method=method)
            with urllib.request.urlopen(req, timeout=timeout) as r:
                return r.read()
        except Exception as e:  # noqa: BLE001
            last = e
            time.sleep(1.5 * (i + 1))
    raise RuntimeError("không tải được %s: %s" % (url, last))


def get_json(url):
    return json.loads(http_get(url).decode("utf-8"))


def tcg_results(path):
    d = get_json(TCGCSV + path)
    if not isinstance(d, dict) or not d.get("success") or "results" not in d:
        raise RuntimeError("tcgcsv trả về dạng không mong đợi: " + path)
    return d["results"]


def read_text(path):
    with open(path, encoding="utf-8") as f:
        return f.read()


def parse_cards_js(path=None):
    """Đọc data/cards.js -> (fields, rows). Thứ tự trường lấy từ file."""
    s = read_text(path or os.path.join(DATA, "cards.js"))
    fm = re.search(r"window\.RB_FIELDS\s*=\s*(\[.*?\]);", s, re.S)
    cm = re.search(r"window\.RB_CARDS\s*=\s*(\[.*\]);?\s*$", s, re.S)
    if not fm or not cm:
        raise RuntimeError("cards.js không đúng định dạng RB_FIELDS/RB_CARDS")
    return json.loads(fm.group(1)), json.loads(cm.group(1))


def parse_extra_js(path=None):
    """Đọc data/extra_cards.js -> (fields, rows); thiếu file -> ([], [])."""
    p = path or os.path.join(DATA, "extra_cards.js")
    if not os.path.exists(p):
        return [], []
    s = read_text(p)
    fm = re.search(r"window\.RB_EXTRA_FIELDS\s*=\s*(\[.*?\]);", s, re.S)
    cm = re.search(r"window\.RB_EXTRA_CARDS\s*=\s*(\[.*\]);?\s*$", s, re.S)
    if not fm or not cm:
        return [], []
    return json.loads(fm.group(1)), json.loads(cm.group(1))


def ext(product, name):
    for e in product.get("extendedData") or []:
        if e.get("name") == name:
            return e.get("value")
    return None


def set_token(abbr):
    """Mã set -> tiền tố thường chỉ gồm a-z0-9 ('RXK/DA' -> 'rxkda')."""
    return re.sub(r"[^a-z0-9]", "", (abbr or "").lower())


NUM_STRICT = re.compile(r"^\d{3}[a-z]?/\d{3}$")
NUM_GENERIC = re.compile(r"^(?P<n>[A-Za-z]*\d+[a-z]?)(?P<star>\*)?(?:/(?P<t>[A-Za-z]*\d+))?$")


def number_to_code(abbr, number):
    """Number của TCGplayer -> mã thẻ của app, hoặc None nếu dạng lạ.

    Quy tắc gốc (brief): 'NNN[a]/TTT' -> '<set>-nnn[a]-ttt'.
    Mở rộng theo đúng quy ước mã đã có trong data/cards.js:
      '299*/298' -> '<set>-299-star-298', 'R04' -> '<set>-r04',
      'SP3/006' -> '<set>-sp3-006', 'R02a' -> '<set>-r02a'.
    Trả (code, strict) với strict=True nếu khớp đúng quy tắc gốc.
    """
    if not number:
        return None
    num = number.strip()
    m = NUM_GENERIC.match(num)
    pre = set_token(abbr)
    if not m or not pre:
        return None
    code = pre + "-" + m.group("n").lower()
    if m.group("star"):
        code += "-star"
    if m.group("t"):
        code += "-" + m.group("t").lower()
    return code, bool(NUM_STRICT.match(num))


def write_atomic(path, text):
    tmp = path + ".tmp"
    with open(tmp, "w", encoding="utf-8", newline="\n") as f:
        f.write(text)
    os.replace(tmp, path)
