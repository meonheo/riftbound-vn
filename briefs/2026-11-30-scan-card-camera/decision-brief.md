# Decision Brief: Quét thẻ bằng camera để thêm vào bulk
Ngày: 2026-11-30 · Trạng thái: CONFIRMED

## 1. Bối cảnh & mục tiêu
Người dùng muốn thêm thẻ vào bulk nhanh bằng cách mở camera và quét thẻ vật lý. Thẻ không có mã vạch, nên nhận diện bằng cách đọc chữ (tên thẻ ở trên và mã dạng `RAD • 002/167 • EN` ở dưới) ngay trên điện thoại (OCR), rồi khớp với danh sách thẻ trong app.

## 2. Scope
### In scope
**A. Giao diện (mobile `index.html`)**
- Tab Bulk: nút **Quét thẻ** (icon camera) ở hàng pill (cạnh pill Riêng | Chung / Lưới | Danh sách; ở màn hẹp có thể xuống hàng nhưng vẫn trong khối đầu tab Bulk). Mở lớp quét toàn màn hình; đóng bằng ✕/Back.
- Lớp quét: khung camera, khung ngắm tỉ lệ thẻ 63:88 để người dùng đặt thẻ vào, **pill hai chế độ** (Tự thêm | Xác nhận), nút ✕, bộ đếm "đã thêm N thẻ trong phiên", danh sách 5 thẻ vừa thêm gần nhất. Hỗ trợ cả màn dọc và ngang.
- Thêm vào bulk **theo pill đang chọn ở tab Bulk** (Riêng, hoặc Chung nếu đã vào phòng; Chung mà chưa vào phòng thì báo và thêm vào Riêng không tự động — thông báo rõ ràng, không thêm nhầm).
- Hai chế độ (người dùng chọn "2 chế độ"):
  - **Tự thêm** (mặc định): nhận ra thẻ chắc chắn thì +1 vào bulk, hiện toast tên thẻ + nút **Hoàn tác** (và +1 thêm); mơ hồ thì chuyển sang danh sách ứng viên để chọn.
  - **Xác nhận**: nhận ra thì hiện ảnh thẻ + nút **Thêm** / **Bỏ qua**, ứng viên khác nếu mơ hồ.
- Chống thêm trùng: một thẻ nhận ra phải ổn định ≥2 lượt OCR liên tiếp mới tính, và có thời gian chờ ~2 giây (hoặc đến khi thẻ rời khung/đổi thẻ) trước khi cùng thẻ có thể được thêm lần nữa; rung nhẹ (`navigator.vibrate`) và âm "bíp" ngắn (có thể tắt) khi thêm.
- i18n: mọi chuỗi mới có đủ vi + en.

**B. Nhận diện (OCR trong máy)**
- Dùng Tesseract.js (chạy trong Web Worker, ngôn ngữ `eng`). Tự lưu (vendor) thư viện + core wasm + dữ liệu ngôn ngữ trong repo, ví dụ `vendor/tesseract/` (lấy từ gói npm `tesseract.js`, `tesseract.js-core`, `@tesseract.js-data/eng`; chọn bản nhẹ/`fast` nếu có), để chạy offline và được `version.json`/APK cập nhật. Chỉ tải khi mở lớp quét lần đầu.
- Quy trình mỗi lượt (~mỗi 700-1000ms, không chồng lượt): chụp khung ngắm từ video → thang xám + tăng tương phản, thu nhỏ hợp lý → OCR.
  1. **Mã thẻ** (ưu tiên): tìm mẫu `([A-Z]{2,6})\s*[•·.\-]?\s*(\d{3})\s*/\s*(\d{3})` → ghép `set-nnn-ttt` viết thường (vd `rad-002-167`) và tra `BY_CODE`; chịu được lỗi OCR 0/O, 1/I, 5/S ở các vị trí biết kiểu.
  2. **Tên thẻ**: so mờ (Levenshtein chuẩn hóa) các dòng chữ OCR với `norm(name)` của danh sách thẻ; chỉ nhận khi vượt ngưỡng; nếu mã và tên cùng chỉ một thẻ thì chắc chắn, khác nhau thì mơ hồ.
- Bulk lưu theo `norm(name)` nên bản in/biến thể không cần phân biệt.
- Tắt camera, dừng OCR và giải phóng worker khi đóng lớp quét, khi app ẩn nền.

**C. Android (APK) — cần APK mới**
- `AndroidManifest.xml`: thêm `<uses-permission android:name="android.permission.CAMERA"/>` và `<uses-feature android:name="android.hardware.camera" android:required="false"/>`.
- `MainActivity.java`: `WebChromeClient.onPermissionRequest` cấp `RESOURCE_VIDEO_CAPTURE` cho origin của app (`appassets.androidplatform.net`) sau khi xin quyền runtime CAMERA (và xử lý kết quả `onRequestPermissionsResult`); từ chối thì trả `deny` và web báo hướng dẫn bật quyền. Các quyền/hành vi khác giữ nguyên.
- Cho phép sửa `tools/build_index.py` và workflow `apk.yml` ở mức tối thiểu nếu cần để đưa `vendor/tesseract/**` vào `version.json` và gói APK (nếu khóa danh sách file cố định); ghi rõ trong báo cáo.

### Out of scope
- Desktop (`desktop/`), tab khác ngoài Bulk, nhận diện bằng so ảnh/AI đám mây, nhận diện foil/biến thể riêng, bulk server/luật Firebase (không đổi), mã vạch/QR, đèn flash/lấy nét thủ công.
- Chạy được trong cloud với camera thật (không có) — chỉ kiểm bằng camera giả.

## 3. Quyết định đã chốt
1. OCR trong máy (Tesseract.js) đọc mã + tên thẻ (người dùng chọn).
2. Hai chế độ Tự thêm / Xác nhận, mặc định Tự thêm (người dùng chọn "2 chế độ").
3. Nút ở tab Bulk, hàng pill (người dùng chọn).
4. Chấp nhận APK mới để xin quyền camera (người dùng chọn).
5. Vendor thư viện OCR vào repo để chạy offline, không phụ thuộc CDN lúc dùng.
6. Thêm theo pill Riêng/Chung đang chọn.

## 4. Phương án đã loại
- So ảnh thẻ/AI: nặng, khó chính xác.
- Chỉ OCR tên hoặc chỉ mã: kết hợp cả hai để giảm nhầm.
- CDN lúc chạy: phải có mạng, không hợp APK offline.

## 5. Ràng buộc
- Một file `index.html` không framework, comment tiếng Việt; giữ nguyên dock, pill, chia đôi, EN/VIE, bulk chung, viền kính.
- Dung lượng: báo cáo kích thước thư viện OCR thêm vào repo/APK; ưu tiên gói nhẹ.
- Hiệu năng: OCR trong Worker, không treo UI; tắt khi đóng lớp.
- Camera chỉ khả dụng ở ngữ cảnh bảo mật (https/origin của APK); không có thì báo lỗi rõ ràng.
- Không bật thêm dịch vụ nào ngoài mô tả, không gửi ảnh camera ra ngoài (xử lý hoàn toàn cục bộ).

## 6. Definition of Done
- [x] Tab Bulk có nút Quét thẻ; mở/đóng lớp quét ở dọc và ngang; đóng thì tắt camera (track dừng) và worker. — đã kiểm Playwright 390×844 và 844×390: mở/đóng bằng ✕ và Back, track `ended`, worker null.
- [x] Camera từ chối/không có: thông báo rõ, không treo, Bulk vẫn dùng bình thường. — đã kiểm bằng getUserMedia giả ném NotAllowedError (báo rõ <1s) và không có mediaDevices; Bulk vẫn dùng. Quyền runtime Android chưa thử trên máy thật.
- [x] Bằng camera giả (canvas `captureStream` hoặc video giả của Chromium) phát ảnh thẻ từ `img/` đặt trong khung ngắm: nhận đúng ≥ 80% trên 30 thẻ mẫu khác nhau (báo tỉ lệ thật, liệt kê thẻ sai); nhận bằng mã thẻ khi nhìn thấy mã, bằng tên khi chỉ thấy tên. — kết quả mid (nghiêng/mờ/nhiễu nhẹ): 60/60 (bộ đã dùng lúc chỉnh) và 39/40 = 97,5% (bộ mới, seed 31337, sai: ven-sp3-006 không nhận); clean 60/60; hard 48/60 = 80%; thêm SAI = 0 ở mọi lần. Che chân thẻ → nhận bằng tên 12/12; che thanh tên → nhận bằng mã 12/12. Ảnh phẳng từ img/, chưa phải ảnh chụp thẻ thật.
- [x] Chế độ Tự thêm: +1 đúng bulk đích (Riêng/Chung theo pill), hiện toast kèm Hoàn tác; Hoàn tác trả lại đúng số lượng; không thêm trùng khi thẻ đứng yên trong khung. — +1 đúng bulk riêng/chung, toast Hoàn tác, +1 thêm; thẻ đứng yên 9s không thêm trùng; rời khung >2s rồi quay lại thì thêm lần nữa.
- [x] Chế độ Xác nhận: hiện thẻ + Thêm/Bỏ qua; Bỏ qua không thay đổi bulk; Thêm +1. — Bỏ qua không đổi bulk và không hỏi lại khi thẻ còn trong khung; Thêm +1.
- [x] Mơ hồ (hai ứng viên): hiện danh sách chọn, không tự thêm. — thẻ giả mã A + tên B → bảng chọn 2 ứng viên, không tự thêm; chọn → +1 đúng thẻ.
- [x] Chung mà chưa vào phòng: báo rõ, không thêm nhầm vào bulk nào. — không mở lớp quét, báo rõ ở khối Chung, không bulk nào đổi.
- [x] OCR chạy trong Worker (kiểm không có long task > ~200ms trên luồng chính trong lúc quét) và thư viện chỉ tải khi mở lớp quét lần đầu (kiểm request mạng). — long task lớn nhất ≤ 63ms qua các lượt quét (không có >200ms); trước khi mở lớp quét 0 request vendor/tesseract, mở mới tải 4 tệp; mở lần 2 không tải lại tesseract.min.js. (Trang chữ giả vẽ bằng canvas gây long task do chính khung kiểm, không phải do app.)
- [x] `vendor/tesseract/**` có trong repo, chạy offline (chặn mạng vẫn quét được ở camera giả); nằm trong `version.json`; báo kích thước. — chặn mọi request ngoài localhost vẫn quét + thêm được; `tools/build_index.py` đưa vendor vào version.json (kiểm bằng chạy script, file version.json do workflow sinh lại nên không commit ở nhánh này). Kích thước: 7.050.861 B ≈ 6,7 MiB (gzip khi truyền ≈ 4,5 MB).
- [ ] `AndroidManifest.xml` có quyền CAMERA + uses-feature; `MainActivity.java` xin quyền runtime và cấp cho WebView; biên dịch được (workflow `apk.yml` build thành công sau merge — nếu cloud không có SDK thì ghi rõ chưa kiểm build). — CHƯA KIỂM BUILD: cloud không có Android SDK; javac chỉ báo thiếu symbol Android, không có lỗi cú pháp. Cần chạy workflow `apk.yml` sau merge và thử APK thật.
- [x] i18n vi + en cho mọi chuỗi mới (EN không lộ tiếng Việt ở lớp quét). — kiểm văn bản lớp quét ở EN (nút, chế độ, panel Đã thêm, bảng chọn, aria-label): không có chữ Việt.
- [x] Không lỗi console; dock/pill/chia đôi/bulk chung không bị hỏng; ảnh chụp lớp quét ở dọc, ngang, sáng/tối. — func 38/38, perf 15/15, reg 25/25 (Playwright); ảnh chụp dọc/ngang × sáng/tối nằm ở scratchpad phiên làm việc (không đưa vào repo).
- [x] `git diff --stat` chỉ gồm `index.html`, `vendor/tesseract/**`, `android/app/src/main/AndroidManifest.xml`, `android/app/src/main/java/**/MainActivity.java`, `tools/build_index.py` và `.github/workflows/apk.yml` (nếu thật sự cần), brief này; commit + push nhánh `claude/hopeful-mendel-w77kze`. — đã kiểm `git diff --name-only origin/main...HEAD`: 15 file, đúng danh sách cho phép (kèm LICENSE/README trong vendor/tesseract); đã push.

## 7. Rủi ro & cách xử lý
- OCR sai do ánh sáng/độ nét/góc nghiêng: khung ngắm + tăng tương phản; chế độ Xác nhận làm lưới an toàn; báo tỉ lệ thực tế, người dùng thử máy thật.
- Chữ mã thẻ nhỏ: yêu cầu đưa thẻ lại gần khung; hướng dẫn trên màn hình.
- Thẻ landscape (battlefield) xoay ngang: chấp nhận không hỗ trợ vòng đầu hoặc xoay khung 90°; ghi rõ giới hạn.
- Dung lượng wasm/dữ liệu ngôn ngữ làm APK nặng hơn: báo rõ kích thước.
- Quyền camera trong WebView: sai cách cấp quyền sẽ làm `getUserMedia` lỗi — executor kiểm đọc kỹ API, người dùng thử APK thật.
- Không kiểm được camera thật và build APK trong cloud: ghi rõ phần chưa kiểm.

## 8. Hướng dẫn cho executor
- Được sửa: `index.html`, `vendor/tesseract/**` (mới), `android/**` (chỉ Manifest + MainActivity.java), `tools/build_index.py` và `.github/workflows/apk.yml` (tối thiểu nếu cần), brief này.
- Thứ tự: (1) vendor Tesseract + thử OCR bằng ảnh thẻ mẫu trong Node/Playwright để chốt thuật toán khớp; (2) lớp quét UI + camera + hai chế độ; (3) thêm theo pill/Hoàn tác/chống trùng; (4) i18n; (5) Android quyền camera; (6) kiểm (camera giả, offline, đo hiệu năng) + commit/push.
- Gặp mơ hồ hoặc cần đổi scope: DỪNG và báo lại.

## 9. Câu hỏi còn mở
(Trống)
