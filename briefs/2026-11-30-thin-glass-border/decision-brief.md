# Decision Brief: Làm mỏng viền sáng của UI mica (style Kính)
Ngày: 2026-11-30 · Trạng thái: CONFIRMED

## 1. Bối cảnh & mục tiêu
Style "Kính" (mica) hiện có viền sáng dày: `--glass-bw:1px` (viền) cộng highlight mép trên `--glass-hi: inset 0 1px 0 …`. Người dùng thấy viền hơi dày. Mục tiêu: làm viền/highlight mỏng lại, giữ nguyên chất liệu kính.

## 2. Scope
### In scope
- Style Kính (`html[data-style=glass]`), sáng và tối, ở `index.html` (mobile/APK) và `desktop/index.html`.
- **Phương án C đã chọn (mockup `mockup3`)**: viền kính 0.5px thật + vạch sáng mép trên 0.5px sáng hơn viền.
- Cách làm: Chrome/WebView làm tròn `border` < 1px lên 1px nên KHÔNG dùng `border:.5px`. Với các phần tử kính (`.glass`, `.gback/.gpill::before`, ô tìm kiếm Bulk/Keyword, `.detail .dinfo/.sec` và tương đương ở desktop) đặt `border-width:0` và vẽ bằng `box-shadow` inset:
  `inset 0 0 0 .5px rgba(255,255,255,RING), inset 0 .5px 0 rgba(255,255,255,TOP), var(--glass-shadow)`
  với RING/TOP = 0.5/1.0 (sáng), 0.16/0.7 (tối). Cấu hình qua token (ví dụ `--glass-ring`, `--glass-top`) để chỉnh một chỗ.
- LƯU Ý: nút tròn/viên thuốc `.gback` và `.gpill` vẽ vật liệu kính bằng `::before` — chỉ áp ring/top lên `::before`, KHÔNG áp lên chính phần tử `.gback/.gpill` (sẽ hiện khung vuông phía sau nút, đã gặp ở mockup).
- Giữ nguyên blur, nền, bóng ngoài, bo góc.

### Out of scope
- Hextech, Linear; màu nền, blur, grain; viền thường (`--line`) của style khác.
- `data/`, `img/`, `icons/`, `android/`.

## 3. Quyết định đã chốt
1. Phương án C (người dùng chọn): top sáng/1.0 và tối/0.7, viền quanh sáng/0.5 và tối/0.16.
2. Dùng inset box-shadow thay `border` để đạt 0.5px thật trên mọi WebView.
3. Áp cả mobile và desktop để nhất quán.

## 4. Phương án đã loại
- Giảm alpha viền: loại vì làm viền mờ chứ không mỏng.
- Bỏ hẳn viền: loại vì mất cảm giác kính.

## 5. Ràng buộc
Không đổi gì khác ngoài các token trên; giữ phong cách code hiện tại.

## 6. Definition of Done
- [x] Các phần tử kính trong cả 2 file dùng viền inset-shadow .5px + vạch top .5px theo C; không còn `border:1px` kính.
- [x] Ảnh chụp Playwright trước/sau (Thư viện, Chi tiết thẻ, tab bar, ô tìm kiếm) ở Kính sáng + Kính tối, mobile 390×844 và desktop 1440×900: viền thấy mỏng hơn rõ rệt, không mất viền.
- [x] Hextech và Linear không đổi (so ảnh chụp).
- [x] `git diff --stat` chỉ gồm `index.html`, `desktop/index.html` (+ `version.json`/`sw.js` nếu quy trình yêu cầu).
- [x] Nút quay lại và pill trước/sau ở chi tiết thẻ không có khung vuông phía sau (kiểm ảnh cận cảnh).
- [x] Không lỗi console.
  (Ghi chú executor: `.side.glass`/`.toolbar.glass` desktop giữ đường kẻ `--line` riêng nên loại trừ; `.detail.cl` sáng dùng ring tối `--glass-ring:rgba(0,0,0,.10)` để không mất viền trên nền trắng. Ảnh kiểm: scratchpad b1/before, b1/after.)

## 7. Rủi ro
- Màn DPR 1: .5px có thể mất nét → chấp nhận (hairline), hoặc nâng alpha viền.
- Bỏ `border` làm nội dung lệch 1px → chấp nhận, kiểm bằng ảnh chụp không vỡ bố cục.

## 8. Hướng dẫn cho executor
- Chỉ sửa 2 file HTML ở các token nêu trên; gặp mơ hồ hoặc cần đổi scope: DỪNG và báo lại.

## 9. Câu hỏi còn mở
(Trống)
