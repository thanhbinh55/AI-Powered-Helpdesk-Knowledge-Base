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
| GET | /api/v1/tickets/{id}/ai-suggestions | Quyền ticket hiện tại, không Customer. Mỗi mục có `requestedBy` và `requesterName`, kèm `myFeedback` |
| PUT | /api/v1/tickets/{id}/ai-suggestions/{suggestionId}/feedback | Agent đang được giao phiếu, kể cả RESOLVED/CLOSED. Chỉ đánh giá GENERATED hoặc APPLIED. |
| GET | /api/v1/tickets/{id}/ai-suggestions/{suggestionId}/sources/{chunkId}/origin | Quyền đọc lịch sử phiếu và đoạn phải thuộc gợi ý. Trả URL HTTP(S) khai báo ở phiên bản được trích dẫn, hoặc `data: null` khi chưa có link. |
| POST | /api/v1/tickets/{id}/messages | Body/visibility/suggestionId; recheck quyền/state, message+APPLIED nguyên tử |
| POST | /api/v1/ai-suggestions/{id}/discard | Assigned Agent/Admin; GENERATED → DISCARDED |

Không dùng endpoint gốc `/articles/*`, `/ai/classify-ticket` hoặc KB search public của bản khung cũ. API authoring mới của SCRUM-69 nằm dưới `/api/v1/knowledge/articles`, được mô tả riêng phía dưới. Mẫu JSON, nullability, pagination, timeout và mapping prototype có trong SRS/contract; phải bổ sung fixtures/OpenAPI và chạy fake/real cùng contract trước khi coi xong DEV-0.

HTTP: 400 validation, 401 token sai/thiếu, 403 sai role/disabled, 404 không tồn tại hoặc không có quyền tài nguyên, 409 state/version, 413 upload quá lớn, 429 quota, 502 provider/output lỗi, 504 timeout. Không lộ raw secrets/provider error. Suggestion sourceId là **chunk UUID**, suggestionId là JSON còn source_suggestion_id là cột DB.

## Đánh giá gợi ý AI · UC-19 / FR-AI-10

- `AISuggestionDto.myFeedback` trong lịch sử là `HELPFUL` hoặc `NOT_HELPFUL` của chính Agent hiện tại. Giá trị là `null` khi chưa đánh giá, khi vừa tạo gợi ý hoặc khi Admin xem.
- PUT nhận `{"rating":"HELPFUL"}` hoặc `{"rating":"NOT_HELPFUL"}`. HTTP 200 trả `data` gồm `suggestionId` (UUID), `rating`, `createdAt` và `updatedAt` (UTC ISO 8601).
- Gửi lại hoặc đổi lựa chọn chỉ cập nhật bản ghi của cặp gợi ý và Agent, giữ `createdAt` và cập nhật `updatedAt`. Khi chuyển phân công, Agent mới có đánh giá riêng. Không gửi tin nhắn, thay đổi phiếu hay gợi ý.
- Lỗi gồm 400 `VALIDATION_FAILED` khi thiếu hoặc sai rating, 401 `UNAUTHORIZED` khi chưa đăng nhập, 403 `ACCOUNT_DISABLED` hoặc `FORBIDDEN` khi tài khoản bị khóa hoặc sai vai trò, 404 `RESOURCE_NOT_FOUND` khi không truy cập được phiếu hoặc gợi ý không thuộc phiếu, 409 `SUGGESTION_NOT_APPLICABLE` khi trạng thái gợi ý không hợp lệ.

## Knowledge · SCRUM-37, triển khai cục bộ 06/12/2026

Hợp đồng đầy đủ và kiểm thử ở [hồ sơ bàn giao Knowledge](../docs/testing/2026-12-06-scrum-37-handoff.md). Ngoài hai route trong chỉ mục, có `GET /knowledge/documents` (Admin), `GET /knowledge/documents/{id}` (Admin hoặc Agent với READY/published), và ba POST `/knowledge/documents/{id}/publish`, `/knowledge/documents/{id}/archive`, `/knowledge/documents/{id}/retry` (Admin), tất cả dưới prefix `/api/v1`.

Chi tiết giữ metadata ngay dưới `data`, thêm `chunks`, `chunkCount`, `chunkPage`, `attempts`, `maxAttempts`. Chunk gồm `id`, `chunkIndex`, `pageNumber` nullable và `content`; tham số `chunkPage=0&chunkSize=20`, size tối đa 100. JSON search bổ sung `chunkIndex` cùng `chunkId`, `documentId`, `documentTitle`, `pageNumber`, `excerpt`, `similarityScore`; frontend dùng chỉ số bắt đầu 0 này để mở đúng trang nguồn. Không có route binary download và không lộ storageKey/vector.

Port KnowledgeRetriever giữ chữ ký đã chốt. Search gọi ngoài DB transaction; kiểm tra publishability gọi bên trong transaction lưu suggestion/snapshot để giữ shared document lock đến commit. DTO frontend/service/caller AI đã đối chiếu bằng test; owner phía nhận chưa xác nhận review. Chưa có OpenAPI hoàn chỉnh được kiểm chứng cho thay đổi này.

SCRUM-47, chốt ngày 07/12/2026: upload sai extension/MIME thực tế/magic bytes/nội dung trả **415 UNSUPPORTED_FILE_TYPE**; tệp vượt 10 MiB giữ **413 FILE_TOO_LARGE**. Thiếu/rỗng/tên tệp không hợp lệ trả **400 VALIDATION_FAILED**. MIME từ client không được dùng thay kiểm chứng nội dung. PDF chỉ có ảnh nhưng có cấu trúc hợp lệ vẫn nhận 202 rồi worker đánh FAILED/UNSUPPORTED_SCANNED_PDF. Mã TC giữ theo SRS 14.2; nhóm validation upload thuộc TC-KB-02.

## Knowledge authoring · SCRUM-69, Phase 3–8

| Method | Endpoint | Quyền / kết quả |
| --- | --- | --- |
| POST | `/api/v1/knowledge/articles` | Admin enabled; 202 + `data: KnowledgeDocumentDto`; tạo WEB_EDITOR, version 1 và job PENDING nguyên tử |
| PUT | `/api/v1/knowledge/articles/{id}` | Admin enabled; 202 + metadata; chỉ WEB_EDITOR chưa archive, tăng version, hủy lease/job đang hoạt động và tạo job mới |
| GET | `/api/v1/knowledge/documents/{id}/versions` | Admin xem history bài WEB_EDITOR mọi trạng thái; Agent chỉ bài READY/published; Customer 403. Trả `data: KnowledgeVersionDto[]` theo version giảm dần |
| GET | `/api/v1/knowledge/documents?category=&tag=&status=&q=` | Admin enabled; PageResponse metadata, AND các bộ lọc, giữ page/size |
| GET | `/api/v1/knowledge/documents/{id}` | Admin mọi trạng thái; Agent chỉ READY/published; Customer chỉ WEB_EDITOR/READY/published. 200 + detail và tăng viewCount |
| POST | `/api/v1/knowledge/documents/{id}/feedback` | Customer chỉ WEB_EDITOR/READY/published; Agent/Admin tài liệu READY/published được đọc, gồm UPLOAD nội bộ. 200 + `data: KnowledgeVotesDto` |
| DELETE | `/api/v1/knowledge/documents/{id}/feedback` | Cùng quyền với POST. Xóa lựa chọn của người gọi. 200 + `data: KnowledgeVotesDto` với `myVote: null`. |
| GET | `/api/v1/knowledge/public-search?q=&limit=` | Customer/Agent/Admin enabled; chỉ WEB_EDITOR/READY/published. 200 + `data: PublicArticleDto[]`; q rỗng trả bài mới nhất |

POST/PUT dùng JSON đúng tên trường `{ title, content, category, tags }`; `content` là Markdown, không đổi tên thành markdownContent. Title 1–200, content không rỗng/tối đa 2.000.000 ký tự và 10 MiB UTF-8, category 1–100; tags bắt buộc là array, tối đa 20 phần tử, mỗi phần tử tối đa 50 ký tự và không null. Trim title/category/tags, bỏ tag rỗng và trùng không phân biệt hoa/thường; giữ nguyên Markdown source. Validation trả 400 theo envelope chung; không chấp nhận ký tự NUL trong các trường văn bản.

KnowledgeDocumentDto bổ sung `category`, `tags`, `viewCount` để đáp ứng response tạo/sửa bài của PR #36. KnowledgeVersionDto chỉ có `{ versionNumber, title, content, createdByName, createdAt }`; createdByName đọc từ full_name của người sửa bằng scalar SQL projection, không đưa User entity/repository sang Knowledge. Không trả storageKey, contentHash, vector hoặc editedBy/user email trong history. Phương án đọc tên còn cần owner Identity đối soát khi review contract.

Mỗi lần sửa thành công lưu một version/job mới, kể cả chỉ thay metadata; attempts của job cũ không reset. Bài chuyển UPLOADED/unpublished, xóa publishedAt/failureCode hiện hành, giữ view/vote và chunk cũ; phải xử lý xong rồi Admin chủ động publish lại. Hai request sửa được serialize, không tuyên bố optimistic conflict detection vì request không có expectedVersion. Update/archive/retry dùng advisory transaction lock theo document trước khi lấy job locks rồi document lock; worker vẫn giữ thứ tự job→document. Flush việc hủy job trước insert job mới để không vi phạm unique một active job.

Worker xử lý WEB_EDITOR từ snapshot Markdown/current_version lấy trong transaction claim, không đọc hoặc tạo file cho bài web. UPLOAD tiếp tục dùng private storage/parser hiện có. Parse/chunk/embed chạy ngoài DB transaction; complete/fail chỉ được áp dụng khi lease và current_version vẫn khớp. Hoàn tất giữ bài READY/unpublished để Admin công bố lại.

Chunk mới được gắn document_version và nối tiếp MAX(chunk_index)+1 trong khóa ghi document; giữ UNIQUE(document_id,chunk_index), UUID/nội dung/vector và snapshot trích dẫn cũ. Detail/count và tìm kiếm nội bộ chỉ đọc chunk của current_version. JSON chunkIndex luôn là thứ tự 0..n−1 của phiên bản hiện hành, tính trước phân trang/lọc điểm/top-k, không trả index vật lý tăng tiếp trong DB. Guard AI từ chối chunk phiên bản cũ kể cả khi bài đã READY/published lại; lịch sử suggestion đã lưu vẫn giữ citation snapshot gốc.

Ledger so khớp category/tag chính xác sau trim, status thuộc UPLOADED/PROCESSING/READY/FAILED/ARCHIVED; q tìm chuỗi con không phân biệt hoa/thường trên title/originalFilename. Các điều kiện được bind và áp dụng trước count/phân trang; ký tự `%`, `_`, `!` trong q là ký tự thường. Bộ lọc trống được bỏ qua; category tối đa 100, tag 50, q 4000, không nhận NUL. Sai bộ lọc/status trả 400/VALIDATION_FAILED. Thứ tự createdAt giảm dần rồi id tăng dần; giữ clamp page ≥0 và size 1–100 của ledger cũ.

Detail thêm `content`, `helpfulCount`, `notHelpfulCount`, `myVote` ngay dưới data, cùng cấp metadata/chunks hiện có; không tạo tầng document/votes. Content là Markdown gốc của phiên bản hiện tại, null với UPLOAD; counts 0/0 và myVote null nếu chưa bình chọn. myVote chỉ lấy theo principal hiện tại. History vẫn cấm Customer; ledger và semantic /search giữ quyền staff đã quy định, không mở theo quyền detail mới.

Mỗi GET detail thành công, kể cả polling hoặc đọc trang chunk tiếp theo, tăng đúng một view cho cả Customer/staff; đây không phải số người đọc duy nhất. Transaction lấy khóa ghi document từ đầu, kiểm tra quyền/trạng thái rồi tăng counter và tạo response; không nâng khóa FOR SHARE lên ghi. updatedAt/createdAt/publishedAt nội dung, version, vote không đổi. Không tăng view trên request bị từ chối, validation lỗi hoặc transaction lỗi; helper metadata/history/ledger không đếm view. chunkPage phải ≥0, chunkSize 1–100, ngoài khoảng trả 400 thay vì clamp như implementation detail cũ.

Feedback nhận JSON `{ helpful: true|false }`; helpful là Boolean bắt buộc. Thiếu/null trả 400/VALIDATION_FAILED; JSON sai cấu trúc hoặc chuỗi/số/array/object thay boolean trả 400/MALFORMED_JSON, sai Content-Type trả 415/UNSUPPORTED_MEDIA_TYPE. Parser boolean nghiêm ngặt chỉ áp dụng cho field này, không đổi coercion của API khác. user_id luôn lấy từ principal đã kiểm tra enabled; userId trong body hoặc header tự khai không được dùng để chọn người bình chọn.

Transaction feedback giữ khóa chia sẻ trên tài liệu khi kiểm tra quyền, cập nhật phiếu và đọc lại tổng. POST upsert theo PK(document_id,user_id). Đổi true↔false thay phiếu trước đó. DELETE chỉ xóa hàng của người gọi và có thể lặp lại khi họ chưa có phiếu. Response trả `{ helpfulCount, notHelpfulCount, myVote }` với `myVote` của chính người gọi. Cả hai thao tác giữ nguyên lượt xem, thời điểm cập nhật và phiên bản nội dung. Tài liệu UPLOADED/PROCESSING/FAILED/ARCHIVED hoặc READY chưa công bố trả 404. Thiếu JWT trả 401. Tài khoản bị vô hiệu hóa nhận 403.

Khóa document được giữ đến commit, serialize vote với edit/archive và các vote khác trên cùng tài liệu. Nếu edit/archive commit trước, request đang chờ phải xét lại trạng thái và từ chối mà không đổi phiếu cũ. Nếu vote giữ khóa trước thì vote có thể commit hợp lệ, sau đó archive giữ nguyên feedback. Tổng trong response đúng tại thời điểm transaction đọc; không cam kết bất biến sau các lượt vote tiếp theo. Lỗi sau SQL upsert rollback cả insert/update và timestamp phiếu.

Public search nhận q tùy chọn, tối đa 4000 ký tự, không chứa NUL; limit 1–20, mặc định 10. Sai q/range trả 400/INVALID_REQUEST; sai kiểu limit trả envelope validation chung. Thiếu JWT 401, disabled 403. Q thiếu/rỗng/whitespace: không gọi embedding, lấy bài theo updatedAt giảm dần rồi documentId tăng dần, excerpt từ chunk đầu tiên của phiên bản hiện hành (rỗng nếu chưa có chunk), không tăng lượt xem.

Q có nội dung được trim và embed một lần ngoài DB transaction; kiểm tra model không rỗng/vector đúng 768 chiều, hữu hạn và khác zero. Query DB trong transaction ngắn, lọc source/status/published/current_version trước ranking. Điểm chunk = `0.7 * clamp(1 - cosine_distance, 0, 1) + 0.3 * ts_rank_cd(to_tsvector('simple'::regconfig, content), websearch_to_tsquery('simple'::regconfig, q), 32)`; chỉ nhận điểm >0. Không áp ngưỡng vector nội bộ 0.72; không tự bỏ dấu tiếng Việt/OCR. GIN V7 giữ nguyên expression simple; việc chọn index do PostgreSQL planner quyết định.

Chọn chunk điểm cao nhất mỗi document trước LIMIT, hòa điểm ưu tiên chunk_index/id, rồi xếp bài theo điểm giảm dần/updatedAt giảm dần/documentId tăng dần. Public DTO không có chunkIndex; thứ tự chunk trong cùng phiên bản dùng để chọn excerpt khi hòa điểm. Excerpt tối đa 500 ký tự Unicode, không tạo HTML highlight. PublicArticleDto chỉ có `{ documentId, title, excerpt, category, tags, viewCount, updatedAt, helpfulCount, notHelpfulCount, myVote }`; tags luôn array, counts 0/0 và myVote null nếu chưa vote. Aggregate vote theo principal trong cùng SQL sau top-k, không nhân totals theo chunk hoặc trả user_id.

Vector sai trả 502/AI_PROVIDER_ERROR; lỗi quota/provider/timeout giữ 429/502/504 và mã hiện có. Không fallback keyword-only hoặc danh sách mới nhất khi q không rỗng gặp lỗi embedding; nhánh q rỗng vẫn dùng được khi provider lỗi. Public search không mở quyền Customer gọi /search và không bỏ UPLOAD khỏi KnowledgeRetriever nội bộ.

**Cập nhật sau kiểm toán bảo mật & hiệu năng (`V9`, 09/12/2026):**
- **Flyway & DB (`V9__kb_authoring_and_metrics.sql`):** Đổi `V7` → `V9` (tránh xung đột `V8` đã chạy trên Supabase), thêm cột `published_at` trên `knowledge_document_versions` cùng các index FTS (`content`, `title`), `knowledge_ingestion_jobs(document_id, created_at DESC)`, `knowledge_chunks(document_id, document_version, chunk_index)`, partial index listing công khai và HNSW vector index.
- **Chi tiết tài liệu phân tách theo vai trò (`GET /documents/{id}`):** `CUSTOMER` chỉ nhận `{ id, title, content, category, tags, viewCount, updatedAt, helpfulCount, notHelpfulCount, myVote }` (không trả `chunks[]`, `attempts`, `uploadedBy` hay metadata nội bộ); `AGENT` nhận nội dung + `chunks` nhưng ẩn `uploadedBy`, `attempts`, `maxAttempts`, `failureCode`, `archivedAt`; `ADMIN` nhận đầy đủ kèm `currentVersion`. Đọc và `POST /feedback` dùng `FOR SHARE` (không chặn AI Copilot); `viewCount` chỉ tăng nguyên tử trong transaction riêng khi `CUSTOMER`/`AGENT` đọc bài `READY` + `published = true` tại `chunkPage = 0` (không đếm khi Admin polling/mở editor hoặc lật trang chunk).
- **Lịch sử phiên bản (`/versions`) & Sửa bài (`PUT /articles/{id}`):** `publish()` đánh dấu `published_at` cho version hiện hành; `AGENT` chỉ thấy các version đã từng công bố (`published_at IS NOT NULL`), `ADMIN` thấy toàn bộ. `KnowledgeArticleRequest` giới hạn `content <= 360.000` ký tự (khớp 200 chunk), chặn `\uFEFF` ở `title`, hỗ trợ thêm `expectedVersion` tùy chọn (trả `409 CONFLICT` nếu lệch).
- **Tìm kiếm (`/public-search`, `/documents`, `/search`):** `/public-search` giới hạn `q <= 500` ký tự, nhận thêm `category` tùy chọn, dùng 2 nhánh top-K (vector `>= 0.55` + GIN FTS `@@` trên `content`/`title`/`tags`), áp rate-limit theo user (30 req/phút), `Semaphore` đồng thời và cache embedding ngắn hạn. Ledger `/documents` lọc `category`/`tag` không phân biệt hoa/thường; `/search` bổ sung `category`, `tags` (giữ nguyên `KnowledgeRetriever`).
- **Phạm vi PR #42:** Revert toàn bộ thay đổi `frontend/` khỏi `PR #42` để tránh xung đột với `PR #36`; mọi endpoint `KnowledgeController` dùng `@CurrentActor` ở tham số đầu tiên.

**Phạm vi backend đã triển khai:** các API authoring/history/detail/filter/feedback và public hybrid. Phase 8 đã đối chiếu JSON thật và chạy 3 smoke UI/API trên bản kết hợp tạm backend SCRUM-69 + frontend PR #36 (`deb5a0bc`), gồm tạo/sửa/publish/history/vote/archive, Customer chặn UPLOAD/history và regression upload/Agent. [Hồ sơ kết quả](../docs/testing/2026-12-09-knowledge-authoring-hybrid-results.md) có JSON/ảnh và phần NOT RUN. PR #36 chưa nằm trong main đã kiểm tra; kết quả này không thay việc owner hợp nhất frontend, CI hoặc review contract phía nhận.

Phase 8 sửa helper trạng thái frontend: cột Xử lý theo status (`ARCHIVED` → Lưu trữ), cột Công bố theo boolean published (archive → Chưa công bố); không dùng badge công bố để biểu diễn lưu trữ. Trường JSON/status/enum backend không đổi. Client PR #36 hiện gửi category/tag; status/q ledger được kiểm bằng HTTP, chưa thêm điều khiển UI cho hai filter đó.

Head PR #36 còn guard `supportsArticles` dựa trên metadata nên có thể hiện history cho UPLOAD V7. [Patch bàn giao riêng](../docs/testing/assets/scrum69/pr36-upload-history.patch) giới hạn tab theo content khác null và thêm regression; build + 34 fixture Knowledge/QA liên quan đạt trên bản kết hợp. Backend giữ history chỉ cho WEB_EDITOR; owner frontend hợp nhất patch, không đổi API để trả history cho file. Smoke API thật chạy trước patch này, nhánh ẩn tab được kiểm bằng fixture riêng.

## Thống kê phiếu D03 · SCRUM-82 / SCRUM-83 (UC-17, FR-TK-12)

`GET /api/v1/admin/analytics/tickets/summary` chỉ dành cho Admin đang hoạt động.
Máy chủ kiểm tra quyền trước khi trả dữ liệu. Chưa đăng nhập nhận `401`, Customer hoặc Agent nhận `403 FORBIDDEN`. Phản hồi lỗi không chứa số liệu.

Ví dụ phản hồi `200 OK`

```json
{
  "data": {
    "generatedAt": "2026-11-16T04:10:00Z",
    "totalTickets": 10,
    "byStatus": [
      { "status": "OPEN", "count": 2 },
      { "status": "IN_PROGRESS", "count": 3 },
      { "status": "WAITING_CUSTOMER", "count": 1 },
      { "status": "RESOLVED", "count": 1 },
      { "status": "CLOSED", "count": 3 }
    ],
    "byAssignee": [
      { "agentId": "a1", "agentName": "Trần Quốc Bảo", "enabled": true, "count": 6 },
      { "agentId": "a2", "agentName": "Lý Gia Huy", "enabled": false, "count": 2 }
    ],
    "unassignedCount": 2
  }
}
```

- `generatedAt` là thời điểm lấy số liệu theo ISO 8601 UTC. Hai bảng dùng cùng tập phiếu tại thời điểm đó. Mọi số đếm là số nguyên không âm.
- Mỗi phiếu thuộc đúng một trong năm trạng thái trên. API trả đủ năm nhóm, kể cả nhóm có số đếm bằng 0. `sum(byStatus.count) = totalTickets`.
- Nhóm theo `agentId` của người phụ trách hiện tại. Giữ nhân viên đã vô hiệu hóa (`enabled: false`) nếu vẫn còn phiếu gắn với họ. Chỉ phiếu chưa có người phụ trách mới tính vào `unassignedCount`. `sum(byAssignee.count) + unassignedCount = totalTickets`.
- Khi hệ thống chưa có phiếu, trả `200` với `totalTickets: 0`, cả năm nhóm trạng thái bằng 0, `unassignedCount: 0` và `byAssignee` rỗng hoặc chỉ có nhóm bằng 0.

## Phân trang Cursor (Infinite Scroll) & Admin 1 màn hình

| Method | Endpoint | Quyền / kết quả |
| --- | --- | --- |
| GET | `/api/v1/tickets/cursor` | Customer/Agent/Admin theo cùng phạm vi và bộ lọc `GET /api/v1/tickets`; trả `CursorPageResponse<TicketDto>` |
| GET | `/api/v1/knowledge/public-search/cursor` | Customer/Agent/Admin enabled; trả `CursorPageResponse<PublicArticleDto>` cho màn hình Hỏi đáp |
| GET | `/api/v1/admin/agents?status=&q=&page=&size=` | Admin enabled; tìm không phân biệt hoa/thường theo `fullName` hoặc `email`, xếp `createdAt DESC, id ASC` |

- `GET /api/v1/tickets/cursor` nhận `cursor` (tùy chọn), `size` (`1..100`, mặc định `12`), `sort` (`UPDATED_DESC`, `UPDATED_ASC`, `CREATED_DESC`, `CREATED_ASC`), `status`, `assignedTo`, `q`, `createdFrom`, `createdBefore`. Cursor Base64url mã hóa `(order, epochSecond, nano, id)` và bị từ chối với `400 INVALID_REQUEST` nếu sai định dạng hoặc không khớp thứ tự sắp xếp hiện tại.
- `GET /api/v1/knowledge/public-search/cursor` nhận `q` (tối đa `500` ký tự), `category` (tùy chọn), `cursor` (tùy chọn) và `limit` (`1..20`, mặc định `10`). Nhánh duyệt mới nhất mã hóa `(NEWEST, updatedAtEpochSecond, nano, documentId)`; nhánh tìm kiếm lai mã hóa `(HYBRID, scoreBits, updatedAtEpochSecond, nano, documentId)` trên cùng tập ứng viên tối đa `500` bài. Cursor sai định dạng hoặc lệch chế độ trả `400 INVALID_REQUEST`.
- Cả hai endpoint đều giữ nguyên `GET /api/v1/tickets`, `GET /api/v1/knowledge/public-search` và `GET /api/v1/knowledge/documents` để tương thích với bộ đếm Sidebar (`size=1`), gợi ý khi tạo phiếu (`limit=3`) và màn hình quản trị phân trang số (`size=6` với Admin Tickets/Agents, `size=5` với Knowledge Ledger).
- Response envelope dùng `{ data: T[], page: { size, hasNext, nextCursor, totalElements } }`, trong đó `totalElements` có thể `null` ở các trang sau trang đầu.
