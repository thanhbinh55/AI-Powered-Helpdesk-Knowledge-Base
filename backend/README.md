# Backend — Java 21 và Spring Boot

Backend đã có ứng dụng Spring Boot và các module Identity, Ticket, Knowledge, AI, Workflow. Knowledge có upload bất đồng bộ, parser PDF/TXT/MD, worker lease, vector search và kiểm tra nguồn trích dẫn. Hợp đồng, lệnh chạy kiểm thử và bằng chứng cục bộ SCRUM-37 ở [hồ sơ bàn giao Knowledge](../docs/testing/2026-12-06-scrum-37-handoff.md).

Stack: Java 21, Spring Boot 3, Maven, PostgreSQL 16/pgvector, Flyway, JUnit và kiểm thử tích hợp PostgreSQL. DEC-06 dùng vector 768 chiều; chọn adapter qua AI_MODE=mock/live. Không trộn vector hai mode trong cùng kho dữ liệu.

Nguồn chuẩn: [SRS](../reports/SRS-master.md), [MVP_CONTRACTS](../reports/MVP_CONTRACTS.md), [kế hoạch](../PLAN_TEMPLATE1_AND_DEVELOPMENT.md).

```text
src/main/java/vn/edu/hcmus/helpdesk/
  identity/       # Bình: auth, principal, users/sessions
  ticket/         # Gia Phúc: tickets/messages/events
  knowledge/      # Lãm: upload/jobs/retrieval; EmbeddingProvider owner
  ai/             # Quý Phúc: provider live, RAG/suggestions/snapshots
  workflow/       # Gia Phúc + Quý Phúc: apply/discard phối hợp qua public ports
  common/         # lỗi HTTP/security/config; không đặt entity nghiệp vụ dùng chéo
    ai/           # interface/fake do Lãm sở hữu; adapter live Quý Phúc
src/main/resources/db/migration/
  V1__init_identity.sql
  V2__init_ticket.sql
  V3__init_knowledge.sql
  V4__init_ai.sql
  V5__add_ticket_message_suggestion_fk.sql
src/test/         # unit + integration/concurrency trên PostgreSQL
```

Schema nền là PR phối hợp 09–10/11: Lãm điều phối, mỗi owner viết phần mình; V5 FK sau V4. CI Quý Phúc làm, Bình review; từng owner cung cấp command/test module. Gia Phúc điều phối E2E; Lãm chạy clean-environment smoke. Không thêm migration thứ tự thấp hoặc sửa checksum baseline đã dùng chung.

### Phân loại và tóm tắt phiếu (V8–V9)

Triển khai migration V7 của Knowledge trước V8 và V9 trên DB dùng chung. V9 cấp mã phiếu mới bằng sequence và lưu phiên bản phiếu khi tạo gợi ý. Các gợi ý cũ chưa có phiên bản vẫn đọc được trong lịch sử; Agent cần tạo lại trước khi gửi. Flyway của dự án kiểm tra thứ tự migration khi khởi động.

Ở `AI_MODE=live`, yêu cầu phân loại gửi tiêu đề và mô tả phiếu tới nhà cung cấp AI. Yêu cầu tóm tắt gửi tiêu đề, trạng thái và nội dung trao đổi PUBLIC. Bộ lọc che email, số điện thoại và các mẫu mã truy cập hoặc thông tin xác thực đã nhận diện. Hệ thống che tên người yêu cầu và người phụ trách đã biết, số định danh, mẫu số thẻ, mã đơn, token và các trường địa chỉ có nhãn. Tên người thứ ba hoặc địa chỉ viết tự do vẫn có thể xuất hiện trong prompt. Dùng dữ liệu giả lập khi demo.

Trên mỗi instance, phân loại và tóm tắt dùng chung tối đa 4 lượt live đồng thời và 5 lượt/phút/người theo cấu hình AI. Khi hết hạn mức, luồng tạo phiếu dùng luật và yêu cầu tóm tắt chưa có cache trả HTTP 429. Cache hợp lệ dùng được cả khi hết hạn mức. Tóm tắt chỉ giữ văn bản thuần. Nhân viên kiểm tra lại nội dung trước khi đăng bài.

Quy tắc ưu tiên tìm các cụm “cháy nổ”, “rò điện”, “mất nguồn” trong tiêu đề và mô tả. Câu phủ định như “máy không bị rò điện” cũng nhận `URGENT`. Chỉ Admin thấy gợi ý định tuyến trên phiếu OPEN chưa gán nếu Agent còn hoạt động. Gợi ý dựa trên số phiếu đang giao cho từng Agent. Nhiều phiếu `OPEN` liên tiếp có thể cùng gợi ý một người trước khi nhân viên nhận việc.

Để điều chỉnh mức ưu tiên theo US-15, mở chi tiết phiếu, chọn **Đổi mức ưu tiên**, chọn **Thấp**, **Bình thường** hoặc **Cao** rồi bấm **Lưu ưu tiên**. Agent được sửa phiếu mình phụ trách khi đang xử lý hoặc chờ khách hàng. Admin còn có thể sửa phiếu mới trước khi phân công. Phiếu đã giải quyết hoặc đã đóng chỉ hiển thị mức hiện tại.

Hệ thống chỉ gắn **Khẩn cấp** khi tạo phiếu. Nếu kết quả phân loại chưa phù hợp, người có quyền có thể chuyển sang một trong ba mức thủ công. Mở **Lịch sử yêu cầu** để xem mức cũ, mức mới, người thực hiện và thời điểm. Nếu có xung đột, chọn **Xem dữ liệu mới** và kiểm tra lại phiếu trước khi sửa. [Hợp đồng API](../reports/MVP_CONTRACTS.md#4-ticket-mutation-và-claim)

Không repository/entity chéo module; workflow cùng DB/transaction qua ports, message và APPLIED nguyên tử. Worker nhận/hoàn tất job transaction ngắn với lease token; provider ngoài transaction. Test giữ nguyên TC IDs trong SRS, không suy chất lượng AI từ fake. Analytics/reset password là backlog P1, chưa cài đặt trong cam kết trước 22/11.

Biến môi trường mẫu ở [`.env.example`](../.env.example). Chạy test từ backend bằng `AI_MODE=mock KNOWLEDGE_POLL_DELAY_MS=3600000 ./mvnw --batch-mode --no-transfer-progress verify` với Java 21 và DB_URL/DB_USERNAME/DB_PASSWORD/JWT_SECRET của DB test PostgreSQL có pgvector. Xem hồ sơ bàn giao cho cách tạo DB tạm, giới hạn upload/parser và expected output. Chưa có bằng chứng CI/review thì không coi kết quả cục bộ là đã được merge hoặc nghiệm thu nhóm.
