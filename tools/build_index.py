#!/usr/bin/env python3
"""Sinh data/index.json (danh sách file dữ liệu cho app) và version.json (sha256 các file web).

  python tools/build_index.py              # đọc file trên đĩa (dùng trong GitHub Actions / Linux)
  python tools/build_index.py --from-git   # băm nội dung đã commit ở HEAD (dùng khi chạy trên Windows
                                           # có autocrlf, để sha256 khớp với file Pages phục vụ)

version.json = {"v": "<UTC ISO>", "files": {"<đường dẫn>": "<sha256>"}}.
"""
import argparse
import datetime
import fnmatch
import hashlib
import json
import os
import subprocess
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import rb_common as C  # noqa: E402

TOP_FILES = ["index.html", "manifest.webmanifest", "sw.js"]
DATA_GLOBS = ["data/*.js", "data/*.json"]
TREE_DIRS = ["fonts", "icons", "img", "vendor"]  # tất cả file (đệ quy); vendor = thư viện OCR (Tesseract.js) của lớp Quét thẻ


def disk_files():
    out = []
    for f in TOP_FILES:
        if os.path.isfile(os.path.join(C.ROOT, f)):
            out.append(f)
    for g in DATA_GLOBS:
        d = os.path.join(C.ROOT, os.path.dirname(g))
        if os.path.isdir(d):
            for n in sorted(os.listdir(d)):
                if fnmatch.fnmatch(n, os.path.basename(g)) and os.path.isfile(os.path.join(d, n)):
                    out.append(os.path.dirname(g) + "/" + n)
    for t in TREE_DIRS:
        base = os.path.join(C.ROOT, t)
        for dp, _dn, fn in os.walk(base):
            for n in fn:
                rel = os.path.relpath(os.path.join(dp, n), C.ROOT).replace(os.sep, "/")
                out.append(rel)
    return sorted(set(out))


def git_files():
    r = subprocess.run(["git", "ls-tree", "-r", "--name-only", "HEAD"], cwd=C.ROOT,
                       capture_output=True, check=True)
    names = [n for n in r.stdout.decode("utf-8").split("\n") if n]
    out = []
    for n in names:
        if n in TOP_FILES or any(fnmatch.fnmatch(n, g) and "/" not in n[len(g.split("/")[0]) + 1:] for g in DATA_GLOBS) \
                or n.split("/")[0] in TREE_DIRS:
            out.append(n)
    return sorted(out)


def sha_disk(rel):
    h = hashlib.sha256()
    with open(os.path.join(C.ROOT, rel), "rb") as f:
        for chunk in iter(lambda: f.read(1 << 20), b""):
            h.update(chunk)
    return h.hexdigest()


def sha_git(rel):
    r = subprocess.run(["git", "cat-file", "blob", "HEAD:" + rel], cwd=C.ROOT, capture_output=True, check=True)
    return hashlib.sha256(r.stdout).hexdigest()


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--from-git", action="store_true")
    args = ap.parse_args()

    vi = sorted((n for n in os.listdir(C.DATA) if n.startswith("vi_") and n.endswith(".js")), reverse=True)
    if not vi:
        print("LỖI: không có data/vi_*.js", file=sys.stderr)
        return 1
    index = {"vi": ["data/" + n for n in vi], "extra": "data/extra_cards.js", "prices": "data/prices.json"}
    if os.path.isfile(os.path.join(C.DATA, "en_text.js")):  # chữ gốc tiếng Anh (ngôn ngữ EN) — tools/fetch_en_text.py
        index["en"] = "data/en_text.js"
    C.write_atomic(os.path.join(C.DATA, "index.json"), json.dumps(index, ensure_ascii=False, separators=(",", ":")) + "\n")

    files = git_files() if args.from_git else disk_files()
    sha = sha_git if args.from_git else sha_disk
    if args.from_git and "data/index.json" not in files:
        print("CẢNH BÁO: data/index.json chưa commit ở HEAD; sha256 của nó sẽ lấy từ đĩa", file=sys.stderr)
        files = sorted(set(files + ["data/index.json"]))
    out = {"v": datetime.datetime.now(datetime.timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ"), "files": {}}
    for rel in files:
        try:
            out["files"][rel] = sha(rel)
        except subprocess.CalledProcessError:
            out["files"][rel] = sha_disk(rel)
    vpath = os.path.join(C.ROOT, "version.json")
    try:  # danh sách file + sha256 không đổi thì giữ "v" cũ (tránh commit vô nghĩa mỗi ngày)
        prev = json.loads(C.read_text(vpath))
        if prev.get("files") == out["files"] and prev.get("v"):
            out["v"] = prev["v"]
    except Exception:  # noqa: BLE001
        pass
    C.write_atomic(vpath, json.dumps(out, ensure_ascii=False, separators=(",", ":")) + "\n")
    print("data/index.json: %s" % json.dumps(index, ensure_ascii=False))
    print("version.json: %d file (v=%s)%s" % (len(out["files"]), out["v"], " [từ git HEAD]" if args.from_git else ""))
    return 0


if __name__ == "__main__":
    sys.exit(main())
