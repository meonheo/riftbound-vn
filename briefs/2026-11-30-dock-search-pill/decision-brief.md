# Decision Brief: Dock dưới — tab bar thu lại, nút tìm kiếm + pill Lưới/Danh sách đặt kế bên
Ngày: 2026-11-30 · Trạng thái: CONFIRMED (người dùng cho phép tự làm mockup và thực thi, không cần duyệt lại)

## 1. Bối cảnh & mục tiêu
Sau bản full-width, ở màn ngang tab bar bị quá dài và thanh Lưới/Danh sách nằm cùng hàng ô tìm kiếm phía trên. Người dùng muốn: tab bar thu lại như cũ; pill Lưới/Danh sách chuyển xuống dưới, nằm kế bên (bên phải) tab bar, tách riêng (không gộp chung một thanh); ô tìm kiếm phía trên ẩn đi, biến thành một nút nằm kế bên pill. Áp dụng cả màn ngang và dọc.

## 2. Scope
### In scope (chỉ mobile `index.html`)
- **Dock dưới** chỉ hiện ở 3 màn có danh sách: Thư viện, Bulk, Keyword (ẩn ở Deck, Cài đặt, và khi mở chi tiết toàn màn). Gồm 2 phần tử kính riêng biệt: pill Lưới | Danh sách (bên trái) và nút tròn tìm kiếm (🔍) nằm BÊN PHẢI pill (người dùng chỉnh sau khi xem kết quả) (dùng lại logic `[data-vm]`, `setView`, khóa `rb_view` — chỉ có MỘT bản pill dùng chung, bỏ các bản pill trong header của 3 màn).
- **Màn ngang không chia đôi:** tab bar thu lại như trước khi full-width (rộng tối đa 520px, bám trái, cao 56px); nút tìm kiếm (56px tròn) + pill (cao 56px, rộng ~200px) nằm cùng hàng bên phải, cách nhau 8px, cách đáy 10px, lề phải 12px (+ safe-area). Khi bề ngang không đủ thì tab bar co lại (không đè lên nhóm bên phải).
- **Màn ngang đang chia đôi (đã chọn thẻ ở Thư viện) và màn dọc:** tab bar giữ vị trí hiện tại (dọc: full chiều ngang như bản gốc; chia đôi: trong nửa trái); nhóm nút tìm kiếm + pill nằm ngay phía trên tab bar, căn phải (trong nửa trái nếu chia đôi), cao 44px, cách tab bar 10px. (Không đủ chỗ để cùng hàng.)
- **Ô tìm kiếm trên cùng bị ẩn** ở Thư viện/Bulk/Keyword. Bấm nút 🔍 → mở thanh tìm kiếm kính nổi ở đầu màn (tự focus, giữ `#q/#qb/#qk` và logic lọc hiện có); đóng bằng ✕/Enter/Escape/chạm ra ngoài khi ô trống; nếu ô đang có chữ thì thanh được giữ mở hoặc nút 🔍 hiện chấm báo "đang lọc" (chọn 1 trong 2, ghi rõ khi báo cáo). Chip lọc (Lọc, set) ở Thư viện giữ nguyên ở đầu màn.
- Giữ nguyên: logic Lưới/Danh sách, thanh pill của Deck (`rb_dkview`) và mục Ngôn ngữ, xuất .txt, chia đôi 50-50, hàng nút đáy 56px/10px trong chế độ chia đôi, viền kính 0.5px.
- Chạy ở cả 3 phong cách hiện có và sáng/tối.

### Out of scope
- `desktop/`, `android/`, `data/`, `tools/`, workflow; thay đổi logic dữ liệu; Deck/Cài đặt (không có dock); thêm tính năng mới ngoài mô tả.

## 3. Quyết định đã chốt
1. Dock = 2 phần tử kính riêng (nút tròn + pill), không gộp một thanh (người dùng yêu cầu).
2. Một bản pill dùng chung ở dock (đổi ở màn nào thì cả 3 màn đổi — đã là hành vi hiện tại).
3. Tab bar thu về max 520px bám trái ở màn ngang thường.
4. Dọc/chia đôi: nhóm nút xếp phía trên tab bar vì không đủ chỗ cùng hàng (diễn giải của "áp dụng như trên" cho màn dọc).
5. Thanh tìm kiếm mở bằng nút, dạng nổi ở đầu màn.

## 4. Phương án đã loại
- Gộp nút + pill + tab bar làm một thanh: người dùng bảo không gộp.
- Giữ ô tìm kiếm phía trên: người dùng muốn ẩn, thành một nút.

## 5. Ràng buộc
- Một file `index.html` không framework, comment tiếng Việt; vùng chạm ≥44px; không phá viền kính inset-shadow 0.5px, `.gback/.gpill` vẽ bằng `::before`.
- Dùng `env(safe-area-inset-*)`.

## 6. Definition of Done
- [x] Màn ngang 844×390 và 915×412, Thư viện/Bulk/Keyword chưa chia đôi: tab bar rộng ≤520px, bám trái; nút 🔍 và pill nằm cùng hàng với tab bar, bên phải; tab bar, nút 🔍, pill cùng cao 56px và cùng cách đáy 10px (±1px); không phần tử nào đè nhau (đo `getBoundingClientRect`).
- [x] Màn ngang chia đôi: nhóm 🔍 + pill nằm trong nửa trái, ngay trên tab bar, không đè chi tiết bên phải; hàng nút đáy (tab bar, Vào deck, Vào bulk) vẫn 56px/10px.
- [x] Màn dọc 390×844: nhóm 🔍 + pill căn phải ngay trên tab bar (cao 44px, cách 10px), không che nội dung quan trọng; tab bar giữ như bản gốc.
- [x] Ô tìm kiếm phía trên không còn hiện ở Thư viện/Bulk/Keyword; bấm 🔍 mở thanh tìm kiếm, gõ chữ lọc đúng như trước, đóng được; trạng thái "đang lọc" được báo; `#q/#qb/#qk` vẫn hoạt động.
- [x] Pill Lưới/Danh sách ở dock hoạt động và đồng bộ 3 màn, lưu qua tải lại; không còn pill trùng trong header; Deck không bị ảnh hưởng.
- [x] Deck, Cài đặt, chi tiết toàn màn: không hiện dock.
- [x] Ảnh chụp Playwright: Thư viện, Bulk, Keyword × (ngang, chia đôi, dọc) × (sáng, tối) ở style Kính (và Linear: chụp 1 màn kiểm).
- [x] Không lỗi console; tab bar vẫn chuyển màn được; chia đôi, Back, xoay vẫn đúng.
- [x] `git diff --stat` chỉ gồm `index.html` + brief này; commit + push nhánh `claude/hopeful-mendel-w77kze`.

## 7. Rủi ro
- Dock che hàng thẻ cuối: thêm `padding-bottom` cho danh sách (màn dọc cần chừa cho dock + tab bar).
- Bàn phím mở khi gõ tìm kiếm có thể đẩy dock: dock ẩn khi thanh tìm kiếm đang mở.
- Chạm xuyên qua dock: dùng vùng chạm đúng các phần tử, không phủ cả hàng.

## 8. Hướng dẫn cho executor
- Chỉ sửa `index.html` (+ tick DoD trong brief này). Mockup (ảnh, CSS tạm) ở `briefs/2026-11-30-dock-search-pill/mockup/`; script tạo: /tmp/claude-0/-home-user-riftbound-vn/3f7e7856-8dc5-54aa-863f-bac81331ff03/scratchpad/mock6.js (gợi ý, còn thô).
- Gặp mơ hồ hoặc cần đổi scope: DỪNG và báo lại.

## 10. Chỉnh sửa lần 2 (người dùng, sau khi xem kết quả) — thay thế mục dock ở trên
- Pill Lưới/Danh sách **rời khỏi dock**, lên **góc phải trên, cùng hàng với chip bộ lọc** (Thư viện: hàng chip "Lọc ▾ · Radiance…", pill nằm sát lề phải hàng đó). Bulk và Keyword không có chip lọc: pill nằm sát lề phải ở hàng dưới tiêu đề (chỗ ô tìm kiếm cũ). Vẫn MỘT lựa chọn dùng chung (`rb_view`, `[data-vm]` render nhiều phần tử được), vẫn dạng pill, cao 44px ở ngang / 38-40px ở dọc.
- **Nút tìm kiếm (🔍) ở lại dưới, nằm KẾ BÊN thanh tab**, sát bên phải thanh tab: dock chỉ còn nút này.
  - Ngang không chia đôi: tab bar ≤520px bám trái như hiện tại, nút 🔍 tròn 56px ngay bên phải tab bar (khe 8px), cùng cao 56px và cùng cách đáy 10px.
  - Dọc và chia đôi: tab bar co ngắn lại chừa chỗ, nút 🔍 tròn nằm cùng hàng ngay bên phải tab bar (dọc: nút ở mép phải màn, lề 14px; chia đôi: trong nửa trái), cùng chiều cao và cách đáy với tab bar (không còn xếp phía trên tab bar). Chiều rộng tab bar còn đủ 5 tab đọc được (≥ ~290px ở 390px).
- Giữ nguyên: thanh tìm kiếm nổi khi bấm 🔍, chấm "đang lọc", ẩn dock ở Deck/Cài đặt/chi tiết toàn màn, chia đôi 50-50, viền kính 0.5px.
- DoD bổ sung: (a) đo hình học: pill ở Thư viện cùng hàng (chênh tâm dọc ≤2px) với chip Lọc và sát lề phải; (b) nút 🔍 ở ngang/dọc/chia đôi nằm sát phải tab bar, cùng cao và cùng bottom với tab bar (±1px), không đè nhau; (c) tab bar dọc 390px vẫn hiển thị đủ 5 tab; (d) ảnh chụp Thư viện/Bulk/Keyword × ngang/chia đôi/dọc × sáng/tối; (e) không lỗi console; pill đồng bộ 3 màn, lưu qua reload.

### Tiến độ phần 10 (DoD bổ sung a-e): đã thực thi và kiểm bằng Playwright
- [x] (a) [x] (b) [x] (c) [x] (d) [x] (e) — xem báo cáo executor và commit.
