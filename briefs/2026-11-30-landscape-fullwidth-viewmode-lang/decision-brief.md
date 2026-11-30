# Decision Brief: Màn ngang full chiều rộng, Lưới/Danh sách dùng chung, ngôn ngữ EN/VIE
Ngày: 2026-11-30 · Trạng thái: CONFIRMED

## 1. Bối cảnh & mục tiêu
Sau bản ngang chia đôi (briefs/2026-11-30-landscape-split), người dùng báo:
1. Deck, Bulk, Keyword, Cài đặt (mobile) ở màn ngang vẫn bị gói thành cột hẹp ~720px (tab bar ~520px), trống 2 bên ("crop 2 bên").
2. Thư viện, Bulk, Keyword cần có tuỳ chọn Lưới / Danh sách như Deck.
3. Cần tuỳ chọn ngôn ngữ EN / VIE trong Cài đặt, đổi cả nội dung thẻ lẫn toàn bộ giao diện.

## 2. Scope
### In scope (chỉ `index.html` mobile + dữ liệu/pipeline cho EN; không đụng desktop)
**A. Full chiều ngang (màn ngang, `orientation:landscape` và `min-width:600px`)**
- Bỏ giới hạn `max-width` 720px của `.pad`, `.top .nb`, `.lhead>*` và 520px của `.nav` ở màn ngang cho Deck, Bulk, Keyword, Cài đặt (và Thư viện khi chưa chọn thẻ): nội dung, ô tìm kiếm, tab bar trải hết chiều ngang (chừa lề an toàn/notch bằng `env(safe-area-inset-*)`, lề 8-12px).
- Danh sách/ô nội dung chia nhiều cột khi đủ rộng: Cài đặt 2 cột; danh sách Deck/Bulk/Keyword dạng danh sách chia 2 cột ở màn ngang; lưới thẻ dùng `auto-fill`.
- Chế độ dọc không đổi.

**B. Lưới / Danh sách dùng chung (Thư viện, Bulk, Keyword)**
- Một lựa chọn dùng chung, lưu `localStorage` khóa `rb_view` (`grid|list`), mặc định `grid`. Deck giữ lựa chọn riêng hiện có (`rb_dkview`), không đổi.
- Thanh nhỏ dạng **pill** (bo tròn hoàn toàn, `border-radius:999px`) ở cả 3 màn: màn dọc nằm dưới ô tìm kiếm; **màn ngang nằm cùng hàng, bên phải ô tìm kiếm** (không tốn thêm chiều cao). Đổi ở màn nào thì 2 màn kia cùng đổi. Thanh Lưới/Danh sách của Deck (`.viewseg`) và nút EN|VIE trong Cài đặt cũng dạng pill cho đồng bộ.
- Thư viện: Lưới = như hiện nay; Danh sách = hàng nhỏ (ảnh thu nhỏ + tên + loại/set + giá).
- Bulk: Lưới = lưới ảnh thẻ kèm số lượng; Danh sách = hàng tên × số lượng.
- Keyword: Lưới = thẻ keyword nhiều cột; Danh sách = một cột như hiện nay (hiện nay là danh sách).
- Ở màn ngang, danh sách chia thêm cột khi đủ rộng.

**B2. Thư viện ngang: khung chi tiết chia 50 - 50 (thay cho 42/58 của bản ngang trước)**
- Khi chọn thẻ ở màn ngang: danh sách 50% trái | chi tiết 50% phải; trong khung phải ảnh thẻ ~40% | bản dịch ~60%. Tab bar nằm trọn nửa trái; hàng nút đáy (tab bar, Vào deck, Vào bulk) giữ 56px/cách đáy 10px/lề 8px. Mọi hành vi khác của bản chia đôi giữ nguyên.

**B3. Xuất .txt cho các deck**
- Màn Deck: mỗi deck đã lưu có nút "Xuất .txt" (trong danh sách deck và trong màn xem deck); tệp tên theo tên deck (`<tên-deck>.txt`), nội dung là đúng văn bản deck đã lưu (định dạng như ô nhập deck: `Legend:`/`MainDeck:`…). Dùng lại `downloadText`/`shareText` của Bulk (cầu nối RBAndroid trong APK; Web Share nếu có), có nút Chia sẻ nơi hỗ trợ. Thêm "Xuất tất cả deck" ra một tệp .txt gộp (mỗi deck cách nhau một dòng tiêu đề `# <tên deck>`).
- Không đổi định dạng lưu deck; nhập deck vẫn như cũ.

**C. Ngôn ngữ EN / VIE (Cài đặt, mục "Ngôn ngữ", nút phân đoạn EN | VIE)**
- Lưu `localStorage` khóa `rb_lang` (`vi|en`), mặc định `vi`; đổi xong tự tải lại trang (đơn giản, chắc chắn).
- Toàn bộ giao diện: tách chuỗi tiếng Việt (~200 chuỗi) của `index.html` thành từ điển `I18N` (vi/en) với hàm `t(key)`; EN dịch toàn bộ.
- Nội dung thẻ: VIE = bản dịch hiện có; EN = chữ gốc tiếng Anh của thẻ. Hiện dữ liệu chính KHÔNG có chữ gốc tiếng Anh (chỉ thẻ set mới chưa dịch có trường `en`) → thêm `tools/fetch_en_text.py` lấy `Description` tiếng Anh từ tcgcsv (nguồn tools/fetch_new_sets.py đang dùng) cho mọi thẻ, sinh `data/en_text.js` (mã thẻ → chữ), thêm vào workflow `data-daily.yml` và `tools/build_index.py` (để vào `version.json` và APK nhận qua cập nhật web).
- Keyword (glossary): chế độ EN vẫn hiện giải thích tiếng Việt cho 88 keyword (người dùng chọn phương án (b)); tên keyword giữ tiếng Anh như hiện nay. Mọi nhãn UI quanh phần này dịch sang EN.
- Tên thẻ luôn tiếng Anh (đang là vậy).

### Out of scope
- `desktop/index.html`, `desktop/data/` (desktop không đổi trong task này).
- Ngôn ngữ khác ngoài EN/VIE.
- Đổi tên/tính năng khác của Deck; Hextech.
- Dịch lại nội dung tiếng Việt.

## 3. Quyết định đã chốt (kèm lý do)
1. Full chiều ngang (người dùng chọn): bỏ cột hẹp ở màn ngang.
2. Lưới/Danh sách dùng chung một lựa chọn cho Thư viện/Bulk/Keyword; nút nằm dưới ô tìm kiếm từng màn (người dùng chọn); Deck giữ riêng.
3. Ngôn ngữ đổi cả nội dung thẻ và giao diện (người dùng chọn "cả hai").
4. Đổi ngôn ngữ bằng tải lại trang để tránh phải gắn lại mọi hàm vẽ.
5. EN thẻ lấy từ tcgcsv (đã có tiền lệ trong repo), sinh bằng workflow nên APK nhận qua `version.json`.
6. Chỉ mobile; desktop làm sau nếu cần.
7. Nút chuyển Lưới/Danh sách và EN|VIE dạng pill; ở màn ngang thanh Lưới/Danh sách nằm cùng hàng ô tìm kiếm (người dùng duyệt mockup).
8. Thư viện ngang chia 50-50 (người dùng chọn), thay tỉ lệ 42/58.
9. Thêm xuất .txt cho từng deck + xuất tất cả (người dùng yêu cầu).

## 4. Phương án đã loại
- Giữ cột giữa rộng hơn: người dùng chọn full ngang.
- Công tắc Lưới/Danh sách chỉ trong Cài đặt: người dùng chọn thanh dưới ô tìm kiếm.
- Dịch EN lúc chạy bằng API dịch: loại (offline, sai thuật ngữ).

## 5. Ràng buộc
- Một file `index.html` không framework, comment/tên tiếng Việt như hiện tại; vùng chạm ≥44px.
- Không đụng `android/`; chỉ web nên APK tự cập nhật qua `version.json`.
- EN cần mạng ở bước sinh dữ liệu (GitHub Actions); cloud session không gọi được trực tiếp tcgcsv nếu proxy chặn → executor kiểm trước, nếu chặn thì dừng và báo.

## 6. Definition of Done
- [x] Màn ngang 844×390 và 915×412: Deck, Bulk, Keyword, Cài đặt, tab bar trải full chiều ngang (không còn cột 720px); đo `getBoundingClientRect` nội dung ≥ chiều rộng − 2×lề; Cài đặt 2 cột; ảnh chụp.
- [x] Màn dọc 390×844: ảnh trước/sau giống hệt cho các màn cũ (trừ thanh Lưới/Danh sách và mục Ngôn ngữ mới).
- [x] Thư viện ngang đã chọn thẻ: danh sách và chi tiết mỗi bên 50% (đo `getBoundingClientRect` ±2px), ảnh|bản dịch ~40|60; hàng nút đáy vẫn 56px/10px.
- [x] Màn Deck: mỗi deck có nút Xuất .txt (danh sách + màn xem); file tải về/ chia sẻ có tên theo deck và nội dung = văn bản deck; "Xuất tất cả" cho 1 file gộp; kiểm bằng deck mẫu ≥2 deck (nội dung file đối chiếu với `rb_decks`).
- [x] Thanh Lưới/Danh sách dạng pill (border-radius ≥ nửa chiều cao); ở màn ngang cùng hàng ô tìm kiếm.
- [x] Thanh Lưới/Danh sách có ở Thư viện, Bulk, Keyword; đổi ở một màn thì màn khác cùng đổi; lưu qua tải lại; Deck không bị ảnh hưởng.
- [x] Danh sách Thư viện có ảnh thu nhỏ + tên + loại + giá; Bulk danh sách tên × số lượng; Keyword lưới nhiều cột.
- [x] Cài đặt có mục Ngôn ngữ EN | VIE; chọn EN → tự tải lại, toàn bộ nhãn UI ở 5 tab + chi tiết thẻ + toast/sheet là tiếng Anh (quét: không còn chuỗi tiếng Việt hiển thị trong chế độ EN, trừ tên riêng/nội dung người dùng nhập); chọn VIE → như cũ.
- [ ] Chế độ EN: chi tiết thẻ hiện chữ gốc tiếng Anh cho ≥ 95% thẻ (báo số thẻ thiếu); tìm kiếm theo chữ EN hoạt động.
- [ ] `data/en_text.js` được sinh bởi script, có trong `data/index.json`/`version.json`, workflow `data-daily.yml` cập nhật nó.
- [x] Không lỗi console ở cả 2 ngôn ngữ, 2 hướng, 2 chế độ hiển thị.
- [x] `git diff --stat` chỉ gồm `index.html`, `tools/`, `.github/workflows/data-daily.yml`, `data/en_text.js`, `data/index.json`, brief này.
- [ ] Commit + push nhánh `claude/hopeful-mendel-w77kze`.

## 7. Rủi ro & cách xử lý
- Dữ liệu EN từ tcgcsv không đủ/khác định dạng ký hiệu → báo số thẻ thiếu; chữ EN hiển thị nguyên văn (không tạo ký hiệu).
- Tách ~200 chuỗi dễ sót → quét tự động chuỗi tiếng Việt còn lại trong chế độ EN.
- Đổi ngôn ngữ làm hỏng `localStorage` khác → chỉ thêm khóa `rb_lang`/`rb_view`.
- Màn ngang rất thấp: thanh Lưới/Danh sách thêm chiều cao → giữ thấp (≤36px).

## 8. Hướng dẫn cho executor
- Được sửa: `index.html`, `tools/fetch_en_text.py` (mới), `tools/build_index.py` (nếu cần), `.github/workflows/data-daily.yml`, `data/en_text.js`, `data/index.json`, brief này.
- Thứ tự: (A) full ngang; (B) Lưới/Danh sách; (C1) bộ tách chuỗi i18n + mục Cài đặt; (C2) dữ liệu EN + glossary EN; chụp kiểm; commit từng phần.
- Gặp mơ hồ hoặc cần đổi scope: DỪNG và báo lại.

## 9. Câu hỏi còn mở
(Trống)

Mockup đã duyệt: `briefs/2026-11-30-landscape-fullwidth-viewmode-lang/mockup/` (full ngang, pill cùng hàng tìm kiếm, mục Ngôn ngữ) và `.../mockup/split/` (Thư viện 50-50). Mockup là CSS tạm, còn thô.

## 10. Kết quả thực thi (executor)
- Đã kiểm bằng Playwright (844×390, 915×412, 390×844). Chưa đạt: (1) "EN ≥ 95% thẻ" — proxy cloud chặn tcgcsv.com (HTTP 403) nên chưa lấy được dữ liệu thật; `tools/fetch_en_text.py` đã viết + kiểm logic bằng dữ liệu giả, `data/en_text.js` hiện là file giữ chỗ (`window.RB_EN={}`), workflow `data-daily.yml` sẽ sinh bản đầy đủ (chạy thủ công workflow_dispatch sau khi merge). (2) `version.json` không nằm trong commit (không thuộc danh sách file được sửa) — workflow version-on-push tự sinh lại sau khi merge vào main, khi đó `data/en_text.js` vào `version.json`.
- Chế độ EN khi thiếu chữ EN của thẻ: hiện bản dịch tiếng Việt kèm ghi chú tiếng Anh (không để trống).
- Màn dọc: thanh Lưới/Danh sách nằm dưới ô tìm kiếm theo văn bản brief (ảnh mockup dọc vẽ cùng hàng, không theo).
