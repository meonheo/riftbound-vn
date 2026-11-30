# Decision Brief: Bulk chung (phòng, Firebase) + pill Riêng | Chung
Ngày: 2026-11-30 · Trạng thái: CONFIRMED (người dùng yêu cầu "tạo luôn", đã chốt các lựa chọn bằng câu hỏi và đã tạo sẵn project Firebase)

## 1. Bối cảnh & mục tiêu
Bulk hiện chỉ lưu trong máy từng người (`rb_bulk`). Người dùng muốn một bulk chung theo "phòng": nhiều người vào cùng một phòng bằng mã, ai thêm/bớt thẻ thì máy những người khác tự cập nhật. Tab Bulk có pill để đổi giữa **Riêng** (như cũ) và **Chung** (phòng).
Firebase: project `bulk-server-c3a41`, Firestore `(default)` Standard, asia-southeast1, production mode, gói Spark (không thanh toán), chưa bật Authentication.

## 2. Scope
### In scope (mobile `index.html`; không Java, không APK mới)
**Tab Bulk**
- Pill **Riêng | Chung** (dạng pill, cùng kiểu pill Lưới/Danh sách) ở hàng dưới tiêu đề, bên trái; pill Lưới/Danh sách vẫn ở bên phải hàng đó. Mặc định Riêng; nhớ lựa chọn (`rb_bulkmode`).
- **Riêng**: đúng như hiện tại (không đổi dữ liệu, xuất/nhập .txt).
- **Chung**, chưa vào phòng: màn vào phòng gồm ô **Biệt danh** (lưu `rb_nick`, 1-20 ký tự, bắt buộc trước khi vào), nút **Tạo phòng** (sinh mã 8 ký tự từ bảng `ABCDEFGHJKLMNPQRSTUVWXYZ23456789`, hiển thị dạng XXXX-XXXX) và ô **Nhập mã phòng** + nút **Vào**. Mã không tồn tại → báo "Không tìm thấy phòng".
- **Chung**, đã vào phòng (nhớ trong `rb_room`, tự vào lại khi mở app):
  - Đầu khối: mã phòng (chạm để sao chép), số người không cần; nút **Rời phòng** (chỉ xóa `rb_room` cục bộ, không xóa dữ liệu phòng; có xác nhận).
  - Danh sách thẻ chung hiển thị bằng cùng bộ vẽ Lưới/Danh sách như bulk riêng, mỗi thẻ có −/+ số lượng; về 0 thì ẩn khỏi danh sách (giữ doc, qty 0).
  - Cập nhật **thời gian thực** (onSnapshot); +1/−1 dùng `increment()` nên nhiều người cùng bấm vẫn đúng; qty không âm.
  - **Nhật ký 5 mục mới nhất**: "<biệt danh> +1/−1 <tên thẻ> · <x phút trước>" (người thêm/bớt, thẻ nào, lúc nào).
  - **Xuất .txt** bulk chung (định dạng giống xuất bulk riêng; dùng `downloadText`/`shareText`).
  - **Chép bulk riêng sang chung**: cộng số lượng bulk riêng vào bulk chung (xác nhận trước; ghi 1 mục nhật ký "đã chép N thẻ").
- Nút **"Vào bulk"** ở chi tiết thẻ thêm vào bulk đang chọn theo pill: Chung và đã vào phòng → thêm vào bulk chung (+1, ghi nhật ký, toast xác nhận); ngược lại → bulk riêng như cũ. Trạng thái "Có trong bulk ×n" ở chi tiết hiển thị theo bulk đang chọn.
- i18n: mọi chuỗi mới có đủ vi + en trong `I18N`.
- Offline: bulk riêng không đổi; bulk chung dùng bộ nhớ đệm offline của Firestore (hiển thị lần cuối, thay đổi được gửi lên khi có mạng); báo trạng thái "Đang offline" khi không kết nối.

**Firebase**
- Tải Firebase JS SDK (modular, v10.x, URL `https://www.gstatic.com/firebasejs/<phiên bản cố định>/…`) **lười**: chỉ khi người dùng mở tab Bulk → Chung hoặc đã có `rb_room`; không tải khi dùng bình thường. Không dùng Authentication, không Analytics (không dùng `measurementId`).
- Cấu hình web (công khai theo thiết kế của Firebase; bảo vệ thật sự là Security Rules):
  ```js
  const firebaseConfig = {
    apiKey: "AIzaSyClq0Hx1LVOuP7MeLR0zagghf9uTwHNwjs",
    authDomain: "bulk-server-c3a41.firebaseapp.com",
    projectId: "bulk-server-c3a41",
    storageBucket: "bulk-server-c3a41.firebasestorage.app",
    messagingSenderId: "851944283489",
    appId: "1:851944283489:web:a51696caafd02de1beb920"
  };
  ```
- Mô hình dữ liệu:
  - `rooms/{code}` : `{ createdAt: timestamp }`
  - `rooms/{code}/cards/{key}` : `{ name: string, qty: int, by: string, ts: timestamp }` (`key` = tên chuẩn hóa như bulk riêng `norm(name)`)
  - `rooms/{code}/log/{autoId}` : `{ nick: string, name: string, delta: int, ts: timestamp }`; nhật ký đọc `orderBy ts desc limit 5`; best-effort xóa bớt log cũ khi > 30 mục.
- File luật `firebase/firestore.rules` (trong repo) để người dùng dán vào Firebase console → Firestore → Rules → Publish (executor không thể xuất bản luật). Luật: không cho `list` collection `rooms`; chỉ `get` phòng khi biết mã; `create` phòng chỉ khi mã đúng định dạng 8 ký tự; cards/log chỉ ghi khi phòng tồn tại, đúng bộ trường, kiểu và giới hạn (qty int 0..9999, tên ≤ 80, biệt danh ≤ 20); không update/delete `rooms/{code}`.
- Lớp dữ liệu tách thành bộ chuyển đổi (Firestore adapter) + adapter giả trong bộ nhớ để kiểm thử UI không cần mạng.

### Out of scope
- Đăng nhập, danh sách thành viên, xóa phòng, đổi tên phòng, phân quyền chủ phòng, mật khẩu phòng.
- Desktop, Java/APK, workflow, thanh toán/Blaze, bất kỳ dịch vụ Firebase ngoài Firestore, tải service account key.
- Thay đổi dữ liệu thẻ, `data/`, `tools/`.

## 3. Quyết định đã chốt (kèm lý do)
1. Không đăng nhập, chỉ mã phòng + biệt danh (người dùng chọn) → chạy ngay trên web và APK hiện tại; chấp nhận không có danh tính thật.
2. Mã 8 ký tự (≈40 bit) vì không có đăng nhập; kèm rule cấm `list` để không dò được danh sách phòng.
3. `increment()` cho số lượng → đúng khi nhiều người cùng bấm, dùng được offline.
4. Nhật ký bằng sub-collection + `limit 5` (không dùng mảng trong doc) để khỏi ghi đè lẫn nhau.
5. Tải SDK lười từ CDN gstatic → không làm chậm/ảnh hưởng người dùng bulk riêng; ứng dụng vẫn offline được phần cũ.
6. Pill Riêng | Chung quyết định đích của "Vào bulk" (người dùng chọn).
7. Rời phòng chỉ xóa liên kết cục bộ.

## 4. Phương án đã loại
- Google/GitHub login: cần APK mới (WebView chặn), người dùng chọn mã phòng.
- Realtime Database, Supabase, Google Sheets: Firestore đã được tạo và hỗ trợ realtime/offline tốt nhất.

## 5. Ràng buộc
- Một file `index.html` không framework, comment tiếng Việt; không phá giao diện hiện có (dock, pill, chia đôi, EN/VIE).
- Cloud session có thể bị chặn gọi Firebase/gstatic: kiểm bằng adapter giả; KHÔNG tự đổi sang dịch vụ khác; báo rõ phần chưa kiểm trực tiếp với Firestore thật.
- Không ghi thêm bí mật nào vào repo (apiKey web là công khai; không dán service account).

## 6. Definition of Done
- [x] Bulk có pill Riêng | Chung (dạng pill, nhớ lựa chọn); Riêng hoạt động y như trước (so sánh hành vi bulk riêng: thêm/bớt/xuất/nhập).
- [x] Chung chưa vào phòng: có Biệt danh, Tạo phòng, Nhập mã + Vào; báo lỗi khi mã sai hoặc chưa nhập biệt danh.
- [x] Tạo phòng sinh mã đúng định dạng (8 ký tự, bảng chữ quy định), hiển thị XXXX-XXXX, nhớ phòng sau khi tải lại.
- [x] Đã vào phòng: danh sách thẻ chung (Lưới/Danh sách), −/+ cập nhật số lượng, qty không âm, về 0 thì ẩn; chạm mã để sao chép; Rời phòng (xác nhận) xóa liên kết cục bộ.
- [x] Hai trình duyệt (hai context Playwright) cùng vào một phòng bằng adapter giả dùng chung: thao tác ở A thấy ngay ở B; hai bên cùng +1 → tổng đúng.
- [x] Nhật ký hiển thị tối đa 5 mục mới nhất, đúng biệt danh/thẻ/±/thời gian.
- [x] "Vào bulk" trong chi tiết thẻ: pill Chung + đã vào phòng → bulk chung (+1, nhật ký, toast); ngược lại → bulk riêng.
- [x] Xuất .txt bulk chung; "Chép bulk riêng sang chung" cộng đúng số lượng, có xác nhận, ghi nhật ký.
- [x] Offline: bulk riêng vẫn dùng bình thường khi không tải được SDK; Chung báo "Đang offline"/lỗi tải rõ ràng, không treo UI.
- [x] Chỉ tải SDK Firebase khi mở Chung hoặc có `rb_room` (kiểm bằng danh sách request mạng).
- [x] `firebase/firestore.rules` có trong repo và đúng mô tả (đọc lại bằng mắt + kiểm cú pháp nếu có công cụ); hướng dẫn 3 bước publish luật cho người dùng nằm trong báo cáo.
- [x] Mọi chuỗi mới có vi + en; chế độ EN không lộ chuỗi tiếng Việt ở khối Bulk chung.
- [x] Ảnh chụp Bulk (Riêng, Chung chưa vào, Chung trong phòng) ở dọc, ngang, chia đôi không ảnh hưởng; không lỗi console; dock và pill hiện có vẫn đúng.
- [x] `git diff --stat` chỉ gồm `index.html`, `firebase/firestore.rules`, brief này; commit + push nhánh `claude/hopeful-mendel-w77kze`.

## 7. Rủi ro & cách xử lý
- Chưa publish luật thì Firestore từ chối hết (production mode): UI phải hiện lỗi dễ hiểu "Chưa cấu hình luật Firestore" khi gặp `permission-denied`.
- Spam/quota: Spark free có hạn mức; rule giới hạn kích thước/kiểu; chấp nhận rủi ro không đăng nhập.
- Mã phòng bị đoán: 8 ký tự + cấm list.
- Đồng hồ máy lệch: dùng `serverTimestamp()` cho `ts`.
- SDK từ CDN bị chặn (mạng công ty): báo lỗi nhẹ, bulk riêng không ảnh hưởng.

## 8. Hướng dẫn cho executor
- Được sửa: `index.html`, `firebase/firestore.rules` (mới), brief này (tick DoD).
- Thứ tự: (1) lớp dữ liệu + adapter giả + UI pill/khối Chung; (2) Firestore adapter + tải SDK lười; (3) nhật ký, xuất, chép; (4) "Vào bulk" theo pill; (5) i18n; (6) luật + kiểm thử đa-trình-duyệt; (7) commit/push.
- Gặp mơ hồ hoặc cần đổi scope: DỪNG và báo lại.

## 9. Câu hỏi còn mở
(Trống)

## 10. Việc người dùng làm thủ công (executor chỉ nhắc, không làm được)
Firebase console → Firestore Database → Rules → dán nội dung `firebase/firestore.rules` → Publish. (Không bật Authentication, không bật Blaze.)

## 11. Ghi chú thực thi
- Cloud chặn gstatic (403): đã kiểm bằng adapter giả (`?rbfake`) + SDK giả qua route để chạy `fsAdapter`; CHƯA kiểm với Firestore thật và luật chưa được Firebase biên dịch thử (chỉ đọc bằng mắt). Cần thử thật sau khi publish luật.
