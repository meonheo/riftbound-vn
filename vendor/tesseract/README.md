# vendor/tesseract

Thư viện OCR chạy trong máy cho lớp **Quét thẻ** (tab Bulk). Chỉ tải khi mở lớp quét lần đầu; không gửi ảnh camera ra ngoài.

| Tệp | Nguồn (npm) | Giấy phép |
|---|---|---|
| `tesseract.min.js`, `worker.min.js` | `tesseract.js@7.0.0` (`dist/`) | Apache-2.0 (`LICENSE-tesseract.js.md`) |
| `tesseract-core-simd-lstm.wasm.js` | `tesseract.js-core@7.0.0` (lõi WASM SIMD, chỉ LSTM, wasm nhúng sẵn) | Apache-2.0 (`LICENSE-tesseract.js-core.txt`) |
| `eng.traineddata` (đã giải nén từ `eng.traineddata.gz`; APK không giữ được đuôi .gz của file trong assets) | `@tesseract.js-data/eng@1.0.0` (`4.0.0_best_int`) | Apache-2.0 (tessdata_best, Google) |

Chỉ có lõi SIMD (WebAssembly SIMD: Chrome/WebView 91+); thiết bị cũ hơn sẽ nhận thông báo "không hỗ trợ".
Cập nhật: tải lại ba gói trên cùng phiên bản bằng `npm pack` rồi chép đúng các tệp trong bảng; sau đó chạy `python tools/build_index.py`.
