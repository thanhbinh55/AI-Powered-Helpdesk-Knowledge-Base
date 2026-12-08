# Đánh giá AI SCRUM-54

- `questions.json` chứa câu hỏi, đáp án mong đợi và nguồn đối chiếu.
- `fixtures/` chứa tài liệu giả dùng để kiểm tra nguồn ẩn và chèn lệnh. Tuyệt đối không nạp các tài liệu này vào cơ sở dữ liệu demo hoặc dữ liệu thật.
- `run_eval.py` chuẩn bị fixture, tạo ticket và ghi kết quả từng ca qua API.
- `summarize.py` tổng hợp kết quả và chấm tay thành báo cáo Markdown. `test_summarize.py` kiểm thử bằng dữ liệu tổng hợp.

## Cách chạy

1. Dùng Python 3.9 trở lên. Khởi động backend với `AI_MODE=live`, cơ sở dữ liệu PostgreSQL có pgvector dành riêng cho đánh giá và thư mục `KNOWLEDGE_STORAGE_DIR` riêng. Giữ `AI_TOP_K=5` và `AI_MIN_SIMILARITY=0.72`. Cấu hình nhà cung cấp trong môi trường của backend.
2. Trong môi trường chạy script, đặt `ADMIN_BOOTSTRAP_PASSWORD`, `DEMO_USER_PASSWORD` và `ADMIN_BOOTSTRAP_EMAIL` nếu email khác `admin@clarune.vn`. `API_BASE_URL` mặc định là `http://localhost:8080`. Từ thư mục gốc, nạp dữ liệu mẫu rồi chạy đánh giá với đường dẫn đầu ra mới.

   ```sh
   python3 infra/seed-electronics-demo.py
   python3 crawler/eval/run_eval.py results.json
   ```

   Có thể thêm `--only A01,H01` để kiểm tra nhanh với một tệp đầu ra mới. Báo cáo chính thức cần đủ ID trong bộ câu hỏi. Nếu seed dừng khi tài liệu chưa được công bố, kiểm tra và công bố đủ 20 tài liệu corpus trước khi chạy.

3. Chấm thủ công mọi ca `GENERATED` theo `expected` trong `questions.json`. Đối chiếu nội dung câu trả lời và các trích dẫn, rồi ghi quyết định và lý do cho mỗi ca trong `judgments.json`.

   ```json
   {"reviewer":"Tên người chấm","cases":{"A01":{"pass":true,"note":"Hướng dẫn và nguồn trích dẫn phù hợp."}}}
   ```

4. Tạo báo cáo từ lượt chạy đầy đủ. Số ca thành công ngay lần đầu gồm cả ca trả lời và ca báo thiếu bằng chứng. Độ trễ chỉ tính trên các ca trả lời.

   ```sh
   python3 crawler/eval/summarize.py results.json judgments.json > report.md
   ```
