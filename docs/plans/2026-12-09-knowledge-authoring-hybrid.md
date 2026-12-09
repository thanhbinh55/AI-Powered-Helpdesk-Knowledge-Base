# Kế hoạch triển khai Knowledge Authoring & Hybrid Search

**Ngày lập:** 09/12/2026. **Phụ trách:** Nguyễn Đức Lãm. **Task:** SCRUM-69 (người phụ trách xác nhận trong Phase 1).

**Mục tiêu:** Soạn/sửa bài Markdown trên web, lưu lịch sử phiên bản, đo lượt xem/bình chọn và tìm kiếm hybrid cho Hỏi đáp của Customer; giữ tài liệu UPLOAD trong kho nội bộ.

**Kiến trúc:** Mở rộng module `vn.edu.hcmus.helpdesk.knowledge`, tái sử dụng pipeline ingestion có lease và EmbeddingProvider 768 chiều. WEB_EDITOR lưu Markdown trong DB; UPLOAD tiếp tục dùng private storage. Tìm kiếm công khai có bộ lọc riêng, không mở quyền Customer cho KnowledgeRetriever nội bộ.

**Công nghệ:** Java 21, Spring Boot, Flyway V7, PostgreSQL/pgvector, PostgreSQL Full-Text Search, JUnit/MockMvc, frontend React/TypeScript của PR #36.

**Nhánh triển khai:** `feat/knowledge-authoring-hybrid`, tách từ main mới nhất có V6. **Migration:** `V7__kb_authoring_and_metrics.sql`.

**Trạng thái:** Phase 1–8 đã triển khai và có hồ sơ kiểm chứng cục bộ: backend 221/221, frontend kết hợp PR #36 78/78, frontend nhánh hiện tại 14/14, UI/API thật 3/3; patch history UPLOAD cho PR #36 có build và 34/34 fixture liên quan đạt. Chưa hợp nhất PR #36/patch hoặc có CI/review owner trên commit cuối. Không coi các số test là xác nhận Done Jira. Jira backend là SCRUM-69; SCRUM-67 thuộc frontend PR #36.

## Baseline đã đọc khi lập kế hoạch

- Workspace đang ở `main`, HEAD `098d5d9`; kiểm tra remote ngày 09/12/2026 xác nhận main cùng commit. Migration mới nhất là `V6__auth_lockout.sql`, chưa có V7 trong workspace.
- PR #36 có head `deb5a0bc207996ac48c0c51e6557c23522c121ef`, khớp ref `origin/feat/ui-enhancements-p1` đã có cục bộ. Đã đọc `frontend/src/types/api.ts`, `frontend/src/services/knowledgeApi.ts` và các caller Knowledge/Hỏi đáp ở commit này.
- Frontend trên main chưa có đầy đủ contract mới. Không dùng file `api.ts` cũ trên main để tự đặt lại tên JSON; không cần merge toàn bộ PR #36 chỉ để đọc contract.
- `knowledge_documents.storage_key` hiện NOT NULL; worker luôn đọc file; chunks có UNIQUE `(document_id, chunk_index)` và bị `ai_suggestion_sources` tham chiếu bằng FK. Đây là các điểm phải xử lý khi thêm bài soạn và sửa phiên bản.
- Controller `/documents` hiện là sổ Admin; `/search`/KnowledgeRetriever dành cho Agent/Admin. Tách endpoint `/public-search` để tránh làm lộ UPLOAD.
- Hai tệp Word cá nhân và kế hoạch SCRUM-37 untracked không thuộc task này.

Nguồn: [Controller](../../backend/src/main/java/vn/edu/hcmus/helpdesk/knowledge/api/KnowledgeController.java), [schema V3](../../backend/src/main/resources/db/migration/V3__init_knowledge.sql), [schema V4](../../backend/src/main/resources/db/migration/V4__init_ai.sql), [V6](../../backend/src/main/resources/db/migration/V6__auth_lockout.sql), [PR #36](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/pull/36).

## Contract bắt buộc

| API | Quyền / điều kiện | JSON / kết quả |
| --- | --- | --- |
| `POST /api/v1/knowledge/articles` | ADMIN enabled | Body đúng `{ title, content, category, tags }`; trả KnowledgeDocumentDto sau khi lưu bền vững và tạo job |
| `PUT /api/v1/knowledge/articles/{id}` | ADMIN enabled, đúng bài WEB_EDITOR | Cùng body; tạo phiên bản mới và job cho nội dung mới |
| `GET /api/v1/knowledge/documents` | Giữ quyền sổ Admin hiện có | Thêm filter `category`, `tag`, `status`, `q`; giữ `page`, `size` và PageResponse |
| `GET /api/v1/knowledge/documents/{id}` | Staff theo quyền đọc; Customer chỉ đọc bài công khai WEB_EDITOR | Giữ DTO detail/chunks cũ, bổ sung content/votes; tăng viewCount trên lần GET thành công |
| `GET /api/v1/knowledge/documents/{id}/versions` | AGENT/ADMIN | `data: [{ versionNumber, title, content, createdByName, createdAt }]` |
| `POST /api/v1/knowledge/documents/{id}/feedback` | CUSTOMER/staff enabled, kiểm tra quyền trên tài liệu | Body `{ helpful: boolean }`; trả `data: { helpfulCount, notHelpfulCount, myVote }` |
| `GET /api/v1/knowledge/public-search?q=&limit=` | CUSTOMER/AGENT/ADMIN enabled | `data: PublicArticleDto[]`; chỉ WEB_EDITOR/READY/published; q rỗng lấy bài mới nhất |

Các trường bổ sung phải nằm đúng cấp JSON:

```text
KnowledgeDocumentDto += category, tags, viewCount
KnowledgeDocumentDetailDto += content, helpfulCount, notHelpfulCount, myVote
KnowledgeVersionDto = versionNumber, title, content, createdByName, createdAt
KnowledgeVotesDto = helpfulCount, notHelpfulCount, myVote
PublicArticleDto = documentId, title, excerpt, category, tags, viewCount,
                   updatedAt, helpfulCount, notHelpfulCount, myVote
```

- `content` là tên HTTP; `markdown_content` là tên lưu DB. Không trả `markdownContent` thay thế cho `content`.
- `tags` là JSON array; `myVote` là boolean hoặc null, không phải chuỗi Có/Không hoặc số ±1. Counts mặc định 0, không null; người chưa vote nhận `myVote=null`.
- Giữ envelope `ApiResponse` cho object/list và `PageResponse` cho sổ tài liệu. DTO detail hiện dùng JsonUnwrapped: không tạo thêm tầng `document` trong response.
- PR #36 cho phép một số trường optional để tương thích backend cũ, nhưng backend mới phải trả đủ các trường đã giao. Frontend chấp nhận feedback 204 chỉ là fallback; task này yêu cầu trả totals, dự kiến 200.
- Không tự thêm field bắt buộc vào request ngoài bốn field đã chốt. Không trả storageKey, vector, lịch sử nội bộ hoặc thông tin tài khoản nhạy cảm cho Customer.

## Các quyết định sau Phase 1

Người phụ trách đã xác nhận SCRUM-69 và chọn **giữ nguyên ràng buộc UNIQUE của Template 2**. Sau khi đối chiếu tài liệu, đã duyệt phương án chunk_index tăng tiếp trong DB, gắn document_version và ánh xạ thứ tự hiện hành về JSON 0..n−1. Quy tắc sửa bài bỏ công bố và mỗi GET detail hợp lệ tăng view được áp dụng theo chỉ dẫn có điều kiện của người phụ trách vì không trái quy tắc đã ghi trong Template 2. Các giới hạn/hành vi HTTP phía dưới là lựa chọn triển khai trong phạm vi yêu cầu; không coi đó là xác nhận của reviewer hoặc owner module khác.

| Điểm cần thống nhất | Đề xuất cho implementation |
| --- | --- |
| HTTP create/update | Trả 202 + KnowledgeDocumentDto vì ingestion chạy nền; feedback trả 200 + totals; không gọi AI trong request |
| Sửa bài đã công bố | Bản mới chuyển UPLOADED/PROCESSING và published=false; phải READY rồi Admin công bố lại. Không phục vụ bản đang sửa cho Customer |
| Phiên bản chunk và FK trích dẫn | Thêm `document_version` trong V7 nhưng **giữ UNIQUE(document_id,chunk_index)**. Chunk mới có chỉ số vật lý bắt đầu từ MAX(chunk_index)+1 dưới khóa document; giữ nguyên chunk cũ. JSON chunkIndex là thứ tự 0..n−1 trong phiên bản hiện hành, tính trước phân trang/top-k |
| WEB_EDITOR không có file gốc | **Giữ storage_key NOT NULL/UNIQUE và các constraint metadata V3.** Gán UUID kỹ thuật riêng; WEB_EDITOR đọc Markdown từ DB, không đọc/tạo file giả. Metadata dùng tên `.md`, MIME text/markdown, size/hash từ UTF-8 content. Maintenance chỉ lấy key của UPLOAD |
| Giới hạn nội dung | Title 1–200; content không rỗng, tối đa 2.000.000 ký tự và 10 MiB UTF-8. Category trim, 1–100 ký tự; tối đa 20 tag, mỗi tag trim 1–50, loại trùng không phân biệt hoa/thường nhưng giữ cách viết đầu tiên. Category không bị đóng cứng vào danh sách frontend |
| Feedback cho tài liệu nào | Customer chỉ WEB_EDITOR/READY/published; staff vote trên tài liệu READY/published mà họ được đọc, gồm UPLOAD nội bộ. Draft/PROCESSING/FAILED/ARCHIVED không nhận vote; không mở quyền qua feedback |
| Lượt xem và polling | Theo yêu cầu hiện tại: mỗi GET detail thành công +1, kể cả request lặp/polling. Nếu muốn một lượt trên một lần mở màn hình, cần thống nhất thêm với frontend; không tự áp dụng đếm theo user hoặc thời gian |
| History và tên người sửa | Customer không được xem; Admin đọc history WEB_EDITOR ở mọi trạng thái; Agent theo cùng visibility như detail (READY/published). Cách lấy full_name qua public port/projection cần đối soát owner Identity trước Phase 3; không import UserRepository/entity chéo module hoặc giả tên bằng email |
| Tiếng Việt trong keyword search | Dùng cấu hình FTS `simple` cho cả index và query; chưa cam kết tìm không dấu/OCR hoặc thêm extension ngoài yêu cầu |
| Ngưỡng public search | 0.7 vector + 0.3 keyword, lấy hybridScore >0; không áp ngưỡng vector nội bộ 0.72. q rỗng không embed; q có nội dung mà embedding lỗi thì trả lỗi provider qua envelope hiện có, không âm thầm đổi sang keyword-only |
| Jira/migration phối hợp | SCRUM-69 do người phụ trách cung cấp; main hiện chưa có V7. Kiểm tra lại main trước Phase 2 để tránh đụng migration nhánh khác; chưa gửi thông báo giữ chỗ thay người phụ trách |

### Đối chiếu Template 2

Đã đọc trực tiếp `/home/lam/Downloads/[SE - Nhóm 4] Template2-ThietKe-Clarune-04.docx`, không chỉ dựa vào bản Markdown xuất kèm repo:

- Mục 3.3.3 và Bảng 4.8 có UNIQUE(document_id,chunk_index); phần quan hệ AI yêu cầu không xóa cứng chunk đã được trích dẫn. Phương án đổi unique thành ba cột đã bị người phụ trách từ chối và được loại khỏi kế hoạch.
- Ví dụ v1 có chỉ số DB 0,1; v2 có DB 2,3. Giữ toàn bộ row/chunk UUID; detail/search v2 trả chunkIndex 0,1, loại v1 khỏi truy vấn mới bằng document_version=current_version. Không ghi đè chunk v1 hoặc đổi request/response của PR #36.
- Quy tắc chỉ Admin công bố tài liệu READY, status/published tách biệt được giữ nguyên; quy trình sửa bài là phần mở rộng của SCRUM-69, không tự công bố lại sau ingestion.
- Template 2 không có view_count hoặc quy tắc đếm lượt xem; mỗi GET detail hợp lệ +1 là yêu cầu mới. Polling có thể làm tăng lượt; không coi đây là số người đọc duy nhất.
- Phần chú thích Bảng 4.8 nêu hybrid search nằm ngoài baseline V1–V5 và có thể khảo sát khi cần đối sánh mã model/lỗi. SCRUM-69 đưa chức năng này vào V7; GIN expression index không buộc thêm cột tsvector hoặc sửa migration cũ.
- WEB_EDITOR/versions/feedback/hybrid và cột document_version là phần mở rộng V7, không nói chúng đã được thiết kế sẵn trong Template 2. Không sửa V1–V6 hoặc bản Word đã chốt.

## Phase 1 · Chốt baseline, nhánh và contract

**Đầu ra:** nhánh đúng base, quyết định kỹ thuật được ghi lại, checklist contract với PR #36.

**Hoàn tất ngày 09/12/2026:**

- [x] Fetch origin; main vẫn `098d5d9c9e0233acb0b8af20678a74faf2305aa6`, có V1–V6, chưa có V7. Working tree ban đầu không có tracked/staged changes; giữ Word và kế hoạch SCRUM-37 untracked ngoài phạm vi.
- [x] Tạo nhánh `feat/knowledge-authoring-hybrid` từ origin/main, không đặt upstream về main, không merge PR #36 hoặc commit/push.
- [x] Task backend SCRUM-69 do người phụ trách xác nhận. PR #36/ref frontend vẫn ở `deb5a0bc207996ac48c0c51e6557c23522c121ef`; đối chiếu types/service/caller, giữ request content và các DTO bổ sung đúng tên.
- [x] Đọc Word Template 2, ghi khác biệt của đề xuất đổi unique, nhận lựa chọn thay thế giữ unique từ người phụ trách. Quy ước implementation đã ghi trong bảng trên; không tự xác nhận owner Identity/AI/frontend đã review.
- [x] Java OpenJDK 21.0.11 tại `/usr/lib/jvm/java-21-openjdk-amd64`; `backend/./mvnw --version` chạy Maven 3.10.1 thành công. Dùng JDK cài cố định, không phụ thuộc bộ JDK /tmp cũ.
- [x] Tạo container riêng `clarune-authoring-test-db`, image `pgvector/pgvector:pg16`, DB/user `clarune_ka_test`, cổng `127.0.0.1:32768`. Không truy vấn hoặc sửa DB demo `clarune-postgres` đang chạy ở 5432.
- [x] pg_isready đạt; SQL xác nhận đúng DB/user, extension vector 0.8.7 và vector thử đủ 768 chiều. Public schema có **0 bảng ứng dụng**; Phase 1 chỉ bật extension, chưa chạy Flyway hoặc test nghiệp vụ.
- [x] Env test riêng `/tmp/clarune-ka-tools/phase1-test.env`, quyền 600; mật khẩu/JWT ngẫu nhiên không ghi vào repo hoặc log. AI_MODE=mock, poll=3600000 ms; private storage `/tmp/clarune-ka-tools/storage`.

Container được giữ cho Phase 2. Nếu /tmp bị dọn hoặc container đã dừng, cần tạo lại môi trường; cổng 32768 là kết quả phiên này, không phải cấu hình bắt buộc của dự án. Muốn dừng khi không còn dùng: `docker stop clarune-authoring-test-db` (container có --rm, sẽ xóa DB tạm).

Kiểm tra lại trước Phase 2, từ gốc repo:

```bash
source /tmp/clarune-ka-tools/phase1-test.env
"$JAVA_HOME/bin/java" -version
docker exec clarune-authoring-test-db pg_isready -U clarune_ka_test -d clarune_ka_test
cd backend
./mvnw --version
```

**Mẫu contract đã đối chiếu — fixture mô tả, chưa phải response API đã chạy:**

```json
{
  "title": "FAQ TV không lên nguồn",
  "content": "# Kiểm tra nguồn TV\nKiểm tra nguồn điện theo hướng dẫn của thiết bị.",
  "category": "TV",
  "tags": ["nguồn", "TV"]
}
```

POST/PUT dùng body trên, dự kiến 202 + metadata UPLOADED/unpublished với category/tags/viewCount; không nhận markdownContent. Versions và feedback đúng shape:

```json
{"data":[{"versionNumber":1,"title":"FAQ TV không lên nguồn","content":"# Kiểm tra nguồn TV\nKiểm tra nguồn điện theo hướng dẫn của thiết bị.","createdByName":"Người soạn","createdAt":"2026-12-09T00:00:00Z"}]}
```

```json
{"data":{"helpfulCount":1,"notHelpfulCount":0,"myVote":true}}
```

Public search không trả id thay documentId:

```json
{"data":[{"documentId":"00000000-0000-4000-8000-000000000001","title":"FAQ TV không lên nguồn","excerpt":"Kiểm tra nguồn điện theo hướng dẫn của thiết bị.","category":"TV","tags":["nguồn","TV"],"viewCount":1,"updatedAt":"2026-12-09T00:00:00Z","helpfulCount":1,"notHelpfulCount":0,"myVote":null}]}
```

Detail giữ metadata/chunks/chunkPage/attempts/maxAttempts ở data, thêm content và votes cùng cấp; UPLOAD content=null. Không tạo nested document. Những fixture này là căn cứ assertion ở phase tương ứng, không đánh dấu API PASS từ việc đọc TypeScript.

1. Kiểm tra working tree, fetch main; không thêm Word/tệp cá nhân vào commit.
2. Xác nhận V6 đã có và V7 chưa bị task khác sử dụng. Nếu main thay đổi, ghi commit mới thay baseline phía trên.
3. Tạo nhánh từ main mới nhất; chưa merge/cherry-pick toàn bộ PR #36 khi chưa xác định phần cần tích hợp.
4. Đọc lại head PR #36 nếu PR cập nhật; lập mẫu JSON create/detail/version/vote/public-search theo bảng contract.
5. Chốt các đề xuất trong bảng trên, đặc biệt versioned chunks, trạng thái sau edit và việc đếm view khi polling.
6. Chuẩn bị DB PostgreSQL/pgvector riêng, Java 21, AI_MODE=mock; xác nhận môi trường không trỏ DB nhóm.

```bash
git status --short --branch
git fetch origin
git switch -c feat/knowledge-authoring-hybrid origin/main
git log -1 --oneline
```

**Điều kiện qua phase:** nhánh và Jira key rõ ràng; JSON khớp PR #36; các đề xuất ảnh hưởng schema/permission đã được xác nhận. Không cần người dùng duyệt lại yêu cầu đã chốt trong mô tả task.

## Phase 2 · Migration V7 và mapping dữ liệu

**Hoàn tất ngày 09/12/2026** — Tạo V7 và mapping source/category/tags/Markdown/version/views, entity snapshot phiên bản, repository phiên bản và JDBC upsert/aggregate feedback. Thêm 5 test Flyway/schema và 4 test mapping/repository; full Maven verify đạt **BUILD SUCCESS, 177/177 test trong 27 suite, 0 failure/error/skip** trên DB PostgreSQL/pgvector riêng của Phase 1. Fetch lại main vẫn ở `098d5d9`, chưa có migration V7 từ main. Không đổi V1–V6, dependency, DTO/controller, worker hoặc frontend trong phase này.

**Bằng chứng**:

- [x] Fresh V1–V7: có bảng versions/feedback, GIN expression đúng `to_tsvector('simple'::regconfig,content)`, truy vấn keyword tìm được chunk fixture.
- [x] Upgrade V6→V7 có upload/chunk/job/citation: giữ nguyên mọi field cũ, UUID/FK và snapshot; source=UPLOAD, tags=[], current_version/document_version=1, view_count=0, Markdown null. Không tạo version giả cho upload cũ.
- [x] DB giữ UNIQUE(document_id,chunk_index): insert trùng index bị chặn kể cả document_version khác, index tiếp theo được nhận. Chunk đã được AI trích dẫn không thể xóa do FK gốc.
- [x] Kiểm tra PK feedback, unique version, FK user/document, NOT NULL helpful/storage_key/tags, giới hạn 10 MiB, source/content consistency, version ≥1 và view_count ≥0.
- [x] Hibernate validate và round-trip metadata/defaults, TEXT[] Unicode, Markdown, metrics, chunk version/vector 768 chiều; snapshot giữ nội dung cũ sau khi document đổi và repository trả phiên bản mới trước.
- [x] Feedback repository giữ một phiếu/user/bài, true→false→true không cộng dồn, totals/myVote phân biệt từng actor; quyền HTTP và concurrency feedback vẫn thuộc Phase 6.
- [x] Truy vấn DB sau suite xác nhận V1–V7 success, unique gốc còn nguyên và không còn schema `ka_migration_*` của test. Các test dùng schema UUID riêng và chỉ drop schema do chính test tạo, không Flyway clean public.

Lượt kiểm tra trước implementation `KnowledgeMigrationPostgresTest#freshMigrationCreatesAuthoringTablesAndFtsIndex` thất bại đúng vì chưa có migration target 7; log `/tmp/clarune-ka-tools/phase2-before-migration.log`. Lượt verify cuối: `/tmp/clarune-ka-tools/phase2-verify.log`, XML ở `backend/target/surefire-reports/` (gitignore). Command thực tế: source env Phase 1, từ backend chạy `./mvnw --batch-mode --no-transfer-progress verify` bằng Java 21.0.11/Maven 3.10.1, AI_MODE=mock/poll một giờ. Không chạy UI/live/CI hoặc báo PASS cho Phase 3–8. Container test giữ cho phase tiếp theo.

**Tệp tạo:**

- `backend/src/main/resources/db/migration/V7__kb_authoring_and_metrics.sql`.
- `backend/src/main/java/vn/edu/hcmus/helpdesk/knowledge/domain/KnowledgeSourceType.java`.
- `backend/src/main/java/vn/edu/hcmus/helpdesk/knowledge/domain/KnowledgeDocumentVersion.java`.
- `backend/src/main/java/vn/edu/hcmus/helpdesk/knowledge/infrastructure/KnowledgeDocumentVersionRepository.java`.
- `backend/src/main/java/vn/edu/hcmus/helpdesk/knowledge/infrastructure/KnowledgeFeedbackRepository.java` (upsert/aggregate SQL, không bắt buộc thêm entity phức tạp cho feedback).
- `backend/src/test/java/vn/edu/hcmus/helpdesk/knowledge/KnowledgeMigrationPostgresTest.java`.
- `backend/src/test/java/vn/edu/hcmus/helpdesk/knowledge/KnowledgeAuthoringMappingPostgresTest.java`.

**Tệp sửa:** `knowledge/domain/KnowledgeDocument.java`, `KnowledgeChunk.java` và repository tương ứng khi cần.

1. Viết test nâng từ V6 có dữ liệu UPLOAD/chunk/citation sang V7; ghi kết quả chưa đạt trước implementation.
2. Thêm category nullable; tags chọn **TEXT[] NOT NULL DEFAULT '{}'** để ánh xạ string[] và lọc membership. Nếu đổi sang JSONB phải ghi lại trước khi viết SQL.
3. Thêm source_type NOT NULL DEFAULT UPLOAD, markdown_content nullable, current_version mặc định 1, view_count BIGINT mặc định 0. CHECK source_type thuộc UPLOAD/WEB_EDITOR, current_version ≥1, view_count ≥0. Factory tạo entity UPLOAD cũng phải khởi tạo source/version/tags tương ứng, tránh Hibernate ghi giá trị Java 0/null đè default DB.
4. Giữ storage_key NOT NULL/UNIQUE và các constraint metadata V3. UPLOAD vẫn dùng private storage; WEB_EDITOR có UUID kỹ thuật riêng, Markdown trong DB, metadata `.md`/MIME/size/hash hợp lệ và không tạo file giả. Không làm yếu giới hạn upload 10 MiB.
5. Tạo versions: UUID PK, FK document/edited_by, UNIQUE(document_id, version_no), version_no ≥1; lưu title/markdown_content/created_at. Chỉ WEB_EDITOR có phiên bản nội dung web, không tự bịa Markdown lịch sử cho upload cũ.
6. Tạo feedback: FK document/user, helpful NOT NULL, updated_at NOT NULL, PRIMARY KEY(document_id,user_id). Không có nhiều row cho một user/bài, không cascade xóa chunk/citation.
7. Thêm document_version NOT NULL DEFAULT 1, CHECK document_version ≥1; **giữ nguyên UNIQUE(document_id,chunk_index)**. Backfill dữ liệu cũ về version 1, giữ chunk UUID/FK AI. Không thêm unique key ba cột thay thế constraint cũ.
8. Tạo GIN expression index trên `to_tsvector('simple'::regconfig, content)`. Dùng đúng expression/config này trong truy vấn; không tạo index một expression rồi query expression khác.
9. Chạy migration test fresh DB V1–V7 và upgrade V6→V7; Hibernate validate mapping tags/source enum/new columns. Không sửa checksum V1–V6.

```bash
cd backend
AI_MODE=mock KNOWLEDGE_POLL_DELAY_MS=3600000 ./mvnw --batch-mode --no-transfer-progress \
  -Dtest=KnowledgeMigrationPostgresTest test
```

**Expected:** UPLOAD cũ có source_type=UPLOAD/current_version=1/views=0/tags=[]; chunk/citation cũ còn nguyên; duplicate vote/version bị DB chặn. Test dùng DB/schema tạm, không clean/drop DB nhóm.

**Điều kiện qua phase:** migration và mapping đạt trên fresh/upgrade, có bằng chứng constraint/FK/default; chưa cần public search hoạt động.

## Phase 3 · API soạn/sửa bài và lịch sử phiên bản

**Hoàn tất ngày 09/12/2026** — Baseline `9ad52e8` trên `feat/knowledge-authoring-hybrid`. POST/PUT articles trả 202, GET versions trả 200 theo tên JSON của PR #36. Full Maven verify cuối đạt **BUILD SUCCESS, 186/186 test trong 28 suite, 0 failure/error/skip**, gồm **9 test authoring mới**. Main/PR #36 kiểm tra lại vẫn ở `098d5d9`/`deb5a0bc`; không merge nhánh khác, không thay migration V1–V7.

**Kết quả và các lựa chọn triển khai**:

- [x] ADMIN enabled được tạo/sửa; Agent/Customer bị 403, thiếu JWT 401, disabled bị chặn. Validation body bốn field, giới hạn nội dung/tag, null/missing/sai kiểu, alias markdownContent thiếu content đều bị từ chối trước ghi DB. Trim title/category/tags, loại blank/trùng tag; không sửa Markdown nguồn.
- [x] Tạo WEB_EDITOR với UUID storage key kỹ thuật nhưng không có file, snapshot v1 và job PENDING/attempts=0/maxAttempts=3 trong một transaction; không gọi embed trong HTTP. Metadata đã bổ sung category/tags/viewCount ngay ở phase này để đáp ứng response tạo/sửa, sớm hơn phần đọc/filter Phase 5.
- [x] Mỗi lần sửa tăng version và lưu snapshot title/content/editor, hủy hiệu lực lease/job PENDING/RUNNING bằng DOCUMENT_UPDATED, giữ attempts cũ, tạo job mới có budget riêng. Flush hủy job trước insert để tôn trọng unique một active job. Bài thành UPLOADED/unpublished, publishedAt/failureCode hiện hành được xóa, chunk/vote/view cũ giữ nguyên.
- [x] Thêm advisory transaction lock theo document cho update/archive/retry trước khi lấy job locks rồi document lock. Lý do: một SELECT jobs đang chờ có thể bỏ lỡ job mới do request trước vừa insert; khóa lifecycle serialize writer trước snapshot đó. Worker vẫn giữ thứ tự job→document, không thay pipeline worker trong Phase 3.
- [x] Test hai PUT cùng bị chặn sau một advisory lock được giữ trong transaction riêng; quan sát **hai waiter trong pg_locks**, sau release cả hai 202, có version 1/2/3 và đúng một active job. Test edit/archive cạnh tranh giữ tài liệu ARCHIVED/unpublished và không còn active job.
- [x] Fault injection history repository sau **SQL flush thật** chứng minh rollback create/update, gồm nội dung/version và việc hủy lease/job cũ; không chỉ kiểm tra số row khi chưa flush.
- [x] History đúng năm field versionNumber/title/content/createdByName/createdAt, thứ tự mới trước, giữ Markdown/tên người sửa tiếng Việt. Admin đọc cả draft/archive; Agent chỉ READY/published; Customer và history của UPLOAD bị chặn. createdByName dùng scalar projection join users.full_name, không import entity/repository Identity; vẫn chờ owner Identity review phương án đọc tên khi bàn giao.
- [x] Cập nhật chỉ mục API để phân biệt endpoint gốc /articles cũ với namespace mới /api/v1/knowledge/articles. Điều chỉnh một unit test tạo service trực tiếp theo dependency version repository mới; không thay frontend hoặc thêm dependency.

**Lỗi phát hiện và hiệu chỉnh:** Test đầu trước implementation trả 404 thay 202 đúng vì chưa có API. Lượt full verify đầu sau tăng assertion Unicode phát hiện test đọc response bằng getContentAsString mặc định sai encoding; sửa test đọc byte JSON UTF-8, không đổi encoding API. Test đầu vào NUL xác nhận lỗi thật PostgreSQL 22021/byte 0x00 trả 500; thêm Bean Validation chặn NUL trong title/content/category/tags, các trường hợp này cuối cùng trả 400 VALIDATION_FAILED và không tạo dữ liệu.

Command cuối: source env Phase 1, từ backend chạy `./mvnw --offline --batch-mode --no-transfer-progress verify` bằng Java 21.0.11/Maven 3.10.1, DB test riêng, AI_MODE=mock/poll một giờ. Log cuối `/tmp/clarune-ka-tools/phase3-verify.log`; log trước API `phase3-before-api.log`, lần FAIL encoding `phase3-verify-before-utf8-fix.log`, lần FAIL NUL `phase3-nul-before-validation.log`; JUnit XML ở backend/target/surefire-reports (gitignore). Lượt authoring tập trung trước tăng assertion đạt 8/8 tại phase3-authoring.log là lịch sử, số cuối là 9/9 trong full verify.

**Giới hạn bàn giao phase:** Các test tạo READY/published bằng SQL fixture và gọi publish service để kiểm tra quyền history; chưa chứng minh worker xử lý WEB_EDITOR lên READY. Worker DB Markdown/version guard thuộc Phase 4; GET detail content/Customer/views, feedback HTTP và public hybrid còn Phase 5–7. Không chạy UI PR #36/Gemini live/CI trong Phase 3. Giữ container test cho Phase 4; chưa commit/push hoặc xác nhận review thay người phụ trách.

**Tệp tạo:** `knowledge/api/KnowledgeArticleRequest.java`, `KnowledgeVersionDto.java`; `backend/src/test/java/vn/edu/hcmus/helpdesk/knowledge/KnowledgeAuthoringPostgresTest.java`.

**Tệp sửa:** `KnowledgeController.java`, `KnowledgeDocumentDto.java`, `KnowledgeApplicationService.java`, `KnowledgeDocument.java`, `KnowledgeDocumentRepository.java`, `KnowledgeDocumentVersionRepository.java`, chú thích `KnowledgeIngestionJob.java`, constructor mock trong `KnowledgeUploadTest.java` và `reports/04-api-contract.md`.

1. Viết test HTTP/MockMvc với JWT thật cho request đúng bốn field; kiểm tra ADMIN được gọi, AGENT/CUSTOMER 403, thiếu JWT 401, tài khoản disabled bị chặn.
2. Validate title/content/category/tags theo giới hạn đã chốt; trim category/tags, bỏ tag rỗng/trùng theo quy tắc nhất quán. Body null/sai kiểu/thiếu content sẽ thuộc lỗi validation, không sửa request thành markdownContent.
3. POST: một transaction lưu WEB_EDITOR/current_version=1/unpublished, version snapshot 1 và job PENDING. Rollback một phần phải rollback tất cả; không gọi embed trong HTTP.
4. PUT chỉ tác động WEB_EDITOR; không biến UPLOAD thành bài công khai. Khóa jobs trước document theo thứ tự của worker/archive; hủy hiệu lực lease/job cũ trước khi tạo job mới.
5. Mỗi lần lưu thành công tăng current_version, lưu snapshot mới và tạo một job mới cho phiên bản mới. Attempts của một phiên bản vẫn giới hạn 3; không reset attempts khi manual retry cùng job.
6. Serialize hai PUT cạnh tranh bằng khóa document, đảm bảo version_no không trùng và không có hai active jobs. Request không có expectedVersion nên không tuyên bố có optimistic conflict detection; nếu cần phải thống nhất đổi contract.
7. GET versions cho Agent/Admin, sắp versionNumber giảm dần; map version_no→versionNumber, markdown_content→content, edited_by→createdByName. Customer không được xem history, kể cả bài công khai.
8. Chạy test transaction rollback, update sai source_type, history v1/v2 và không lộ trường nội bộ. Ghi rõ create/update đang xếp hàng xử lý; khả năng READY hoàn chỉnh được kiểm ở Phase 4.

```bash
AI_MODE=mock KNOWLEDGE_POLL_DELAY_MS=3600000 ./mvnw --batch-mode --no-transfer-progress \
  -Dtest=KnowledgeAuthoringPostgresTest test
```

**Điều kiện qua phase:** JSON/chức năng ghi/history đúng contract, metadata/version/job nguyên tử, lịch sử không lộ cho Customer.

## Phase 4 · Worker cho WEB_EDITOR, re-index và bảo toàn citation

**Hoàn tất ngày 09/12/2026** — Baseline `dac396b` trên `feat/knowledge-authoring-hybrid`. Bộ kiểm tra tập trung đạt **27/27**; full Maven verify đạt **BUILD SUCCESS, 193/193 test trong 29 suite, 0 failure/error/skip**, gồm 7 test mới (5 ingestion, 2 publication/AI). Không đổi migration V1–V7, dependency hoặc frontend.

**Kết quả kiểm chứng:**

- [x] Worker claim chụp source_type/current_version/Markdown trong transaction ngắn; parse/chunk/embed ngoài transaction. Bài WEB_EDITOR không đọc/tạo file; UPLOAD tiếp tục dùng private file/parser cũ. Bài được xử lý thật từ create/edit lên READY/unpublished, cần Admin công bố lại.
- [x] Complete/fail kiểm tra cả lease và version; test đổi version nhưng giữ lease còn hợp lệ chứng minh mỗi điều kiện được kiểm tra riêng. Test dùng latch giữ W1 đang embed v1, sửa bài rồi W2 hoàn tất v2, giải phóng W1: chỉ v2 được ghi, cả hai worker dùng đúng snapshot nội dung của mình. Completion/failure muộn hoặc lặp không đổi job/document/chunk thắng cuộc.
- [x] Chunk v1 DB index 0/1 giữ nguyên ID/content/page/vector/createdAt sau khi v2 được thêm ở 2/3. Detail page thứ hai size=1 trả chunkIndex=1; search chỉ chunk thứ hai đạt ngưỡng/top-1 vẫn trả index=1. Không đánh lại index sau khi lọc hoặc phân trang.
- [x] Guard phiên bản cũ trả false dù document v2 đã READY/published; guard chunk mới true, tập cũ+mới false. AI thực gọi LLM stub rồi bài được sửa/xử lý/công bố v2 trước save: lưu FAILED/AI_SOURCE_UNAVAILABLE, không tạo citation lỗi thời. Suggestion đã lưu trước sửa vẫn giữ toàn bộ citation DTO/source row và chunk gốc sau re-index/republish/archive.
- [x] Maintenance chỉ bảo vệ storage key của UPLOAD, không coi UUID kỹ thuật WEB_EDITOR là file đang được tham chiếu; giữ file upload cũ và file mới trong grace period, xóa file mồ côi cũ. Markdown DB còn nguyên.
- [x] Điều chỉnh ca rollback cũ: vì append không còn gây duplicate index, chèn section thứ hai có content null để ép lỗi NOT NULL, xác nhận rollback section đầu/READY/COMPLETED và giữ chunk có sẵn. Ràng buộc unique hai cột vẫn được suite migration kiểm tra.

Test trước sửa worker thất bại đúng: bài web còn PROCESSING thay vì READY do worker chỉ đọc file; log `/tmp/clarune-ka-tools/phase4-before-worker.log`. Log focused `/tmp/clarune-ka-tools/phase4-focused.log`, full `/tmp/clarune-ka-tools/phase4-verify.log`, XML ở `backend/target/surefire-reports/` (gitignore). Source env Phase 1, từ backend chạy `./mvnw --offline --batch-mode --no-transfer-progress verify`, Java 21.0.11/Maven 3.10.1, AI_MODE=mock, DB riêng clarune_ka_test, poll một giờ. Đây là kiểm tra của Codex bằng công cụ; chưa phải review thủ công của người phụ trách/owner phía nhận hoặc CI, không chạy Gemini live/UI. Giữ DB cho Phase 5; chưa commit/push.

**Tệp sửa:** `knowledge/infrastructure/KnowledgeIngestionWorker.java`, `KnowledgeChunkRepository.java`, `KnowledgeDocumentRepository.java`, `knowledge/application/KnowledgeApplicationService.java`, `knowledge/domain/KnowledgeChunk.java`. Giữ implementation `KnowledgeStorageMaintenance` hiện có, đổi truy vấn storage key dùng chung để chỉ bảo vệ file UPLOAD thực sự.

**Tệp test:** tạo `knowledge/infrastructure/KnowledgeArticleIngestionPostgresTest.java`, mở rộng `knowledge/infrastructure/KnowledgeWorkerPostgresTest.java` và `knowledge/KnowledgePublicationPostgresTest.java`. Bộ authoring API Phase 3 được chạy lại trong full verify.

1. Test WEB_EDITOR được xử lý từ Markdown trong DB, không gọi FileStoragePort.read. UPLOAD giữ parser/private storage hiện có.
2. Claim transaction lấy source_type/current_version và snapshot Markdown đúng phiên bản vào Claim. Compute parse/chunk/embed vẫn ngoài DB transaction; tránh lazy-loading entity khi compute.
3. Complete/fail phải kiểm tra lease hợp lệ và current_version còn khớp Claim; không cho worker v1 ghi đè hoặc đánh FAILED v2.
4. Lưu chunk với document_version hiện tại và chunk_index bắt đầu từ MAX(chunk_index)+1 của document, tính trong transaction đang giữ khóa document. Giữ UNIQUE(document_id,chunk_index); chunk lịch sử nguyên UUID/content/page/vector, không cập nhật nội dung tại chỗ hoặc xóa cứng chúng.
5. Cập nhật truy vấn nội bộ, countPublishable và detail chunks/chunkCount để chỉ lấy chunk đúng current_version; áp dụng cùng điều kiện cho hybrid/public search khi triển khai Phase 7. Chuẩn hóa JSON chunkIndex về thứ tự 0..n−1 trên toàn bộ chunk hiện hành **trước** filter điểm/top-k/phân trang, tránh index vật lý tăng tiếp làm frontend mở sai trang. Giữ KnowledgeRetriever.search chỉ dành cho staff; UPLOAD vẫn dùng được cho AI nội bộ.
6. Guard nguồn AI giữ shared lock đến transaction lưu suggestion commit. Sau sửa và công bố v2, guard của chunk v1 phải false nhưng lịch sử suggestion v1 vẫn đọc được từ snapshot.
7. Lọc storage key null/WEB_EDITOR khỏi tác vụ đối soát file mồ côi; không để Set chứa null hoặc coi bài web là file bị mất.
8. Test W1 đang embed v1 → Admin lưu v2 → W2 hoàn tất v2 → W1 complete/fail muộn; chỉ v2 thành READY. Test v1 DB index 0,1 và v2 DB 2,3 nhưng detail/search v2 trả index 0,1, pagination đúng; poll/completion lặp không nhân đôi chunk, retry/cancel/archive không hồi sinh dữ liệu cũ.
9. Chạy lại ca upload/PDF scan/lease/retry/rollback hiện có; giữ vector 768 chiều và hai mode mock/live tách kho.

```bash
AI_MODE=mock KNOWLEDGE_POLL_DELAY_MS=3600000 ./mvnw --batch-mode --no-transfer-progress \
  -Dtest=KnowledgeArticleIngestionPostgresTest,KnowledgeWorkerPostgresTest,KnowledgePublicationPostgresTest test
```

**Điều kiện qua phase:** vòng create/edit→job→READY hoạt động, không stale write, FK/snapshot cũ an toàn và các reader chỉ thấy chunk hiện hành.

## Phase 5 · Filter, detail, quyền đọc và lượt xem

**Hoàn tất ngày 09/12/2026** — Baseline `f8e72e3` trên `feat/knowledge-authoring-hybrid`. Tạo **9 test đọc HTTP/PostgreSQL**. Lượt focused ban đầu (8 test mới + upload unit/HTTP) đạt **18/18**; sau bổ sung ca archive cạnh tranh và assertion pagination/null filters, full Maven verify đạt **BUILD SUCCESS, 202/202 test trong 30 suite, 0 failure/error/skip**. Không đổi migration/dependency/frontend hoặc triển khai endpoint feedback/public search.

**Kết quả và lựa chọn triển khai:**

- [x] Ledger vẫn Admin-only, hỗ trợ AND category/tag/status/q trước count/phân trang. Category/tag khớp chính xác sau trim; q tìm title/originalFilename không phân biệt hoa/thường, escape `%`, `_`, `!` thành ký tự thường và bind parameter. Bộ lọc trống được bỏ qua; sai status, quá giới hạn hoặc NUL trả 400. Sort createdAt giảm dần rồi id tăng dần, giữ clamp page/size của ledger cũ. Test hai row cùng createdAt qua page 0/1, trang vượt cuối còn totalElements đúng, không filter/blank filter và không kết quả.
- [x] Detail có content và helpfulCount/notHelpfulCount/myVote ở data, cùng metadata/chunks cũ; không tạo tầng document/votes. WEB_EDITOR trả Markdown gốc tiếng Việt; UPLOAD content=null. Dùng aggregate vote đã có ở Phase 2, counts không bị nhân đôi bởi hai chunk, myVote đúng actor và null khi chưa vote.
- [x] Admin đọc mọi trạng thái; Agent chỉ READY/published; Customer thêm điều kiện WEB_EDITOR. Matrix gồm UPLOADED/PROCESSING/FAILED/READY-unpublished/READY-published/ARCHIVED cho cả hai nguồn, cố tình giữ published=true ở PROCESSING/FAILED để kiểm tra độc lập hai trục. UPLOAD đã công bố vẫn 404 với Customer; ledger/history/semantic search không bị mở quyền theo detail.
- [x] Lấy khóa ghi document ngay từ đầu, kiểm tra quyền rồi gọi recordView trên entity đã khóa; transaction persist counter và response nhất quán, không nâng khóa đọc lên ghi. 12 GET cạnh tranh trả đúng bộ counter 1..12, DB cuối 12, không đổi updatedAt/publishedAt/version. Helper metadata/history và ledger không tăng lượt; GET polling/phân trang hợp lệ vẫn tính một lượt theo quyết định Phase 1.
- [x] JWT thiếu/disabled, UUID không tồn tại, pagination sai hoặc tài liệu không có quyền đều không tăng view. Fault injection flush SQL counter=1 thật rồi gây lỗi đọc chunk: HTTP 500 và DB rollback về 0. Detail chunkPage <0 hoặc chunkSize ngoài 1–100 nay trả 400 thay vì clamp như detail cũ; API contract đã ghi rõ, frontend đang dùng tham số hợp lệ.
- [x] Test archive giữ transaction chưa commit rồi Customer GET: quan sát pg_locks/pg_stat_activity có request chờ document, sau release trả 404 và view=0. Link cũ sau edit, sau xử lý nhưng chưa publish, hoặc sau archive bị chặn; republish chỉ trả nội dung/chunk phiên bản mới.

Lượt test trước sửa thất bại vì JSON detail chưa có content (`phase5-before-read.log`). Log focused `/tmp/clarune-ka-tools/phase5-focused.log`, full `/tmp/clarune-ka-tools/phase5-verify.log`; XML ở backend/target/surefire-reports (gitignore). Source env Phase 1, từ backend chạy `./mvnw --offline --batch-mode --no-transfer-progress verify`, Java 21.0.11/Maven 3.10.1, AI_MODE=mock, poll một giờ, PostgreSQL/pgvector riêng clarune_ka_test. Kết quả do Codex kiểm tra bằng công cụ; chưa thay review thủ công/owner phía nhận, CI hoặc UI PR #36/Gemini live. Giữ DB cho Phase 6; chưa commit/push.

**Tệp sửa:** `KnowledgeController.java`, `KnowledgeApplicationService.java`, `KnowledgeDocumentDetailDto.java`, `KnowledgeDocumentRepository.java`, `KnowledgeDocument.java` và constructor mock trong `KnowledgeUploadTest.java`. Category/tags/viewCount của metadata đã có từ Phase 3; dùng lại repository chunk hiện hành và aggregate vote của Phase 2.

**Tệp tạo/test:** `knowledge/api/KnowledgeVotesDto.java` dùng chung với Phase 6; `backend/src/test/java/vn/edu/hcmus/helpdesk/knowledge/KnowledgeReadPostgresTest.java`.

1. Mở rộng list category/tag/status/q theo điều kiện AND, giữ phân trang/count ổn định. Dùng bind parameters; category/tag rỗng không thành filter ngoài ý muốn; status sai trả validation error.
2. Thêm category/tags/viewCount vào metadata; giữ các field cũ để không phá frontend upload/ledger hiện có. UPLOAD detail trả content=null; WEB_EDITOR trả Markdown hiện hành bằng field content.
3. Tách kiểm tra quyền staff nội bộ và Customer public; Customer phải WEB_EDITOR + READY + published=true, kể cả đoán UUID hoặc theo link tìm kiếm cũ. Upload đã publish vẫn không được Customer đọc.
4. GET detail thành công tăng view_count trong cùng transaction kiểm tra quyền/trạng thái. Dùng SQL nguyên tử `view_count=view_count+1`/RETURNING hoặc tăng trên entity sau khi khóa document FOR UPDATE ngay từ đầu; không để hai reader cùng FOR SHARE rồi nâng lên khóa ghi gây deadlock. Không dùng read→set(count+1) thiếu khóa gây mất lượt khi đồng thời; helper đọc metadata nội bộ không tự tăng view.
5. Request bị 401/403/404 hoặc validation lỗi không tăng view; thao tác view không làm đổi updatedAt nội dung và thứ tự bài mới nhất. Đảm bảo entity cache/DTO trả counter sau update.
6. Trả helpfulCount/notHelpfulCount/myVote đúng actor; trước khi có vote dùng 0/0/null. Không lấy myVote của user khác; aggregate tránh nhân đôi counts khi JOIN nhiều chunk/tag/version.
7. Test nhiều GET cạnh tranh có số tăng đúng; Customer UPLOAD/draft/PROCESSING/FAILED/ARCHIVED bị chặn, lịch sử vẫn staff-only; Admin/Agent giữ hành vi cũ đã chốt.

```bash
AI_MODE=mock KNOWLEDGE_POLL_DELAY_MS=3600000 ./mvnw --batch-mode --no-transfer-progress \
  -Dtest=KnowledgeReadPostgresTest,KnowledgeUploadTest,KnowledgeHttpPostgresTest test
```

**Điều kiện qua phase:** filter/DTO đúng JSON, không lộ nội bộ qua detail và view_count không mất lượt hoặc bị tăng bởi request trái quyền.

## Phase 6 · Feedback chống spam và đổi vote

**Hoàn tất ngày 09/12/2026** — Baseline `530ba7a` trên `feat/knowledge-authoring-hybrid`. Endpoint POST feedback trả **200** và đúng ba field của KnowledgeVotesDto; thêm **10 test HTTP/PostgreSQL**. Focused feedback/detail đạt **19/19**; full Maven verify đạt **BUILD SUCCESS, 212/212 test trong 31 suite, 0 failure/error/skip**. Dùng lại upsert/PK và aggregate Phase 2, DTO Phase 5; không đổi migration/dependency/frontend.

**Kết quả kiểm chứng:**

- [x] Helpful bắt buộc, chỉ boolean JSON true/false; missing/null/sai cấu trúc/sai kiểu/sai Content-Type bị từ chối. Lượt negative sau khi thêm route nhưng chưa có parser nghiêm ngặt cho thấy Jackson nhận chuỗi "true" và trả 200; bổ sung deserializer riêng cho helpful, không thay cấu hình coercion toàn ứng dụng.
- [x] user_id lấy từ JWT/principal; body/header giả userId không đổi chủ thể. True lặp giữ một row; true→false→true thay phiếu, totals không cộng dồn và updatedAt của phiếu được cập nhật. Bốn tài khoản có bốn phiếu độc lập, hai tài liệu có totals riêng; response chỉ helpfulCount/notHelpfulCount/myVote, detail đọc lại đúng lựa chọn của actor.
- [x] Customer chỉ WEB_EDITOR/READY/published; staff được vote cả UPLOAD nội bộ nhưng vẫn phải READY/published, kể cả Admin. Matrix hai nguồn/sáu trạng thái có PROCESSING/FAILED published=true kiểm tra độc lập hai trục. Thiếu JWT 401, disabled 403, UUID không tồn tại/tài liệu không khả dụng 404; request bị từ chối giữ nguyên cả phiếu có sẵn lẫn metadata.
- [x] Transaction lấy khóa ghi document rồi xét quyền, upsert và aggregate; không đọc/tăng view, sửa version/updatedAt nội dung hoặc gọi AI. Dùng chung helper mapping aggregate cho detail/feedback. 12 request true/false của cùng user giữ một row và mỗi response phản ánh lựa chọn vừa gửi; 16 request của bốn user giữ bốn row, DB cuối 2 helpful/2 notHelpful. Các request được serialize dưới khóa tài liệu; totals không được cam kết bất biến sau các transaction tiếp theo.
- [x] Fault injection sau SQL upsert thật, trước aggregate: test thấy row false trong transaction rồi lỗi 500; insert mới rollback về 0 row, update phiếu true rollback nguyên helpful/timestamp ban đầu. Toàn bộ document snapshot không đổi, gồm view_count.
- [x] Archive hoặc edit giữ khóa chưa commit, vote phải chờ (quan sát pg_locks/pg_stat_activity), sau commit trả 404 và giữ nguyên phiếu cũ. Chiều ngược lại, vote đã giữ khóa có thể commit 200 trước archive; archive chờ và giữ feedback đã lưu. Không có khoảng giữa kiểm tra quyền và write để lifecycle chen vào.

Lượt red đầu chưa có route trả 404 thay 200: `/tmp/clarune-ka-tools/phase6-before-feedback.log`. Negative coercion trả 200 thay 400: `phase6-before-strict-boolean.log`. Log focused `/tmp/clarune-ka-tools/phase6-focused.log`, full `/tmp/clarune-ka-tools/phase6-verify.log`; XML ở backend/target/surefire-reports (gitignore). Source env Phase 1, từ backend chạy `./mvnw --offline --batch-mode --no-transfer-progress verify`, Java 21.0.11/Maven 3.10.1, AI_MODE=mock, poll một giờ, PostgreSQL/pgvector riêng clarune_ka_test. Đây là kiểm tra bằng công cụ của Codex, chưa thay review thủ công/owner phía nhận, UI/Gemini live hoặc CI. Giữ DB cho Phase 7; chưa commit/push.

**Tệp tạo:** `knowledge/api/KnowledgeFeedbackRequest.java` với Boolean bắt buộc và parser không ép chuỗi/số thành boolean.

**Tệp sửa:** `KnowledgeController.java`, `KnowledgeApplicationService.java`; dùng lại `KnowledgeFeedbackRepository.java`/`KnowledgeVotesDto.java` đã có. Mapping aggregate được dùng chung cho response detail và feedback.

**Tệp test:** `backend/src/test/java/vn/edu/hcmus/helpdesk/knowledge/KnowledgeFeedbackPostgresTest.java`.

1. Request `{ helpful: true|false }` phải có field và đúng boolean; dùng Boolean + validation để thiếu field không biến thành phiếu false mặc định.
2. Lấy user_id từ JWT/principal, không nhận userId từ body hoặc header tự khai. Kiểm tra visibility của tài liệu trước khi insert/update.
3. Upsert bằng PK `(document_id,user_id)` trong transaction; khóa tài liệu phù hợp để archive/edit không lọt giữa kiểm tra quyền và ghi phiếu.

```sql
INSERT INTO knowledge_document_feedback(document_id, user_id, helpful, updated_at)
VALUES (:documentId, :actorId, :helpful, CURRENT_TIMESTAMP)
ON CONFLICT (document_id, user_id)
DO UPDATE SET helpful = EXCLUDED.helpful, updated_at = EXCLUDED.updated_at;
```

4. Aggregate counts trực tiếp từ feedback sau write; không increment tổng phiếu mỗi POST. Trả 200 KnowledgeVotesDto với myVote của actor hiện tại.
5. Test cùng người true nhiều lần vẫn một row; true→false làm giảm helpful/tăng notHelpful; đổi lại đúng; hai người có hai phiếu độc lập.
6. Test nhiều request đồng thời cùng user vẫn một row; totals khớp các row đã commit. Không cam kết mọi response giữ nguyên totals sau khi transaction khác tiếp tục vote.
7. Customer không vote UPLOAD, unpublished, archived; user disabled/thiếu JWT bị chặn. Request bị từ chối không thêm/sửa feedback hoặc view_count.

```bash
AI_MODE=mock KNOWLEDGE_POLL_DELAY_MS=3600000 ./mvnw --batch-mode --no-transfer-progress \
  -Dtest=KnowledgeFeedbackPostgresTest,KnowledgeReadPostgresTest test
```

**Điều kiện qua phase:** chống spam được DB bảo đảm, thay vote không cộng dồn và JSON totals/myVote khớp PR #36.

## Phase 7 · Public Hybrid Search và danh sách bài mới

**Hoàn tất ngày 09/12/2026** — Baseline `f2f3cc3` trên `feat/knowledge-authoring-hybrid`. GET public-search trả đúng PublicArticleDto, giới hạn public và công thức đã chốt. Thêm **9 test HTTP/PostgreSQL**; focused public/publication đạt **20/20**, full Maven verify đạt **BUILD SUCCESS, 221/221 test trong 32 suite, 0 failure/error/skip**. Không đổi migration/index/dependency/frontend hoặc port KnowledgeRetriever.

**Kết quả kiểm chứng và lựa chọn triển khai:**

- [x] q thiếu/rỗng/whitespace lấy bài WEB_EDITOR/READY/published theo updatedAt giảm dần, documentId tăng dần; không embed/tăng view/đổi timestamp. Test timestamp trùng có tie-break ổn định, UPLOAD/unpublished mới hơn vẫn bị loại trước limit, không có bài thì data=[]. Excerpt từ chunk đầu phiên bản hiện hành; trường hợp chưa có chunk trả chuỗi rỗng, không lấy chunk lịch sử.
- [x] q có nội dung được trim, embed một lần ngoài DB transaction; query ngắn qua NamedParameterJdbcTemplate với q/vector/user/limit bind. Vector kiểm tra chung với search nội bộ: model, dimension=768, length, finite, nonzero. Public limit 1–20/default 10, q tối đa 4000 và không NUL; validation/auth trước provider.
- [x] Score đúng 0.7 vector clamp + 0.3 ts_rank_cd(simple/websearch, normalization=32), chỉ nhận >0, không áp ngưỡng nội bộ 0.72. Dataset kiểm soát cho thứ hạng phân biệt công thức này với vector-only, keyword-only, 0.5/0.5 và 0.8/0.2. Vector thấp 0.2 vẫn có kết quả; vector -1 có keyword vẫn tìm được nhờ clamp 0, còn không có keyword thì bị loại. Không dùng semantic của mock hash làm oracle hoặc coi đó là chất lượng RAG thực tế.
- [x] Lọc nguồn/trạng thái/công bố và current_version trước ranking; chọn chunk tốt nhất mỗi document trước LIMIT. Một bài hai chunk điểm cao không chiếm mất bài thứ hai. Hòa điểm chọn chunk_index/id của cùng phiên bản; JSON public không trả chunkIndex. Excerpt tối đa 500 ký tự Unicode, emoji không bị cắt nửa, không tạo HTML highlight.
- [x] Public DTO đúng 10 field, tags Unicode array, viewCount/updatedAt và counts/myVote đúng từng actor, null nếu chưa vote; không lộ id thay documentId, chunk/vector/storage/metadata nội bộ. Votes aggregate một SQL sau top-k, không N+1 hoặc nhân theo số chunk; SQL array được copy và free. Chỉ đọc projection metadata/chunk, không tải toàn bộ Markdown bài vào entity.
- [x] Public search loại UPLOAD điểm cao hơn và UPLOADED/PROCESSING/FAILED published=true, READY-unpublished, ARCHIVED. Internal search của staff vẫn tìm UPLOAD, Customer /search vẫn 403. Sửa/re-index/công bố lại chỉ tìm chunk v2; chunk v1 còn nguyên, archive làm cả query/nhánh mới nhất rỗng. FTS simple giữ dấu tiếng Việt, cú pháp phrase/websearch và chuỗi giống SQL injection được xử lý như dữ liệu bind.
- [x] Missing/disabled JWT và invalid limit/q không gọi provider. Null/model rỗng/dimension sai/vector sai độ dài/zero/NaN/Infinity trả 502; quota/provider/timeout giữ 429/502/504, không fallback keyword-only khi q có nội dung. Q rỗng vẫn dùng được khi provider bị stub lỗi.

Lượt red trước route trả 404 thay 200: `/tmp/clarune-ka-tools/phase7-before-search.log`. Log focused `/tmp/clarune-ka-tools/phase7-focused.log`, full `/tmp/clarune-ka-tools/phase7-verify.log`; XML ở backend/target/surefire-reports (gitignore). Source env Phase 1, từ backend chạy `./mvnw --offline --batch-mode --no-transfer-progress verify`, Java 21.0.11/Maven 3.10.1, AI_MODE=mock, poll một giờ, PostgreSQL/pgvector riêng clarune_ka_test. Đây là kiểm tra bằng công cụ của Codex, chưa thay review owner phía nhận, UI/Gemini live/CI hoặc benchmark quy mô lớn; không khẳng định planner luôn dùng GIN khi xếp hạng toàn corpus. Giữ DB cho Phase 8; chưa commit/push.

**Tệp tạo:** `knowledge/api/PublicArticleDto.java`, `knowledge/infrastructure/KnowledgePublicSearchRepository.java` (JDBC read projection một SQL/request, không tải toàn bộ Markdown hoặc metadata nội bộ).

**Tệp sửa:** `KnowledgeController.java`, `KnowledgeApplicationService.java`, constructor mock trong `KnowledgeUploadTest.java`. Dùng chung helper embed/validate với semantic search nội bộ; giữ nguyên query KnowledgeChunkRepository.

**Tệp test:** `backend/src/test/java/vn/edu/hcmus/helpdesk/knowledge/KnowledgePublicSearchPostgresTest.java`.

1. Validate actor enabled, q và limit trước gọi provider. Đề xuất limit 1–20 để tương thích QaView đang gọi 20; q tối đa 4000 ký tự, q thiếu/rỗng/whitespace dùng nhánh bài mới.
2. q rỗng: query WEB_EDITOR/READY/published, ORDER BY updated_at DESC/id ổn định; không embed, không tăng view_count.
3. q có nội dung: gọi EmbeddingProvider một lần ngoài transaction, kiểm tra vector hữu hạn/khác zero/đúng 768 chiều; query DB trong transaction ngắn.
4. Tính điểm trên chunk hiện hành. Đề xuất chuẩn hóa:

```text
vectorScore  = clamp(1 - cosine_distance, 0, 1)
keywordScore = ts_rank_cd(to_tsvector('simple', content),
                          websearch_to_tsquery('simple', q), 32)
hybridScore  = 0.7 * vectorScore + 0.3 * keywordScore
```

5. Dùng đúng FTS expression được GIN index; parameterize q/vector. Không nội suy chuỗi vào SQL hoặc trả HTML highlight chưa được xử lý an toàn trong excerpt.
6. Lọc source_type=WEB_EDITOR/status=READY/published=true và document_version=current_version **trước ranking/top-k**. Chọn chunk tốt nhất mỗi document trước LIMIT để một bài nhiều chunk không chiếm hết kết quả; hòa điểm dùng chunk_index/id của cùng phiên bản. Public DTO không trả chunkIndex; quy tắc JSON ordinal của search/detail nội bộ vẫn giữ nguyên.
7. Trả đầy đủ PublicArticleDto; documentId không đổi thành id, excerpt từ nội dung hiện hành, tags array, counts/myVote đúng actor. Không lộ versions, storageKey, vector hoặc chunk cũ.
8. Test vector kiểm soát được và keyword khác nhau để chứng minh tỷ trọng 0.7/0.3; không dùng chất lượng semantic của mock hash làm oracle.
9. Test UPLOAD có điểm cao hơn vẫn bị loại; draft/archive/not-READY bị loại trước LIMIT; một bài nhiều chunk chỉ một kết quả; q rỗng không embed; lỗi provider/limit/q dài có envelope đã chốt.
10. Chạy regression KnowledgeRetriever nội bộ để bảo đảm endpoint public không làm Customer được gọi `/search` hoặc làm UPLOAD mất khỏi kho staff/AI.

```bash
AI_MODE=mock KNOWLEDGE_POLL_DELAY_MS=3600000 ./mvnw --batch-mode --no-transfer-progress \
  -Dtest=KnowledgePublicSearchPostgresTest,KnowledgePublicationPostgresTest test
```

**Điều kiện qua phase:** public search đúng công thức/visibility, không trùng bài hoặc lộ upload, xử lý được q rỗng và trả đúng contract.

## Phase 8 · Tích hợp PR #36, regression và bàn giao

**Kiểm tra cục bộ hoàn tất ngày 09/12/2026** — Baseline `037c9d5`. Fetch lại origin/main vẫn `098d5d9`, PR #36 vẫn `deb5a0bc`; chưa merge PR #36 hoặc thay migration V1–V7. Dùng detached checkout kết hợp frontend PR #36 với backend task để kiểm tra; không đưa toàn bộ frontend/ticket/identity của PR đó vào nhánh backend.

- [x] Full Maven verify cuối chạy tuần tự: **BUILD SUCCESS, 221/221 test, 32 suite, 0 failure/error/skip**; 5 test migration đạt fresh V1–V7, upgrade V6→V7, default/constraint/index và bảo toàn upload/chunk/job/citation. SQL kiểm lại V1–V7 success, vector 0.8.7, unique hai cột nguyên trạng và không còn schema migration test.
- [x] Frontend kết hợp build và **78/78 fixture PASS** sau sửa hai trục; frontend nhánh hiện tại build và **14/14 fixture PASS**, không skip/flaky/failure. Node cục bộ 24.14.1 khác Node 22 khai báo CI, chưa coi là CI PASS.
- [x] **3/3 smoke UI/API thật PASS**: Admin soạn → worker READY → publish → Customer Hỏi đáp/đọc/đổi vote → sửa/publish v2 → history staff → archive; kèm hai smoke upload/corpus/Agent. Test có JWT/login/request thật, không mock route; kiểm Customer UPLOAD/vote 404, history 403, edit/archive chặn nguồn cũ và public empty.
- [x] JSON create/update/detail/history/vote/public-search đúng field PR #36. Lưu JSON và 5 ảnh từ smoke vào `docs/testing/assets/scrum69/`; kiểm không chứa credentials/token. Scope UI mới chưa có trên frontend main, smoke authoring phải dùng bản kết hợp.
- [x] Sửa lỗi UI tìm thấy: ARCHIVED hiển thị **Lưu trữ** ở Xử lý và **Chưa công bố** ở Công bố, thay map “Sẵn sàng”/badge archive sai trục. Negative fixture xác nhận lỗi trước sửa. Cập nhật fixture/smoke selectors cho màn Agent của PR #36 và bỏ qua các real-api test trong suite fixture mặc định.
- [x] Ghi cả kết quả thất bại: lượt Maven chạy cùng build/UI có một assertion deadline AI khoảng 424 ms so với <400 ms; không đổi code/assertion AI, full verify tuần tự sau đó đạt. Lượt smoke đầu dùng selector “Sửa bài viết” sai nhãn “Sửa bài”; sửa test rồi 3/3 đạt. Môi trường tạm bị dọn giữa phiên, tạo lại DB/checkout riêng cho verify/fixture cuối; JSON/ảnh smoke đã được giữ trong repo.
- [x] [Hồ sơ bàn giao](../testing/2026-12-09-knowledge-authoring-hybrid-results.md) có ma trận KA-01..12, command/baseline/mode/model/dimension, JSON/ảnh và NOT RUN. Tab history của UPLOAD ở PR #36 xuất hiện sai khi nhận metadata V7: negative fixture chứng minh lỗi. Bàn giao patch chỉ cho phép tab khi content khác null, kèm regression; patch áp dụng sạch lên head PR #36, build và **34/34 test Knowledge/version diff/QA PASS** trên bản kết hợp có hai fix. Không đổi quyền API hoặc nhập toàn bộ component mới vào nhánh backend. Ba smoke thật chạy trước patch history; việc ẩn tab được kiểm bằng fixture riêng.
- [ ] Owner frontend hợp nhất PR #36/status helper và patch history UPLOAD đã kiểm; owner AI/Identity nhận contract và reviewer kiểm tra. CI, Gemini live/đánh giá RAG/benchmark lớn chưa chạy. Chưa commit/push hoặc đóng Jira.

Chi tiết bằng chứng và giới hạn nằm trong hồ sơ bàn giao; các bước dưới được giữ làm hướng dẫn tái kiểm. Log tạm không phải artifact lâu dài; summary JSON và ảnh trong repo mới là bằng chứng lưu cùng thay đổi.

**Tệp cập nhật:** `reports/04-api-contract.md`, `ai-usage/mvp-template3/lam.md`, kế hoạch này; tạo `docs/testing/2026-12-09-knowledge-authoring-hybrid-results.md` khi có kết quả thật.

**Tệp đối chiếu ở PR #36:** `frontend/src/types/api.ts`, `frontend/src/services/knowledgeApi.ts`, `frontend/src/features/knowledge/KnowledgeArticleEditor.tsx`, `KnowledgeDocumentDetail.tsx`, `frontend/src/features/qa/QaView.tsx`, `frontend/src/features/customer/CustomerPortal.tsx`.

1. Đồng bộ frontend theo kế hoạch merge của owner PR #36. Nếu PR vẫn chưa merge, dùng bản kết hợp tạm/worktree để kiểm tra contract và UI; không mang toàn bộ thay đổi frontend/ticket/identity vào PR backend ngoài ý muốn.
2. Đối chiếu JSON thật create/update/detail/version/vote/public-search với TypeScript. Wrapper feedback phải nhận totals; client list PR #36 hiện mới gửi category/tag, nên status/q được kiểm bằng HTTP và phối hợp owner nếu cần UI gửi thêm.
3. Chạy full Maven verify trên DB riêng có pgvector và AI_MODE=mock. Không lấy số test 136/149 lịch sử làm expected; ghi số chạy thực tế, 0 integration skip.
4. Kiểm tra fresh DB V1–V7 và upgrade V6→V7 đã có dữ liệu; dữ liệu UPLOAD và snapshot AI cũ phải còn. Nếu main đã có V8 của task khác, kiểm tra thứ tự V7/V8 theo quy trình migration nhóm đã chốt.
5. Frontend build và test liên quan trên bản có PR #36; smoke backend thật qua UI: Admin soạn → READY → publish → Customer Hỏi đáp/đọc/vote → Admin sửa/publish v2 → history staff → archive.
6. Xác nhận Customer không đọc UPLOAD/history hoặc bài vừa archive, ngay cả dùng URL/API trực tiếp; không chỉ dựa vào nút bị ẩn.
7. Lưu expected/actual cho ma trận dưới, command/fixture/baseline/model/mode/dimension và phần NOT RUN. Live Gemini, chất lượng tiếng Việt hoặc coverage chưa đo phải ghi đúng, không suy PASS từ mock/build.
8. Cập nhật AI log từng phiên, tách phần AI hỗ trợ với phần owner/reviewer thực sự kiểm tra. Chưa có reviewer xác nhận thì không tự tick Done Jira.
9. Dọn đúng DB/storage test, giữ artifact/log cần thiết; người phụ trách commit theo phase, push/PR, chờ CI/review và owner frontend/AI nhận contract.

```bash
cd backend
AI_MODE=mock KNOWLEDGE_POLL_DELAY_MS=3600000 ./mvnw --batch-mode --no-transfer-progress verify
cd ../frontend
npm ci
npm run build
npm run test:knowledge
```

Các command PostgreSQL ở mọi phase đều cần DB_URL/DB_USERNAME/DB_PASSWORD/JWT_SECRET của **DB test riêng**. `spring-boot:run` có thể nạp .env qua main; test Spring không nhất thiết dùng cùng cơ chế. Không chạy integration trên DB Supabase dùng chung hoặc đặt AI_MODE=live trên kho vector mock.

**Điều kiện qua phase:** test đầy đủ không skip DB, JSON/UI khớp PR #36, có bằng chứng fresh/upgrade/security/concurrency, báo cáo và AI log sẵn sàng để review; CI/review chưa chạy thì giữ NOT RUN/pending.

## Ma trận nghiệm thu tối thiểu

Đây là mã theo dõi kế hoạch, không thay hoặc đánh số lại TC chính thức trong SRS.

| ID | Kịch bản | Kết quả cần chứng minh |
| --- | --- | --- |
| KA-01 | Fresh và upgrade V6→V7 | Default/constraint/index đúng; upload/chunk/citation cũ nguyên vẹn |
| KA-02 | Admin tạo article | Request content; document/version/job nguyên tử, chưa published, không embed trong HTTP |
| KA-03 | Sửa và history | Version tăng đúng, Agent/Admin đọc history đúng JSON, Customer bị chặn |
| KA-04 | Worker phiên bản cũ | Lease/version cũ không complete/fail v2; không chunk trùng hoặc FK lỗi |
| KA-05 | Citation v1 sau publish v2 | Snapshot cũ còn nguyên; guard/search/detail hiện hành không lấy chunk v1 |
| KA-06 | Filter và metadata | AND category/tag/status/q, pagination/count đúng; DTO không lộ storage/vector |
| KA-07 | Customer visibility | Chỉ WEB_EDITOR READY/published, không UPLOAD/draft/archive/history |
| KA-08 | View đồng thời | Mỗi GET hợp lệ +1, không mất lượt; reject/search/feedback không tăng view hoặc đổi updatedAt nội dung |
| KA-09 | Feedback lặp/đổi/đồng thời | Một row/user/bài; true↔false đúng totals, myVote đúng actor |
| KA-10 | Hybrid ranking/top-k | 0.7/0.3, lọc trước LIMIT, lấy một kết quả/bài và đúng phiên bản |
| KA-11 | Public q rỗng/lỗi | Bài mới nhất, không embed; limit/q/provider error theo contract |
| KA-12 | Regression/tích hợp | Upload/lease/retry/archive/AI cũ đạt; UI PR #36 dùng được JSON backend thật |

## Checklist theo dõi

- [x] Lập kế hoạch, đọc baseline V6 và head PR #36; chưa triển khai code.
- [x] Phase 1: baseline/nhánh/SCRUM-69/contract, phương án giữ unique và môi trường test riêng.
- [x] Phase 2: V7/mapping, 9 test mới; fresh/upgrade/constraint và full verify 177 test PASS.
- [x] Phase 3: create/update/history, 9 test mới, full verify 186 test PASS.
- [x] Phase 4: worker WEB_EDITOR, re-index/version guard/citation cũ, 7 test mới; full verify 193 test PASS.
- [x] Phase 5: filter/detail/permission/view count, 9 test mới; full verify 202 test PASS.
- [x] Phase 6: feedback upsert, totals/myVote/concurrency, 10 test mới; full verify 212 test PASS.
- [x] Phase 7: public hybrid search/q rỗng/DTO/visibility, 9 test mới; full verify 221 test PASS.
- [x] Phase 8: backend 221/221, frontend 78/78 + 14/14, real UI 3/3, patch history UPLOAD + 34/34 fixture và hồ sơ bàn giao; CI/review/merge frontend/patch còn pending.

## Chia commit dự kiến

Mỗi commit thêm hậu tố **SCRUM-69** đã được người phụ trách xác nhận ở Phase 1; chưa tự tạo commit hoặc push.

| Phase | Chủ đề commit |
| --- | --- |
| 1 | `docs(plan): define Knowledge authoring and hybrid search phases SCRUM-69` |
| 2 | `feat(knowledge): add V7 authoring versions feedback and search index` |
| 3 | `feat(knowledge): implement article authoring and version history` |
| 4 | `feat(knowledge): ingest article versions and preserve citations` |
| 5 | `feat(knowledge): add document filters public visibility and views` |
| 6 | `feat(knowledge): upsert per-user article feedback` |
| 7 | `feat(knowledge): implement public hybrid article search` |
| 8 | `test(knowledge): verify authoring public search and access controls` / `docs(knowledge): record authoring acceptance results` |

Chỉ tạo commit khi có thay đổi tương ứng và kiểm tra phù hợp đã chạy; không tự xác nhận thay reviewer, merge hoặc gửi thông báo bên ngoài.
