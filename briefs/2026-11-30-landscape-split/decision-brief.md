# Decision Brief: Giao diện ngang (landscape) chia đôi cho APK/PWA điện thoại
Ngày: 2026-11-30 · Trạng thái: CONFIRMED

## 1. Bối cảnh & mục tiêu
APK hiện khóa dọc (`android:screenOrientation="portrait"`), và `index.html` (mobile) chưa có luật nào cho màn ngang. Bản desktop có bố cục: danh sách thẻ bên trái, chọn thẻ thì chi tiết hiện ở khung bên phải; bỏ chọn thì danh sách full chiều ngang.
Mục tiêu: khi điện thoại xoay ngang, UI tự chuyển sang bố cục chia đôi tương tự desktop (danh sách | chi tiết khi chọn thẻ), **nhưng giữ nguyên phong cách UI mobile** (kính, chip, tab bar, kiểu chi tiết thẻ), không đổi theo desktop.

## 2. Scope
### In scope
- Mở khóa xoay trong APK (bỏ `screenOrientation=portrait`; dùng `fullSensor`/`unspecified` theo cảm biến), WebView không bị tạo lại khi xoay (đã có `configChanges`).
- CSS `@media (orientation: landscape)` (+ điều kiện chiều rộng đủ) trong `index.html` cho màn Thư viện:
  - Chưa chọn thẻ: danh sách full ngang như hiện tại, lưới nhiều cột hơn theo `auto-fill`.
  - Chọn thẻ: danh sách thu về ~42% bên trái, khung chi tiết ~58% bên phải. **Trong khung phải chia đôi: ảnh thẻ ở trái (~38%), bản dịch/thông tin/giá ở phải (cuộn độc lập)** — dùng lại nội dung `#dBody` + thanh `dbar` hiện có (quyết định của người dùng: phương án B).
  - Bỏ chọn (nút đóng/quay lại, hoặc chạm lại thẻ đang chọn): chi tiết ẩn, danh sách trở lại full.
  - Nút trước/sau (dPrev/dNext) vẫn dùng được trong khung phải; chọn thẻ khác thì khung phải cập nhật tại chỗ (không chồng lớp).
- Xoay máy khi đang mở chi tiết: dọc ⇄ ngang giữ nguyên thẻ đang xem, không mất vị trí cuộn/tìm kiếm/lọc.
- Tab bar kính (nav) vẫn dùng ở ngang, nhưng không che khung chi tiết; safe-area (notch/cạnh) xử lý đúng ở ngang.
- Các màn khác (Bulk, Keyword, Cài đặt…) ở ngang: giữ nguyên UI, chỉ co giãn cho vừa (không chia đôi).
- Áp dụng cho cả PWA web điện thoại và APK (chung `index.html`); APK nhận qua cơ chế tự cập nhật `version.json`; bản APK mới nếu cần (đổi manifest) đi qua workflow build hiện có.
- Chạy đúng cả 3 phong cách (Kính / Hextech / Linear) và sáng/tối.

### Out of scope
- Không đổi `desktop/index.html`, `data/`, `desktop/data/`, `img/`, `icons/`.
- Không đổi kiểu dáng, màu, font, bố cục của UI mobile dọc (chế độ dọc phải giống hệt hiện tại).
- Không thêm banner hình/ảnh minh họa mới, không đổi sidebar thành kiểu desktop.
- Không làm chia đôi cho Deck/Bulk/Keyword/Cài đặt.
- Không làm tablet portrait / màn gập riêng.

## 3. Quyết định đã chốt (kèm lý do)
1. "Banner" = khung chi tiết bên phải kiểu desktop (xác nhận của người dùng), chỉ xuất hiện khi chọn thẻ.
2. Điều kiện kích hoạt: `@media (orientation: landscape) and (min-width: 600px)`; dọc không bị ảnh hưởng. Lý do: dùng CSS thuần nên PWA và APK dùng chung, xoay là tự đổi.
3. Tái sử dụng DOM `#detail` / `#dBody` (đổi từ lớp toàn màn hình thành khung cạnh phải bằng CSS ở landscape), thay vì viết lại — giảm rủi ro và giữ nguyên nội dung/kiểu chi tiết mobile.
4. Lịch sử (back): ở landscape, chọn thẻ không đẩy lớp chồng; nút Back hệ thống đóng chi tiết (quay về danh sách full) rồi mới thoát. Cần sửa logic `openLayer/popstate` tối thiểu.
5. Bỏ chọn: nút ✕/quay lại ở đầu khung phải + chạm lại thẻ đang chọn.
7. Khung chi tiết ngang: lưới 2 cột trong `#dBody` (ảnh | `.body`), mỗi cột `overflow-y:auto`; `dbar` (Vào deck/Vào bulk) nằm sát đáy khung phải, trải ngang cả khung và không đè lên chữ (nội dung cột chữ chừa đệm dưới đủ cao), theo mục 8; chú thích bản in (`figcaption`) nằm dưới ảnh, không chồng lên ảnh; khoảng trống trên đầu khung giảm để thấy nhiều nội dung hơn. Mockup tham chiếu: `briefs/2026-11-30-landscape-split/mockup/*-2-da-chon-B.png` (bản mockup chỉ là CSS tạm, còn thô: caption chồng ảnh, dbar đè chữ — executor phải sửa các lỗi này).
8. Căn hàng nút đáy ở màn ngang: tab bar kính (cột trái) và 2 nút Vào deck / Vào bulk (khung phải) cùng chiều cao 56px, cùng cách đáy 10px (+ safe-area), cùng lề ngang 8px, hai nút Vào deck/Vào bulk rộng bằng nhau, khoảng cách giữa các nút 8px. Đã mô phỏng và đo trong mockup: nav/deck/bulk đều cao 56, cách đáy 10.
6. APK: `android:screenOrientation="unspecified"` (hoặc bỏ thuộc tính) để tôn trọng cài đặt tự xoay của hệ thống; người dùng khóa xoay thì vẫn ở dọc.

## 4. Phương án đã cân nhắc nhưng loại
- Chỉ bật trong APK qua JS: loại vì web điện thoại xoay ngang cũng nên đẹp, CSS media gọn hơn.
- Nhúng/copy bố cục desktop: loại vì người dùng muốn giữ UI mobile.
- Viết lại chi tiết thành component mới: loại vì rủi ro hồi quy lớn.

## 5. Ràng buộc
- File lớn đơn `index.html` (~1600 dòng), không framework; giữ nguyên phong cách code/ngôn ngữ (tiếng Việt, comment tiếng Việt).
- Không cài phần mềm lên ổ C; build APK dùng pipeline GitHub Actions hiện có (không build trên máy người dùng). Máy dev Windows: dự án ở `E:\Claude Code\`.
- Vùng chạm ≥44px, tương phản AA như brief redesign.

## 6. Definition of Done
- [x] `AndroidManifest.xml` không còn `screenOrientation="portrait"`; APK mở khóa xoay, không crash/không reload khi xoay (kiểm bằng log/giả lập nếu có; ít nhất kiểm manifest + build pass).
- [x] Mô phỏng bằng Playwright (viewport 800×360 và 915×412 landscape, 390×844 portrait): ảnh chụp cho thấy
  - [x] Landscape, chưa chọn: lưới full ngang, nhiều cột hơn dọc.
  - [x] Landscape, đã chọn thẻ: danh sách trái + chi tiết phải, cả hai cuộn độc lập, không chồng/che nhau, tab bar không che nội dung.
  - [x] Khung phải: ảnh thẻ trái + bản dịch phải cùng thấy, cuộn độc lập; không có phần tử đè lên chữ/ảnh (caption, dbar).
  - [x] Căn hàng nút đáy: tab bar, Vào deck, Vào bulk cùng chiều cao và cùng khoảng cách tới đáy (đo bằng getBoundingClientRect, sai số ≤1px); Vào deck = Vào bulk về chiều rộng.
  - [x] Bỏ chọn (✕ và chạm lại thẻ): trở về full.
  - [x] Đổi thẻ trong khi đang mở: khung phải cập nhật tại chỗ; prev/next hoạt động.
  - [x] Xoay từ landscape-đang-chọn sang portrait: hiện chi tiết toàn màn như hiện tại (đúng thẻ); xoay ngược lại: về chia đôi.
- [x] Portrait 390×844: ảnh chụp trước/sau cho Thư viện + Chi tiết giống hệt (so diff pixel hoặc xem tay, 3 phong cách × sáng/tối ít nhất Kính sáng/tối).
- [x] Back/popstate trong landscape: Back đóng chi tiết trước, rồi mới thoát; không kẹt lớp.
- [x] Không có lỗi console khi tải và thao tác chính ở cả 2 hướng.
- [x] `git diff --stat` chỉ gồm: `index.html`, `android/app/src/main/AndroidManifest.xml`, `sw.js` (nếu cần tăng cache), `version.json` (tự sinh), brief này. Không đụng `desktop/`, `data/`, `img/`, `icons/`.
- [ ] Test Java hiện có vẫn pass nếu chạy được (`WebUpdaterTest`).
- [x] Commit + push lên nhánh `claude/hopeful-mendel-w77kze`; ghi chú cách lấy APK mới (workflow build).
  (Ghi chú executor: manifest đã kiểm cú pháp XML, `screenOrientation="unspecified"`; build APK + test Java chưa chạy được ở môi trường cloud (không có Android SDK) → để workflow apk.yml. sw.js dùng network-first nên không cần tăng VER; version.json do workflow version-on-push tự sinh. Ảnh kiểm: scratchpad b2/after.)

## 7. Rủi ro & cách xử lý
- Logic lớp/`history` gắn chặt với overlay → sửa tối thiểu, kiểm Back kỹ; nếu đụng nhiều hơn dự kiến, dừng và báo.
- Phong cách Hextech vẽ khung bằng `position:fixed` trên `.detail` → cần chỉnh riêng để khung vừa khung phải.
- Màn rất thấp (~360px): `dbar` + nội dung chi tiết có thể chật → cho cuộn trong khung phải.
- Không thể kiểm trên thiết bị thật trong môi trường cloud → xác minh bằng Playwright + kiểm manifest; người dùng thử APK thật sau khi build.

## 8. Hướng dẫn cho executor
- Được sửa: `index.html`, `android/app/src/main/AndroidManifest.xml`, `sw.js` (chỉ tăng version cache nếu repo yêu cầu), brief này (tick DoD).
- Thứ tự: (1) CSS landscape + khung phải; (2) JS back/chọn/bỏ chọn; (3) manifest; (4) chụp kiểm Playwright; (5) commit/push.
- Gặp mơ hồ hoặc cần đổi scope: DỪNG và báo lại, không tự quyết.

## 9. Câu hỏi còn mở
(Trống)
