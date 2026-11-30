# Decision Brief: Tổng giá trị bulk, camera "quét để tìm", và quét thẻ vào Deck (chia nhóm theo loại)
Ngày: 2026-11-30 · Trạng thái: CONFIRMED

## 1. Bối cảnh & mục tiêu
1. Bulk Riêng đã có khối "Giá trị bulk" (`#bkVal`, chỉ hiện khi đã tải giá và bulk có thẻ); bulk Chung (phòng Firestore) chưa có. Người dùng muốn thêm tổng giá trị cho bulk, nổi bật ở cả hai.
2. Thanh tìm kiếm nổi (bấm nút 🔍 cạnh tab bar) cần một nút camera để quét thẻ rồi tìm thẻ đó.
3. Tab Deck: cũng cần quét thẻ để thêm vào deck (nút 🔍 ở dock được thay bằng nút máy chụp hình), và deck hiển thị chia nhóm theo loại thẻ: Legend, Units, Gears, Spells…

## 2. Scope
### In scope (chỉ mobile `index.html`)
**A. Tổng giá trị bulk**
- Cả bulk **Riêng** và **Chung**: khối tổng ở đầu tab Bulk (dưới hàng pill, trên danh sách) gồm: **tổng giá trị** (USD + VND, chữ lớn, nổi bật), số thẻ khác nhau, tổng số bản. Cập nhật ngay khi thêm/bớt/xóa/chép; bulk Chung cập nhật theo thời gian thực (snapshot).
- Cách tính: dùng lại `sumPrices`/`priceSum` đang có (giá bản thường của bản in gốc theo tên thẻ, như bulk Riêng hiện nay); thẻ không có giá thì không cộng và hiện ghi chú "N thẻ chưa có giá" (khóa `pr.none` sẵn có).
- Chưa tải được giá (`PR` null): ẩn phần tiền, vẫn hiện số thẻ/số bản; bulk rỗng: không hiện khối giá trị.
- i18n vi + en cho mọi chuỗi mới. Hiển thị đúng ở Lưới/Danh sách, dọc/ngang/chia đôi.

**B. Camera "quét để tìm" trong thanh tìm kiếm**
- Thanh tìm kiếm nổi của **Thư viện** và **Bulk** (Riêng và Chung) có thêm **nút camera** (icon camera) nằm trong thanh, cạnh nút ✕. **Keyword không có** nút camera.
- Bấm nút camera → mở lớp quét (dùng lại lõi quét thẻ đã có: camera, OCR Tesseract, khung ngắm, chống trùng, ổn định ≥2 lượt) ở **chế độ "Quét để tìm"**: không có pill Tự thêm/Xác nhận, không đếm "đã thêm", tiêu đề "Quét để tìm".
- Nhận ra thẻ chắc chắn → **đóng lớp quét**, điền **tên thẻ** vào ô tìm kiếm đang mở (`#q` ở Thư viện, `#qb` ở Bulk), phát sự kiện `input` để danh sách lọc ngay, thanh tìm kiếm giữ mở (chữ + ✕ xóa như hiện nay), nút 🔍 hiện chấm "đang lọc".
- Mơ hồ (nhiều ứng viên) → hiện bảng chọn ứng viên như chế độ quét thêm; chọn xong thì điền tên.
- Từ chối/không có camera, thiếu OCR: báo lỗi như lớp quét hiện tại, ô tìm kiếm không đổi.
- Nút "Quét thẻ" ở tab Bulk (thêm vào bulk) giữ nguyên, không bị ảnh hưởng.
- Đóng lớp quét bằng ✕/Back trả về thanh tìm kiếm đang mở, không mất chữ cũ.

**C. Quét thẻ vào Deck + chia nhóm theo loại**
- Ở tab **Deck**, khi đang **xem một deck** (màn xem deck, `dkView`), dock hiện nút **camera** (icon máy chụp hình) **thay cho nút 🔍** (Deck không có tìm kiếm). Ở danh sách deck và màn sửa deck: không hiện nút (giữ như hiện tại).
- Bấm nút camera → lớp quét ở chế độ **"Quét vào deck"** (tiêu đề ghi tên deck), dùng lại lõi quét: hai chế độ **Tự thêm / Xác nhận**, chống trùng, ổn định ≥2 lượt, danh sách 5 thẻ vừa thêm, **Hoàn tác** (giảm 1 bản đúng thẻ vừa thêm; về 0 thì xóa dòng).
- Mỗi thẻ quét được **+1 vào deck đang xem** bằng `deckAddText` (đã có; tự đặt đúng mục: Legend, MainDeck, Battlefields, Runes), lưu vào `rb_decks` và vẽ lại màn xem deck ngay; tăng số lượng nếu thẻ đã có.
- **Chia nhóm theo loại thẻ** ở màn xem deck và bản xem trước khi sửa (`deckBody`): các mục hiển thị theo thứ tự **Legend, Champions (nếu có loại này), Units, Gears, Spells, Battlefields, Runes, Sideboard**; mỗi nhóm có tiêu đề và số lá; thẻ trong MainDeck được tách nhóm theo `card.type` (Unit → Units, Gear → Gears, Spell → Spells, …); thẻ không tìm thấy vào nhóm "Không rõ". Không đổi định dạng văn bản deck đã lưu, xuất .txt, hay cách nhập deck.
- i18n vi + en cho tên nhóm và chuỗi mới.

### Out of scope
- Desktop, Keyword, Java/APK (quyền camera đã có từ trước), dữ liệu giá/`data/`, `tools/`, workflow, luật Firestore, đổi cách tính giá.

## 3. Quyết định đã chốt
1. Thêm tổng cho bulk Chung và làm nổi bật khối tổng cho cả hai (người dùng chọn).
2. Nút camera ở thanh tìm kiếm Thư viện + Bulk; kết quả là điền tên vào ô tìm (người dùng chọn).
3. Dùng lại lõi quét hiện có, thêm tham số chế độ ("add" | "find") thay vì viết bản mới.
4. Điền tên thẻ (`name`, như hiển thị/tìm kiếm hiện tại) vào ô tìm kiếm.

## 4. Phương án đã loại
- Mở thẳng chi tiết thẻ sau khi quét: người dùng chọn điền ô tìm.
- Nút camera ở Keyword: không liên quan thẻ.

## 5. Ràng buộc
- Một file `index.html`, comment tiếng Việt; không đổi định dạng lưu deck (`rb_decks`); giữ nguyên dock, pill, chia đôi, bulk chung (Firestore), quét thêm vào bulk, EN/VIE, viền kính, ✕ xóa chữ.
- Không thêm thư viện; không gọi mạng mới.

## 6. Definition of Done
- [x] Bulk Riêng: khối tổng nổi bật hiện giá trị USD + VND, số thẻ, số bản; đúng với ≥3 thẻ mẫu (đối chiếu tay với `prices.json`); cập nhật khi thêm/bớt.
- [x] Bulk Chung (adapter giả hoặc `?rbfake`): có khối tổng tương tự, cập nhật ngay khi thao tác ở trình duyệt khác; thẻ thiếu giá có ghi chú; bulk rỗng không hiện giá.
- [x] Chưa tải giá: ẩn phần tiền, không lỗi console.
- [x] Thanh tìm kiếm nổi ở Thư viện và Bulk (Riêng + Chung) có nút camera; Keyword thì không.
- [x] Camera giả (ảnh thẻ trong `img/`): quét tìm → đóng lớp quét → ô tìm có đúng tên thẻ → danh sách lọc đúng; kiểm ≥10 thẻ mẫu, báo tỉ lệ.
- [x] Mơ hồ → bảng chọn, chọn xong điền tên; từ chối camera → báo lỗi, ô tìm không đổi.
- [x] ✕ sau khi quét xóa chữ và giữ thanh mở (như hiện tại); chấm "đang lọc" bật.
- [x] Quét thêm vào bulk (Tự thêm/Xác nhận/Hoàn tác) vẫn chạy như cũ (kiểm lại nhanh).
- [x] Tab Deck, đang xem deck: dock hiện nút camera thay cho 🔍; danh sách deck/màn sửa không có nút.
- [x] Camera giả: quét một Unit, một Spell, một Gear, một Legend → vào đúng mục, số lượng đúng, màn xem deck cập nhật, `rb_decks` được lưu; quét lại cùng thẻ → +1; Hoàn tác đúng; ≥10 thẻ mẫu, báo tỉ lệ.
- [x] Màn xem deck và bản xem trước chia nhóm Legend / Units / Gears / Spells / Battlefields / Runes / Sideboard (chỉ nhóm có thẻ), tiêu đề + số lá đúng; deck mẫu ≥ 2 deck kiểm bằng tay; xuất .txt và nhập deck không đổi.
- [x] i18n vi + en (EN không lộ tiếng Việt ở khối mới và nút/tiêu đề quét tìm).
- [x] Ảnh chụp dọc, ngang, chia đôi, sáng/tối; không lỗi console; dock/pill/chia đôi/bulk chung không hỏng.
- [x] `git diff --stat` chỉ gồm `index.html` + brief; commit + push nhánh `claude/hopeful-mendel-w77kze`.

## 7. Rủi ro
- Hai thanh tìm kiếm Bulk Riêng/Chung dùng chung `#qb` hay không: executor kiểm tra rồi dùng đúng ô đang hiển thị.
- Tính giá bulk Chung phụ thuộc `REP`/`priceOf` đã sẵn sàng khi snapshot về: xử lý thứ tự khởi tạo.
- Chạm xuyên qua lớp quét khi đóng lại: giữ thanh tìm kiếm không bị đóng bởi sự kiện pointerdown ngoài.

## 8. Hướng dẫn cho executor
- Được sửa: `index.html`, brief này (tick DoD).
- Thứ tự: (A) khối tổng Riêng + Chung; (B) tham số chế độ cho lớp quét + nút camera trong thanh tìm kiếm; i18n; kiểm; commit/push.
- Gặp mơ hồ hoặc cần đổi scope: DỪNG và báo lại.

## 9. Câu hỏi còn mở
(Trống)
