# Decision Brief: Giá thẻ TCGplayer (USD + VND)
Ngày: 2026-11-28 · Trạng thái: CONFIRMED (2026-11-28)

## 1. Bối cảnh & mục tiêu
Người dùng muốn xem giá từng thẻ Riftbound theo TCGplayer, quy đổi USD và VND, trong cả bản web (mobile + desktop) và APK, kể cả khi offline (giá lần cập nhật gần nhất).

## 2. Scope
### In scope
- Pipeline dữ liệu: script lấy giá từ tcgcsv.com (bản công bố lại giá TCGplayer, category 89 = Riftbound, cập nhật mỗi ngày) + tỷ giá USD→VND từ open.er-api.com, ghi `data/prices.json`.
- GitHub Actions chạy mỗi ngày (và chạy tay được) để cập nhật `data/prices.json` rồi commit vào main của fork → GitHub Pages tự cập nhật.
- Hiển thị (mobile + desktop, cả 3 phong cách):
  1. Chi tiết thẻ: giá Market bản thường và bản Foil, mỗi dòng USD + VND, kèm ngày cập nhật và link "Xem trên TCGplayer".
  2. Góc thẻ trên lưới thư viện: nhãn nhỏ giá Market bản thường (USD).
  3. Deck: tổng giá trị deck và tổng tiền phần còn thiếu so với bulk (USD + VND).
  4. Bulk: tổng giá trị bộ sưu tập (USD + VND).
- APK: đóng gói `data/prices.json` lúc build; khi có mạng thì tải bản mới từ GitHub Pages của fork, lỗi/offline thì dùng bản đóng gói hoặc bản đã lưu.

### Out of scope
- Cardmarket/giá EU, lịch sử giá, biểu đồ, cảnh báo giá.
- Giá Low/Mid/High (chỉ Market).
- Ô nhập tỷ giá tay.
- Sản phẩm không phải thẻ đơn (booster, bundle) và các group promo/bundle không có mã thẻ khớp với app.

## 3. Quyết định đã chốt (kèm lý do)
1. Nguồn giá: tcgcsv.com (miễn phí, không cần API key, có số thẻ `NNN[a]/TTT` khớp mã ảnh app `<set>-NNN[a]-TTT`). TCGplayer API chính thức đã đóng đăng ký mới.
2. Loại giá: Market price (người dùng chọn) — giá giao dịch gần đây. Không có Market → hiện "—", không tự lấy Low/Mid.
3. Foil: hiện cả thường và Foil ở chi tiết thẻ; lưới chỉ hiện giá thường (người dùng chọn).
4. Tỷ giá: tự cập nhật mỗi ngày từ open.er-api.com cùng lúc với giá (người dùng chọn).
5. Định dạng: USD `$1.47` (2 số lẻ; ≥ $100 làm tròn số nguyên); VND làm tròn đến 1.000 ₫, viết `≈ 38.000 ₫`.
6. Dữ liệu là file JSON tĩnh trong repo, sinh bởi Actions — app không gọi thẳng tcgcsv/TCGplayer (tránh CORS, nhẹ máy, chạy offline).
7. Giá bulk/deck theo tên thẻ (bulk gộp biến thể theo tên): dùng giá bản thường của bản in gốc (không phải biến thể); không có giá gốc thì lấy giá thấp nhất trong các bản in cùng tên. Deck desktop có chọn art cụ thể → dùng giá của art đó.
8. Commit giá hằng ngày KHÔNG kích hoạt build APK mới (loại `data/prices.json` khỏi paths của apk.yml) để không sinh Release mỗi ngày; APK tự tải giá mới khi có mạng.

## 4. Phương án đã cân nhắc nhưng loại
- Gọi TCGplayer API: cần khóa partner, không cấp mới.
- App tải thẳng tcgcsv: ~15 file/ngày, có thể bị chặn CORS, không chạy offline.
- Cào trang TCGplayer: trái điều khoản, dễ vỡ.

## 5. Ràng buộc
- Repo fork `bntienhuy96-png/riftbound-vn`, nhánh main; Pages build từ main /.
- Không đụng dữ liệu bản dịch (`data/vi_*`, `data/cards.js`...), ảnh, icon.
- Phải tương thích 3 phong cách (Kính mica, Hextech, Linear) × Sáng/Tối, tương phản ≥ 4.5:1.
- Ghi rõ nguồn: "Giá TCGplayer (Market) qua tcgcsv.com · tỷ giá open.er-api.com · cập nhật <ngày>".

## 6. Definition of Done
- [ ] `tools/fetch_prices.py` chạy được (Python 3 chuẩn, không thư viện ngoài) và sinh `data/prices.json` dạng `{"d":"<ISO ngày>","r":<VND/USD>,"p":{"<code>":[normal|null, foil|null]}}`; in ra số mã khớp / không khớp với `data/cards.js`.
- [ ] Tỷ lệ khớp: ≥ 95% thẻ của 5 set đã dịch (RAD, VEN, UNL, SFD, OGN/OGS) có ít nhất một giá; danh sách không khớp ghi trong báo cáo.
- [ ] `.github/workflows/prices.yml`: cron mỗi ngày + workflow_dispatch, chỉ commit khi file đổi; chạy thành công 1 lần trên GitHub (có link run).
- [ ] apk.yml: thêm `data/prices.json` vào assets nhưng commit chỉ đổi file này không kích hoạt build APK.
- [ ] Mobile + desktop: chi tiết thẻ hiện giá thường + Foil (USD + VND) đúng với JSON cho ít nhất 3 thẻ kiểm tay; thẻ không có giá hiện "—".
- [ ] Lưới thư viện có nhãn giá; không che số bulk ×N.
- [ ] Deck: tổng giá trị và tổng phần thiếu đúng (kiểm tay 1 deck); Bulk: tổng giá trị đúng.
- [ ] APK/offline: tắt mạng vẫn thấy giá; có mạng thì lấy bản mới (kiểm logic bằng test web với URL giả lập).
- [ ] 3 phong cách × sáng/tối: screenshot chi tiết + lưới, tương phản đạt; console 0 lỗi; luồng cũ không vỡ.

## 7. Rủi ro & cách xử lý
- tcgcsv đổi định dạng / ngừng: script báo lỗi, giữ file cũ (không ghi đè bằng rỗng).
- Số thẻ lạ (promo, overnumbered, ký hiệu đặc biệt): bỏ qua và liệt kê, không đoán.
- Tỷ giá API lỗi: giữ tỷ giá cũ trong file.
- Giá TCGplayer là thị trường Mỹ, khác giá Việt Nam: ghi chú nhỏ "giá tham khảo thị trường Mỹ".

## 8. Hướng dẫn cho executor
- Thứ tự: (A) pipeline dữ liệu + workflow — làm được ngay, không đụng HTML; (B) UI hiển thị — chỉ làm SAU khi task Hextech đang chạy trên index.html/desktop/index.html xong và được commit.
- File được sửa: `tools/fetch_prices.py` (mới), `data/prices.json` (mới), `.github/workflows/prices.yml` (mới), `.github/workflows/apk.yml`, `index.html`, `desktop/index.html`, `sw.js`, `android/app/src/main/java/**/MainActivity.java` (nếu cần cho việc tải giá mới).
- Gặp mơ hồ hoặc cần đổi scope: DỪNG và báo lại.

## 9. Câu hỏi còn mở
(trống)
