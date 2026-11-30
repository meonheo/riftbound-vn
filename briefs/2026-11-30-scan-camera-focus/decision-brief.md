# Decision Brief: Chỉnh nét, zoom và đổi camera trong lớp quét thẻ
Ngày: 2026-11-30 · Trạng thái: CONFIRMED

## 1. Bối cảnh & mục tiêu
Quét thẻ đã chạy trên APK nhưng camera lấy nét không tốt (chữ nhỏ ở chân thẻ cần nét; nhiều điện thoại có nhiều camera sau, camera mặc định có thể là góc rộng/macro kém). Mục tiêu: người dùng chủ động lấy nét, zoom và đổi camera ngay trong lớp quét, kèm gợi ý khi ảnh mờ.

## 2. Scope
### In scope (chỉ `index.html`, lớp quét dùng chung cho 3 chế độ add/find/deck)
- **Tự lấy nét liên tục:** sau khi mở camera, nếu `track.getCapabilities().focusMode` có `continuous` thì `applyConstraints({ advanced: [{ focusMode: "continuous" }] })`; không hỗ trợ thì bỏ qua êm.
- **Chạm để lấy nét:** chạm lên khung video → hiện vòng lấy nét tại điểm chạm; nếu hỗ trợ `pointsOfInterest` thì `applyConstraints({ advanced: [{ pointsOfInterest: [{x,y}], focusMode: "single-shot" }] })` rồi trả về `continuous` sau ~1,5 giây; nếu không hỗ trợ điểm thì buộc lấy nét lại bằng cách đổi `focusMode` (manual → continuous). Chạm không được làm đóng lớp quét hay kích hoạt thao tác khác.
- **Zoom:** nếu `getCapabilities().zoom` có, hiện điều khiển zoom (nút −/+ và thanh trượt, bước theo `step`, trong `[min,max]`), mặc định 1×, nhớ lựa chọn (`rb_sczoom`); không hỗ trợ thì ẩn. Mục đích: đứng xa hơn mà chữ vẫn đủ lớn để OCR → camera lấy nét dễ hơn.
- **Đổi camera:** liệt kê `enumerateDevices()` các `videoinput` sau khi đã có quyền; nút "Đổi camera" (icon xoay) chu kỳ qua các camera **sau** (bỏ camera trước nếu nhận ra qua nhãn/`facingMode`), mở lại luồng bằng `deviceId: { exact }`, **dừng luồng cũ** trước; nhớ lựa chọn (`rb_scam`, tự bỏ nếu thiết bị không còn); ẩn nút khi chỉ có ≤1 camera; hiển thị nhãn ngắn "Camera 2/3".
- **Gợi ý khi mờ:** đo độ nét (phương sai Laplacian trên ảnh xám thu nhỏ của khung ngắm) mỗi lượt OCR; nếu mờ liên tục >~1,5 giây thì hiện gợi ý "Ảnh hơi mờ — lùi ra một chút hoặc chạm để lấy nét"; không chặn OCR (chỉ gợi ý), tắt gợi ý khi rõ lại. Ngưỡng nét chọn bằng thực nghiệm trên ảnh mẫu sạch/mờ.
- Thanh điều khiển nhỏ gọn, không che khung ngắm, dùng được ở màn dọc/ngang; vùng chạm ≥44px; i18n vi + en; hoạt động trong cả 3 chế độ quét (add/find/deck).

### Out of scope
- Java/APK/manifest, đèn flash/torch, độ phơi sáng, thư viện OCR, thuật toán nhận diện, desktop, dung lượng APK.

## 3. Quyết định đã chốt
1. Làm bằng MediaStream Constraints/Capabilities chuẩn (Chrome/WebView), không cần quyền hay APK mới.
2. Mọi điều khiển tự ẩn/bỏ qua khi thiết bị không hỗ trợ (không báo lỗi).
3. Gợi ý mờ chỉ là thông báo, không thay đổi logic nhận diện.

## 4. Phương án đã loại
- Gọi API camera gốc từ Java: cần APK mới, phức tạp.
- Tự động chuyển sang camera tele/macro: không có API chuẩn để biết loại ống kính.

## 5. Ràng buộc
- Một file `index.html`, comment tiếng Việt; giữ nguyên các chế độ quét, Hoàn tác, chống trùng, dock, pill, bulk chung.
- Chỉ dùng API đã có trong Chrome/Android WebView; mọi `applyConstraints` bọc `try/catch`.
- Không thể kiểm trên camera thật trong cloud: kiểm bằng track giả có `getCapabilities/applyConstraints` ghi lại lời gọi.

## 6. Definition of Done
- [x] Track giả có `focusMode:[continuous,…]`: sau khi mở camera có lời gọi `applyConstraints` với `focusMode:"continuous"`; track giả không có capability: không lỗi, không gọi.
- [x] Chạm khung video: hiện vòng lấy nét; có `pointsOfInterest` thì gọi đúng điểm chuẩn hóa 0..1 rồi trả `continuous` sau ~1,5 giây; không có thì dùng cách đổi `focusMode`; chạm không đóng lớp quét, không kích hoạt nút phía dưới.
- [x] Track giả có `zoom {min,max,step}`: hiện −/+/thanh trượt, đổi zoom gọi `applyConstraints({advanced:[{zoom}]})`, giữ trong [min,max], nhớ qua lần mở; không có zoom thì ẩn.
- [x] `enumerateDevices` giả trả ≥3 camera sau: nút "Đổi camera" chu kỳ đúng, dừng luồng cũ (track `ended`), mở lại bằng `deviceId exact`, nhớ lựa chọn; ≤1 camera thì ẩn; thiết bị đã nhớ không còn thì quay về mặc định.
- [x] Gợi ý mờ: khung mờ (blur ảnh mẫu) liên tục >1,5 giây hiện gợi ý, khung rõ không hiện; số đo ngưỡng được báo cáo trên ảnh mẫu rõ/mờ; OCR vẫn chạy bình thường.
- [x] Cả 3 chế độ quét (add/find/deck) dùng chung điều khiển; đóng lớp quét dừng mọi track và timer (không rò rỉ).
- [x] i18n vi + en; ảnh chụp lớp quét có điều khiển ở dọc/ngang; không lỗi console; nhận diện bằng camera giả không kém hơn trước (chạy lại bộ ≥12 thẻ).
- [x] `git diff --stat` chỉ gồm `index.html` + brief; commit + push nhánh `claude/hopeful-mendel-w77kze`.

## 7. Rủi ro
- Một số WebView/máy không hỗ trợ `focusMode`/`zoom`/`pointsOfInterest`: điều khiển ẩn, không ảnh hưởng quét; người dùng có thể vẫn lấy nét kém ở máy đó — báo rõ để thử máy thật.
- Nhãn camera chỉ có sau khi cấp quyền: gọi `enumerateDevices` sau khi `getUserMedia` thành công.
- Đổi camera làm mất luồng giữa chừng: dừng OCR vòng hiện tại trước khi đổi, khởi động lại khi luồng mới sẵn sàng.

## 8. Hướng dẫn cho executor
- Chỉ sửa `index.html` và tick DoD. Gặp mơ hồ hoặc cần đổi scope: DỪNG và báo lại.
- Thứ tự: lấy nét liên tục + chạm lấy nét → zoom → đổi camera → gợi ý mờ → i18n/kiểm thử/commit.

## 9. Câu hỏi còn mở
(Trống)
