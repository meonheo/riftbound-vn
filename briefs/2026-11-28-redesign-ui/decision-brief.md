# Decision Brief: Thiết kế lại UI Riftbound VN (mobile + desktop)
Ngày: 2026-11-28 · Trạng thái: CONFIRMED (2026-11-28)

## 1. Bối cảnh & mục tiêu
App hiện tại (v5.7) dùng phong cách brutalist: nền mustard, viền đen 1.5px, font mono IBM Plex, không bo góc. Người dùng thấy UI: trông chung chung/thiếu đẹp, khó dùng/khó tìm, xem thẻ chưa "đã", build deck và in proxy rườm rà.
Mục tiêu: làm lại giao diện và bố cục cả bản mobile (`index.html`) lẫn desktop (`desktop/index.html`) theo hướng **sạch, hiện đại, tối giản**, ưu tiên ảnh thẻ, dễ tìm, dễ đọc bản dịch.

## 2. Scope
### In scope
- Design system mới dùng chung 2 bản: màu, typography, spacing, bo góc, bóng, trạng thái (hover/active/focus/disabled), sáng + tối.
- Mobile: thư viện (lưới + tìm + lọc), chi tiết thẻ (ảnh, bản dịch, keyword, tag BANNED, vuốt chuyển thẻ, zoom), deck (danh sách / xem thẻ / tạo-sửa), keyword, cài đặt, thanh điều hướng.
- Desktop: thư viện 2 cột, build deck, in proxy A4, keyword.
- Làm lại bố cục và luồng thao tác ở những chỗ khó dùng (bộ lọc, tìm kiếm, tạo deck, in).
- Tăng phiên bản `APP_VER`, cập nhật cache trong `sw.js` để bản mới thay bản cũ đã cài.
- **Tính năng mới (người dùng bổ sung): thêm thẻ vào deck / bulk ngay từ màn chi tiết thẻ.**
  - Màn chi tiết thẻ có 2 nút: "Thêm vào deck" và "Thêm vào bulk".
  - "Thêm vào deck": chọn deck đã lưu (hoặc tạo deck mới), thẻ được cộng 1 bản vào deck đó.
  - **Thư viện Bulk**: kho thẻ người dùng đang sở hữu (mã thẻ + số lượng), lưu localStorage. Có màn xem/sửa số lượng/xóa, tìm kiếm.
  - Dấu hiệu "đã có trong bulk" (kèm số lượng) trên lưới thư viện và trên chi tiết thẻ. Trong xem deck (và trong màn tạo/sửa deck), thẻ nào có trong bulk thì gắn tag "Có trong bulk" kèm số lượng đang có so với số cần (vd 2/3); thẻ chưa đủ thì đánh dấu thiếu bao nhiêu.
  - **Export bulk ra file .txt** để chia sẻ, và **import** file .txt cùng định dạng (hợp nhất/ghi đè theo lựa chọn). Dùng chung được cho người cùng sở hữu một bộ bulk.
  - Có ở cả mobile và desktop.

### Out of scope
- Dữ liệu thẻ, bản dịch, glossary, banned (`data/*`, `desktop/data/*`) và ảnh (`img/`, `icons/`).
- Logic nghiệp vụ: parse deck, lọc, tìm kiếm, vuốt thẻ, lưu localStorage, offline/PWA. Chỉ đổi khi bố cục mới bắt buộc, và phải giữ hành vi cũ.
- Thêm dịch vụ build, framework, dependency mới. Giữ dạng HTML tĩnh một file mỗi bản.
- Dịch thêm set mới, tính năng ngoài danh sách ở In scope (tài khoản, đồng bộ cloud, chia sẻ bulk qua server...).
- Đổi icon/manifest, trừ `theme-color` cho khớp màu mới.

## 3. Quyết định đã chốt (kèm lý do)
1. Phạm vi cả hai bản, dùng chung design tokens: để hai bản nhất quán, sửa một nơi.
2. Làm lại cả bố cục (người dùng chọn): sửa đúng các điểm đau, không chỉ đổi màu.
3. Phong cách sạch, hiện đại, tối giản (người dùng chọn): nhiều khoảng trắng, bo góc vừa phải, bóng nhẹ, ảnh thẻ là trung tâm, bỏ viền đen dày.
4. Font: dùng font hệ thống (system-ui) cho giao diện, giữ mono chỉ cho mã thẻ/số. Lý do: bỏ phụ thuộc Google Fonts, chạy offline, nhanh hơn, dễ đọc tiếng Việt có dấu. **(Đề xuất, người dùng có thể đổi.)**
5. **Màu/phong cách (ĐÃ ĐỔI 2026-11-28 theo người dùng): kiểu iOS / macOS.** Nền grouped `#F2F2F7` (tối `#000` / card `#1C1C1E`), card trắng bo 12px, đường kẻ 0.5px `#C6C6C8`, màu nhấn duy nhất là xanh hệ thống `#007AFF` (tối `#0A84FF`), chữ `#000`/phụ `#8E8E93`, font `-apple-system, "SF Pro", system-ui`. Thanh trên/dưới mờ kính (backdrop-filter blur), điều hướng dạng tab bar iOS, bộ lọc dạng segmented control / sheet, nút dạng pill hoặc bo 10px, tag "có trong bulk" xanh lá hệ thống `#34C759` nền nhạt, tag thiếu cam `#FF9500` nền nhạt. Bỏ hoàn toàn mustard/tangerine. Màu miền chỉ làm điểm nhấn nhỏ. Sáng + tối đều giữ. `theme-color` cập nhật cho khớp.
   **Bổ sung (2026-11-28, người dùng chọn style E · Liquid glass sau khi xem bản A):** giữ nền tảng A, thêm lớp liquid glass cho lớp điều hướng và nút nổi: tab bar mobile thành viên thuốc kính nổi (cách mép 12-14px, nội dung cuộn bên dưới), ô tìm kiếm kính nổi, nút quay lại tròn kính trên chi tiết thẻ, nút phụ "Vào bulk" là kính; nút chính vẫn xanh đặc. Desktop: sidebar và toolbar kính. Nội dung (ảnh thẻ, chữ bản dịch) giữ nền đặc. Dự phòng nền đặc khi `prefers-reduced-transparency: reduce` hoặc trình duyệt không hỗ trợ `backdrop-filter`.
   **Bổ sung 2 (2026-11-28, người dùng chọn):** thêm mục "Phong cách" trong Cài đặt (mobile) và chân sidebar (desktop) để đổi giữa 3 style: E · Liquid glass (mặc định), G · Hextech, D · Linear tối giản. Độc lập với Sáng/Tối/Auto, lưu `localStorage` khóa `rb_style` (`glass|hextech|linear`), áp bằng `html[data-style]` trước khi vẽ trang, dùng chung giữa mobile và desktop. Chỉ đổi bộ biến CSS, không đổi bố cục.
6. Trước khi viết code: dựng mockup các màn chính để người dùng duyệt (mục 8, bước 1), theo playbook ui-taste "ảnh trước, code sau".
7. Bulk: lưu dạng `mã thẻ → số lượng`; file .txt export dùng định dạng dòng `<số lượng> <tên thẻ>` (giống định dạng deck app đã parse được), mỗi dòng một thẻ, kèm dòng tiêu đề `Bulk:`. Lý do: người dùng khác đọc được bằng mắt, tái dùng parser deck, không phụ thuộc mã thẻ nội bộ. Thẻ biến thể gộp theo tên. **(Đề xuất.)**
8. Giữ kiến trúc hiện tại (một file HTML, JS thuần, đăng ký `sw.js`), chỉ thay CSS/markup/render.

## 4. Phương án đã cân nhắc nhưng loại
- Chỉ đổi giao diện, giữ bố cục: người dùng đã chọn làm lại bố cục.
- Chuyển sang framework (React/Vue) hoặc thêm bước build: làm tăng độ phức tạp, mất tính đơn giản deploy GitHub Pages.
- Giữ phong cách brutalist/mustard: không khớp hướng "sạch, hiện đại, tối giản".
- Hướng game huyền ảo tối: người dùng không chọn.

## 5. Ràng buộc
- Chạy trên GitHub Pages, offline sau lần tải đầu (PWA), không cần mạng ngoài ảnh set chưa dịch.
- Làm việc trong `E:\Claude Code\riftbound-vn`, nhánh đang checkout, không đổi nhánh. Không push khi chưa được yêu cầu.
- Tiếng Việt cho mọi chuỗi giao diện hiện có.
- Màn hình mục tiêu: điện thoại dọc 360-430px; desktop 1280px+; kiểm tra thêm ở ~768px.
- Accessibility cơ bản: tương phản chữ đạt WCAG AA, vùng chạm tối thiểu 44px trên mobile, focus nhìn thấy được trên desktop.

## 6. Definition of Done
- [ ] Có mockup (ảnh) cho các màn chính của mobile và desktop, người dùng đã duyệt trước khi code.
- [ ] Mobile: thư viện, chi tiết thẻ, deck (3 màn), keyword, cài đặt đều dùng design system mới; screenshot ở 390px sáng + tối.
- [ ] Desktop: thư viện, build deck, in proxy A4, keyword dùng design system mới; screenshot ở 1440px sáng + tối.
- [ ] Mọi chức năng cũ còn chạy: tìm, lọc (set, miền, banned, loại, biến thể), vuốt/chuyển thẻ trước-sau, zoom, tag BANNED, lưu/sửa/xóa deck, parse deck, in A4, đổi sáng/tối. Kiểm tra thủ công từng mục, ghi lại.
- [ ] Từ chi tiết thẻ, "Thêm vào deck" cộng đúng 1 bản vào deck chọn (hoặc deck mới); "Thêm vào bulk" cộng 1 bản vào bulk; dữ liệu còn sau khi tải lại trang.
- [ ] Màn Bulk: xem, tìm, tăng/giảm/xóa số lượng; lưới thư viện và chi tiết thẻ hiện số lượng đang có.
- [ ] Trong deck, mọi thẻ có trong bulk đều có tag "Có trong bulk" với số lượng đúng (có/cần); thẻ không có trong bulk không có tag; thẻ chưa đủ hiện đúng số thiếu. Tag cập nhật ngay khi sửa bulk hoặc deck.
- [ ] Export bulk ra .txt (tải về/chia sẻ được), import lại đúng file đó cho kết quả giống ban đầu; thử với file có tên thẻ không tồn tại (báo lỗi rõ, không làm hỏng dữ liệu).
- [ ] Không còn lỗi trong console khi tải và thao tác chính (mobile + desktop).
- [ ] Offline: sau khi tải một lần, tắt mạng vẫn mở được app; `sw.js` cache đúng file mới, `APP_VER` đã tăng.
- [ ] Không còn phụ thuộc Google Fonts (nếu chốt mục 3.4).
- [ ] Không sửa `data/`, `desktop/data/`, `img/`, `icons/` (kiểm bằng `git diff --stat`).
- [ ] Có receipt kiểm chứng trực quan (capture, trạng thái đã thử) theo ui-taste, nêu rõ phần chưa kiểm được.

## 7. Rủi ro & cách xử lý
- Làm lại bố cục dễ phá logic vuốt thẻ/lọc: giữ nguyên các hàm JS, chỉ đổi markup/CSS; chạy kiểm tra hành vi sau từng màn.
- Cache service worker giữ bản cũ: tăng version cache, thử cập nhật từ bản cũ.
- File 45KB (mobile) và 34KB (desktop) gộp CSS+JS: sửa lớn dễ xung đột; thực hiện theo từng màn, commit-able từng bước.
- Mockup khác thực tế khi dựng: so sánh lại với mockup, sửa lệch rõ rệt.

## 8. Hướng dẫn cho executor
- File được phép sửa: `index.html`, `desktop/index.html`, `sw.js`, `manifest.webmanifest` (chỉ màu theme), `README.md` (nếu cần), và thư mục `briefs/`. Không sửa gì khác.
- Thứ tự:
  1. (Opus) Lập mockup các màn chính, trình người dùng duyệt. Không code trước khi được duyệt.
  2. Design tokens + component dùng chung.
  3. Mobile: thư viện → chi tiết thẻ → deck → keyword → cài đặt.
  4. Desktop: thư viện → build deck → in A4 → keyword.
  5. `sw.js`, `APP_VER`, kiểm thử, báo cáo đối chiếu DoD.
- Gặp mơ hồ hoặc cần đổi scope: DỪNG và báo lại, không tự quyết.

## 9. Câu hỏi còn mở
(Không còn. Người dùng đã chốt brief cùng toàn bộ đề xuất mặc định: font hệ thống, màu nhấn mustard/tangerine, bulk lưu số lượng theo thẻ, export/import dạng `<số lượng> <tên thẻ>`, biến thể gộp theo tên, import hỏi Cộng dồn/Thay thế.)

## Bổ sung 3 (2026-11-28, người dùng chốt qua mockup): style "Kính" → Glassmorphism theo rune
- Thay vật liệu Liquid glass bằng kính mờ kiểu Mica: blur ~28px + saturate, viền sáng 1px, highlight mép trên, grain nhẹ phủ nền.
- Màn chi tiết thẻ (mobile toàn màn, desktop panel chi tiết): nền gradient theo màu rune của thẻ, đổi khi chuyển thẻ.
  - Sáng: pastel rune → màu rune (2 rune: pastel A → rune A → rune B). Kính trắng đục, chữ đen; nút chính nền rune đậm chữ trắng.
  - Tối: màu rune → đen đặc (2 rune: rune A → rune B → đen). Kính trong, chữ trắng; nút chính nền trắng chữ rune đậm.
  - Colorless: sáng = trắng đặc, tối = đen đặc.
- Các màn khác trong style này: nền trung tính (xám nhạt / đen) + grain, cùng vật liệu kính.
- Giữ khóa `rb_style=glass` để người dùng cũ không mất lựa chọn; nhãn hiển thị đổi thành "Kính mica".

## Bổ sung 4 (2026-11-28, người dùng duyệt mockup): Hextech theo theme Legacy của Showdown Calc
- Nguồn tham chiếu: E:\RiftboundShowdown\web\showdown-calc.html (theme `legacy`): token `--ink #05080f --panel #0a111d --panel-2 #101a2a --panel-3 #172338 --gold #c7a362 --gold-hi #f2d99c --gold-lo #5e4a29 --fg #ece4d1 --muted #8a90a3`, khung `.frame` (clip-path vát góc `--c`, viền vàng gradient + vệt sáng quét `sweep`, đường viền trong mờ inset), `.glow` (bloom radial "thở" + grain soft-light có mask), `.gem` đá thoi, `.orn` hoa văn mép trên, nút `.btn` / `[aria-pressed=true]` vàng.
- Hextech LUÔN TỐI: bỏ qua Sáng/Tối (data-theme không ảnh hưởng khi data-style=hextech).
- Font không chân: Josefin Sans (tiêu đề/nút/nhãn: in hoa, letter-spacing .1–.18em) + Lexend (nội dung). Tự host woff2 trong repo (`fonts/`, OFL), precache trong sw.js, có trong APK.
- Bloom/gem/tên thẻ trong màn chi tiết lấy màu theo rune của thẻ (dùng chung helper rune với style Kính mica); colorless = vàng trung tính, không bloom.
- Áp cả mobile và desktop (desktop: panel bento thành khung Legacy).
