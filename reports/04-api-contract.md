# API Contract — chỉ mục baseline

> Cập nhật 03/11/2026. Gia Phúc điều phối OpenAPI/DTO/ports 09–10/11; mỗi owner viết phần mình, owner phía nhận review. Chưa có OpenAPI hoàn chỉnh được chạy kiểm chứng.

Nguồn chuẩn: [SRS Mục 11](SRS-master.md), [MVP_CONTRACTS](MVP_CONTRACTS.md). Prefix `/api/v1`, JSON camelCase, UTC ISO 8601; wrapper data/page/error theo SRS. Principal lấy JWT đã xác minh, enabled kiểm tra server-side; cookie/CSRF/refresh theo contract.

| Method | Endpoint đầy đủ | Quyền / kết quả |
|---|---|---|
| POST | /api/v1/auth/login | Public, kiểm tra credential/disabled |
| POST | /api/v1/tickets | Customer, 201; không cho Agent tự tạo |
| GET | /api/v1/tickets | Theo role/ownership, phân trang |
| POST | /api/v1/tickets/{id}/claim | Agent/Admin, atomic claim và 409 khi tranh chấp |
| POST | /api/v1/knowledge/documents | Admin, multipart upload 202 |
| GET | /api/v1/knowledge/search | Agent/Admin; nguồn READY + published |
| POST | /api/v1/tickets/{id}/ai-suggestions | Assigned Agent/Admin, không tự gửi message |
| GET | /api/v1/tickets/{id}/ai-suggestions | Quyền ticket hiện tại, không Customer |
| POST | /api/v1/tickets/{id}/messages | Body/visibility/suggestionId; recheck quyền/state, message+APPLIED nguyên tử |
| POST | /api/v1/ai-suggestions/{id}/discard | Assigned Agent/Admin; GENERATED → DISCARDED |

Không dùng `/articles/*`, `/ai/classify-ticket` hoặc KB search public của bản khung cũ. Mẫu JSON, nullability, pagination, timeout và mapping prototype có trong SRS/contract; phải bổ sung fixtures/OpenAPI và chạy fake/real cùng contract trước khi coi xong DEV-0.

HTTP: 400 validation, 401 token sai/thiếu, 403 sai role/disabled, 404 không tồn tại hoặc không có quyền tài nguyên, 409 state/version, 413 upload quá lớn, 429 quota, 502 provider/output lỗi, 504 timeout. Không lộ raw secrets/provider error. Suggestion sourceId là **chunk UUID**, suggestionId là JSON còn source_suggestion_id là cột DB.

## Knowledge · SCRUM-37, triển khai cục bộ 06/12/2026

Hợp đồng đầy đủ và kiểm thử ở [hồ sơ bàn giao Knowledge](../docs/testing/2026-12-06-scrum-37-handoff.md). Ngoài hai route trong chỉ mục, có `GET /knowledge/documents` (Admin), `GET /knowledge/documents/{id}` (Admin hoặc Agent với READY/published), và ba POST `/knowledge/documents/{id}/publish`, `/knowledge/documents/{id}/archive`, `/knowledge/documents/{id}/retry` (Admin), tất cả dưới prefix `/api/v1`.

Chi tiết giữ metadata ngay dưới `data`, thêm `chunks`, `chunkCount`, `chunkPage`, `attempts`, `maxAttempts`. Chunk gồm `id`, `chunkIndex`, `pageNumber` nullable và `content`; tham số `chunkPage=0&chunkSize=20`, size tối đa 100. JSON search bổ sung `chunkIndex` cùng `chunkId`, `documentId`, `documentTitle`, `pageNumber`, `excerpt`, `similarityScore`; frontend dùng chỉ số bắt đầu 0 này để mở đúng trang nguồn. Không có route binary download và không lộ storageKey/vector.

Port KnowledgeRetriever giữ chữ ký đã chốt. Search gọi ngoài DB transaction; kiểm tra publishability gọi bên trong transaction lưu suggestion/snapshot để giữ shared document lock đến commit. DTO frontend/service/caller AI đã đối chiếu bằng test; owner phía nhận chưa xác nhận review. Chưa có OpenAPI hoàn chỉnh được kiểm chứng cho thay đổi này.

SCRUM-47, chốt ngày 07/12/2026: upload sai extension/MIME thực tế/magic bytes/nội dung trả **415 UNSUPPORTED_FILE_TYPE**; tệp vượt 10 MiB giữ **413 FILE_TOO_LARGE**. Thiếu/rỗng/tên tệp không hợp lệ trả **400 VALIDATION_FAILED**. MIME từ client không được dùng thay kiểm chứng nội dung. PDF chỉ có ảnh nhưng có cấu trúc hợp lệ vẫn nhận 202 rồi worker đánh FAILED/UNSUPPORTED_SCANNED_PDF. Mã TC giữ theo SRS 14.2; nhóm validation upload thuộc TC-KB-02.
