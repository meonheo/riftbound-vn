# Decision Brief: Tự cập nhật set mới (web + APK)
Ngày: 2026-11-28 · Trạng thái: CONFIRMED (2026-11-28)

## 1. Bối cảnh & mục tiêu
Khi Riot ra set mới, app phải có set đó mà người dùng không phải làm gì: bản web tự cập nhật, APK tự tải phần mới khi có mạng (không cài lại, giữ bulk/deck). Dữ liệu tiếng Việt do repo gốc (meonheo/riftbound-vn) làm; set repo gốc chưa có thì vẫn hiện bằng tiếng Anh.

## 2. Scope
### In scope
A. **Đồng bộ repo gốc** — `.github/workflows/sync-upstream.yml`: chạy mỗi ngày + chạy tay; fetch `meonheo/riftbound-vn` main, lấy về fork CHỈ các đường dẫn dữ liệu: `data/cards.js`, `data/glossary.js`, `data/banned.js`, `data/vi_*.js`, `desktop/data/**`, `img/**`; commit nếu có thay đổi. Không bao giờ lấy `index.html`, `desktop/index.html`, `sw.js`, `manifest.webmanifest`, `android/`, `.github/`, `data/prices.json`, `data/extra_cards.js`.
   - Nếu repo gốc thêm file `data/vi_0X_*.js` mới: fork cần nạp file đó → app đọc danh sách file dịch từ một manifest (`data/index.json`, do workflow sinh) thay vì liệt kê cứng `<script>` trong HTML.
B. **Set tiếng Anh từ TCGplayer** — `tools/fetch_new_sets.py` (chạy trong workflow giá hằng ngày): với mỗi group tcgcsv (category 89) là set thẻ đơn mà `data/cards.js` chưa có mã set đó, sinh hàng thẻ theo đúng `RB_FIELDS` vào `data/extra_cards.js` (`window.RB_EXTRA_CARDS=[...]`, thêm trường chữ tiếng Anh). Ảnh dùng URL TCGplayer cỡ lớn (cần mạng, không lưu offline như set chưa dịch hiện nay). App gộp `RB_EXTRA_CARDS` vào danh sách thẻ, hiện chữ tiếng Anh + nhãn "Chưa dịch". Khi repo gốc có set đó → set tự rời khỏi `extra_cards.js`.
C. **APK tự cập nhật** — workflow sinh `version.json` (phiên bản + danh sách file web kèm sha256, gồm index.html, desktop không cần, sw.js, manifest, data/*, fonts/*, ảnh trong img/). MainActivity: khi mở app và có mạng, tải `version.json` từ `https://bntienhuy96-png.github.io/riftbound-vn/`, so với bản đang dùng, tải các file đổi vào `filesDir/web/` (kiểm sha256, ghi tạm rồi đổi tên, lỗi thì bỏ cả đợt), sau đó báo "Đã có bản mới — Tải lại". WebViewAssetLoader phục vụ `filesDir/web/` trước, không có thì lấy assets đóng gói. Origin giữ nguyên `appassets.androidplatform.net` → localStorage (bulk, deck, cài đặt) không mất.
D. **Bản web/PWA**: sw.js precache thêm `data/prices.json`, `data/extra_cards.js`, `data/index.json` (network-first như file dữ liệu khác).

### Out of scope
- Tự dịch tiếng Việt (máy dịch) cho set mới.
- Cập nhật mã Java/giao diện native của APK qua mạng (chỉ phần web trong WebView); đổi Java vẫn cần APK mới.
- Gộp tự động mã giao diện từ repo gốc (giao diện fork đã khác hẳn).
- Push lên repo gốc.

## 3. Quyết định đã chốt (kèm lý do)
1. Nguồn tiếng Việt: đồng bộ dữ liệu từ repo gốc mỗi ngày, chỉ các đường dẫn dữ liệu (người dùng chọn; tránh xung đột với giao diện mới của fork).
2. Set chưa có ở repo gốc: tự thêm bản tiếng Anh từ tcgcsv/TCGplayer (người dùng chọn).
3. APK tự tải cập nhật trong app, giữ origin để không mất dữ liệu người dùng (người dùng chọn).
4. Tải cập nhật theo file có sha256 thay vì zip cả gói: chỉ tải phần đổi, không cần thư viện giải nén.

## 4. Phương án đã cân nhắc nhưng loại
- APK tải thẳng trang web từ github.io: đổi origin → mất localStorage bulk/deck khi chuyển qua lại online/offline.
- Merge toàn bộ nhánh repo gốc: xung đột liên tục với giao diện đã thiết kế lại.
- Build APK mới mỗi khi dữ liệu đổi: người dùng phải tải cài lại.

## 5. Ràng buộc
- Workflow chạy trên fork `bntienhuy96-png/riftbound-vn`, dùng `GITHUB_TOKEN` (permissions contents: write), không secret mới.
- Giữ chạy offline; tôn trọng 3 phong cách × sáng/tối.
- Phụ thuộc brief giá (`briefs/2026-11-28-card-prices`): dùng chung workflow hằng ngày; phần UI làm sau task Hextech.

## 6. Definition of Done
- [ ] sync-upstream.yml chạy thành công trên GitHub (link run); thử bằng cách xác nhận "không có thay đổi" và một lần thử khô (dry-run) liệt kê đúng đường dẫn sẽ lấy.
- [ ] `data/index.json` liệt kê file dịch; app nạp đúng các file đó (5 set hiện có vẫn hiện bản dịch).
- [ ] `fetch_new_sets.py`: với dữ liệu hiện tại sinh `extra_cards.js` rỗng hoặc chỉ gồm set thật sự chưa có (in danh sách group đã bỏ qua và lý do); kiểm bằng cách giả lập xóa một set khỏi cards.js → set đó xuất hiện trong extra với đủ trường, app hiện được (ảnh TCGplayer, chữ tiếng Anh, nhãn "Chưa dịch", lọc theo domain/loại chạy).
- [ ] version.json sinh đúng (sha256 khớp file).
- [ ] APK: build xanh; logic cập nhật kiểm bằng test đơn vị Java hoặc chạy trên emulator nếu có; tối thiểu: tải lỗi/sha sai thì không áp dụng; localStorage không đổi sau cập nhật. Ghi rõ phần chưa kiểm được trên máy thật.
- [ ] Web: SW cache file mới; offline vẫn chạy; console 0 lỗi.

## 7. Rủi ro & cách xử lý
- Repo gốc đổi cấu trúc dữ liệu (RB_FIELDS) → app vỡ: workflow kiểm `RB_FIELDS` không đổi trước khi commit, đổi thì dừng và mở issue/thông báo trong log.
- tcgcsv thiếu domain/ảnh cho set mới: thẻ vẫn hiện với dữ liệu có, trường thiếu để trống.
- Cập nhật APK dở dang: ghi vào thư mục tạm, chỉ đổi khi đủ file và đúng sha.

## 8. Hướng dẫn cho executor
- Làm sau (hoặc cùng) phần dữ liệu của brief giá; phần sửa HTML/JS chỉ làm sau khi task Hextech đã commit.
- File được sửa: `.github/workflows/*.yml`, `tools/*.py` (mới), `data/index.json`, `data/extra_cards.js`, `version.json` (mới, sinh tự động), `index.html`, `desktop/index.html`, `sw.js`, `android/**`.
- Gặp mơ hồ hoặc cần đổi scope: DỪNG và báo lại.

## 9. Câu hỏi còn mở
(trống)
