# Decision Brief: Tự cập nhật theo mỗi lần push + giá theo từng bản in
Ngày: 2026-11-29 · Trạng thái: CONFIRMED (2026-11-29)

## 1. Bối cảnh & mục tiêu
(a) Người dùng muốn mỗi lần push lên GitHub là app tự cập nhật, không phải làm thêm bước nào. Hiện bản web đã tự cập nhật (GitHub Pages), nhưng APK chỉ nhận phần web mới khi `version.json` được sinh lại — đang làm tay hoặc chờ workflow dữ liệu hằng ngày. Phần mã Android đổi thì vẫn phải cài APK mới mà app không báo.
(b) Màn chi tiết thẻ chỉ hiện giá của lá đang mở; các bản in khác cùng tên (Alt Art, Signature, Overnumbered "ON"/★) hiện ảnh nhưng không xem được giá. Bấm ảnh hiện là phóng to.

## 2. Scope
### In scope
A1. Workflow `.github/workflows/version-on-push.yml`: mỗi push lên main (bỏ qua commit chỉ đổi `version.json`) chạy `python tools/build_index.py --from-git` và commit `version.json` nếu đổi (bot github-actions). → Push gì lên, APK cũng tự tải phần web mới khi mở app.
A2. Báo có APK mới: APK đọc phiên bản bản thân (versionCode) qua cầu nối `RBAndroid.appVersion()`; khi có mạng, app hỏi Release mới nhất của fork (GitHub API `releases/latest`, tag `apk-<số>`); số lớn hơn versionCode đang cài → hiện thông báo "Có bản APK mới (#N) — Tải về" (mở link tải trong trình duyệt) ở toast và một dòng trong Cài đặt. Tối đa 1 lần kiểm/ngày, lỗi mạng thì im lặng.
B1. Mobile + desktop, màn chi tiết thẻ: bấm vào một ảnh bản in = CHỌN bản đó (viền nổi bật), khối "Giá TCGplayer" (thường/Foil, USD + VND, mã bản in trên tiêu đề, link TCGplayer) đổi theo bản đang chọn. Mặc định chọn bản vừa mở.
B2. Phóng to: nút kính lúp nhỏ ở góc trên phải mỗi ảnh + nhấn đúp vào ảnh (mobile), bấm nút kính lúp (desktop). Không còn bấm một lần để phóng to.
B3. Bản in không có giá → khối giá hiện "—" như hiện tại.

### Out of scope
- Tự cài APK mới trong app (Android bắt buộc người dùng xác nhận cài; chỉ báo + link).
- Đổi cách tính giá deck/bulk (vẫn theo quy tắc hiện tại; desktop chọn art cho deck giữ nguyên).
- Hextech (đang ẩn).

## 3. Quyết định đã chốt
1. `version.json` sinh tự động trên GitHub sau mỗi push — bỏ bước tay (đề xuất).
2. Báo APK mới qua GitHub API Release, không tự tải/cài (đề xuất).
3. Bấm ảnh = chọn bản in và xem giá; phóng to chuyển sang nút kính lúp + nhấn đúp (đề xuất; người dùng yêu cầu bấm để chọn).

## 4. Phương án loại
- Tự build APK mới mỗi push (đã có) và tự cài: Android không cho cài im lặng.
- Hiện giá tất cả bản in cùng lúc dưới ảnh: chật, khó đọc trên điện thoại.

## 5. Ràng buộc
- Workflow không được tạo vòng lặp (commit của bot bằng GITHUB_TOKEN không kích hoạt workflow; thêm paths-ignore version.json).
- Giữ chạy offline; 2 phong cách hiện có (Kính mica, Linear) × sáng/tối, tương phản ≥ 4.5:1; vùng chạm ≥ 44px.
- Không đụng dữ liệu thẻ/bản dịch/ảnh.

## 6. Definition of Done
- [ ] Push một thay đổi nhỏ lên main → workflow tự commit `version.json` khớp HEAD (link run); push chỉ đổi version.json không chạy lại.
- [ ] APK: `RBAndroid.appVersion()` trả versionCode; giả lập Release mới hơn → hiện thông báo + dòng Cài đặt có link đúng; bằng/nhỏ hơn → không hiện; lỗi mạng → im lặng. (Kiểm bằng giả lập trên web; máy thật ghi rõ chưa kiểm.)
- [ ] Mobile + desktop: mở một thẻ có ≥ 3 bản in (vd có Alt Art và ★) → bấm từng ảnh: viền chọn đổi, khối giá đổi đúng mã và đúng số trong prices.json.
- [ ] Nút kính lúp và nhấn đúp mở phóng to; bấm một lần không phóng to.
- [ ] Vuốt chuyển thẻ, nút Back, tag bulk, luồng cũ không vỡ; console 0 lỗi.
- [ ] Phiên bản v6.8; APK build xanh.

## 7. Rủi ro
- GitHub API giới hạn 60 lượt/giờ/IP: chỉ kiểm 1 lần/ngày, lưu kết quả.
- Nhấn đúp xung đột với cử chỉ vuốt: chỉ bắt nhấn đúp trong 300ms, không di chuyển.

## 8. Hướng dẫn cho executor
- File được sửa: `.github/workflows/version-on-push.yml` (mới), `index.html`, `desktop/index.html`, `sw.js`, `android/app/src/main/java/**`, `android/app/build.gradle`.
- Làm trên nhánh riêng, build APK trên nhánh, không merge main (orchestrator nghiệm thu).
- Gặp mơ hồ: DỪNG và báo lại.

## 9. Câu hỏi còn mở
(trống)
