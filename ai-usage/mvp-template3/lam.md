# Nhật ký sử dụng AI — Code MVP & Template 3 (Nguyễn Đức Lãm - `24120083`)

> Ghi nhận các phiên làm việc với AI phục vụ cài đặt mã nguồn MVP & kiểm thử Template 3.
> Mỗi phiên ghi đủ 7 trường: Thời gian, Tác giả, Công cụ/Model, Prompt đã khử dữ liệu nhạy cảm, Nội dung AI tạo, Nội dung tự kiểm chứng & hiệu chỉnh, Minh chứng/Commit.

## SCRUM-51 · Phiên 1 · Crawler và corpus Đồ điện tử

- **Thời gian** — 03/12/2026 (UTC+7).
- **Tác giả** — Nguyễn Đức Lãm (phụ trách SCRUM-51).
- **Công cụ/Model** — OpenAI Codex (GPT-6).
- **Prompt đã khử dữ liệu nhạy cảm** — Triển khai crawler và mở rộng corpus lên khoảng 20 tài liệu, ưu tiên nguồn cho `HD-1048`, `HD-1054` và đổi trả TV trong 7 ngày.
- **Nội dung AI tạo** — Crawler Python, danh mục nguồn đã đối chiếu, 20 tài liệu Markdown, manifest và kiểm thử crawler. Corpus gồm 4 tài liệu bảo hành, 3 chính sách đổi trả theo từng bên bán và 13 FAQ.
- **Nội dung tự kiểm chứng & hiệu chỉnh** — Trợ lý đối chiếu các điều kiện bảo hành và đổi trả với trang công bố của từng bên. Thay các nguồn gặp lỗi HTTPS bằng tài liệu chính thức bao phủ cùng lỗi thiết bị. Kiểm tra đường dẫn tài liệu, kích thước và đề mục trích dẫn Figma qua manifest.
- **Minh chứng/Commit** — [Crawler](../../crawler/scripts/crawl_electronics_kb.py), [danh mục nguồn](../../crawler/scripts/electronics_sources.json), [manifest và đối chiếu Figma](../../crawler/corpus/electronics-faq-policy/manifest.json). Các tệp nằm trong working tree của nhánh `feat/SCRUM-51-electronics-embedding`.

## SCRUM-51 · Phiên 2 · EmbeddingProvider và kiểm thử bàn giao

- **Thời gian** — 03/12/2026 (UTC+7).
- **Tác giả** — Nguyễn Đức Lãm (phụ trách SCRUM-51).
- **Công cụ/Model** — OpenAI Codex (GPT-6).
- **Prompt đã khử dữ liệu nhạy cảm** — Triển khai hai adapter embedding theo `AI_MODE`, dùng model Gemini 768 chiều ở chế độ live, rồi kiểm thử và cập nhật nhật ký AI.
- **Nội dung AI tạo** — Hai adapter mock và live, cấu hình Spring chọn đúng một provider, cấu hình mẫu cho Gemini và các ca kiểm thử HTTP giả lập. Adapter mock dùng lại thuật toán hash hiện có và chuẩn hóa vector. Adapter live kiểm tra kích thước, giá trị hữu hạn và ánh xạ lỗi quota, timeout.
- **Nội dung tự kiểm chứng & hiệu chỉnh** — Trợ lý chạy lại toàn bộ kiểm thử crawler và backend. Chạy JAR chế độ mock trên PostgreSQL 16 có pgvector trong container tạm, gọi endpoint health và kiểm tra trực tiếp schema sau Flyway. Chi tiết ở bảng dưới.
- **Minh chứng/Commit** — [Cấu hình adapter](../../backend/src/main/java/vn/edu/hcmus/helpdesk/knowledge/infrastructure/embedding/EmbeddingProviderConfiguration.java), [kiểm thử adapter live](../../backend/src/test/java/vn/edu/hcmus/helpdesk/knowledge/infrastructure/embedding/LiveEmbeddingProviderAdapterTest.java) và [cấu hình môi trường mẫu](../../.env.example). Bằng chứng kiểm thử cục bộ dưới đây tương ứng với working tree của nhánh `feat/SCRUM-51-electronics-embedding`.

### Kết quả kiểm thử Phase 4

| Kiểm tra | Lệnh hoặc cách kiểm chứng | Kết quả |
| --- | --- | --- |
| Corpus và manifest | `python3 -B crawler/scripts/crawl_electronics_kb.py --check` | PASS · Đủ 20 tài liệu, đúng dung lượng và ánh xạ đủ ba kịch bản Figma. |
| Unit test crawler | `python3 -B -m unittest discover -s crawler/scripts -p 'test_*.py' -v` | PASS · 4/4 test, gồm nhánh nguồn lỗi giữ được bộ dữ liệu hiện có. |
| Crawl HTTPS | Chạy `crawl_electronics_kb.py --crawl` vào thư mục tạm và đối chiếu với corpus trong repo. | PASS · Bản xuất 20 tài liệu và manifest khớp từng tệp. |
| Build và test backend | `AI_MODE=mock ./mvnw --offline --batch-mode --no-transfer-progress verify` từ `backend/` với Java 21 và kho Maven cục bộ. | PASS · 24/24 test, trong đó có kiểm thử mock, chọn adapter và request/phản hồi Gemini giả lập. |
| Smoke test PostgreSQL và Flyway | Khởi động JAR ở chế độ mock với container `pgvector/pgvector:pg16` tạm. Gọi `GET /api/v1/health` và kiểm tra schema bằng SQL. | PASS · `UP`, `CONNECTED`, 5 migration thành công, `knowledge_chunks.embedding` là `vector(768)` và pgvector đọc vector thử đủ 768 chiều. |
| Smoke test Gemini thật | `GEMINI_API_KEY` chưa có trong môi trường kiểm thử. | NOT RUN · Kết quả của adapter live dựa trên HTTP giả lập. |

