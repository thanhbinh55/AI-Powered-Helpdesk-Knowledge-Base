# SCRUM-37 · Nghiệm thu cục bộ và bàn giao Knowledge

Phiên ngày 06–07/12/2026 (UTC+7), nhánh `feat/knowledge-scrum37`. Owner triển khai: Nguyễn Đức Lãm. Reviewer theo quy trình nhóm: Bình; owner nhận KnowledgeRetriever/nguồn AI: Quý Phúc. Tài liệu ghi kết quả do trợ lý chạy, chưa thay cho xác nhận của reviewer hoặc người nhận contract.

Nguồn: [kế hoạch sáu phase](../plans/2026-12-06-scrum-37-knowledge-base.md), [SRS 14.2](../../reports/SRS-master.md), [Template 2](../../reports/template2/report/report.md), [nhật ký AI](../../ai-usage/mvp-template3/lam.md). Khi khác cách hiển thị archive, dùng bản Word Template 2 đã được người phụ trách xác nhận: **Sẵn sàng / ĐÃ LƯU TRỮ** trên K04, dữ liệu vẫn `ARCHIVED/false/archivedAt`.

## Kết quả chạy

Kết quả tự động cục bộ; mục NOT RUN chưa được xác nhận. Không quy đổi số test tự động thành số TC trong SRS hoặc thành xác nhận nghiệm thu nhóm.

| Kiểm tra | Expected | Actual |
| --- | --- | --- |
| Maven verify, PostgreSQL 16/pgvector thật, Java 21 | Mọi test đạt, không bỏ qua integration test | PASS · 128/128, 0 failure/error/skip; 46 test thuộc gói Knowledge, gồm adapter SCRUM-51 |
| `npm ci` và `npm run build` | Lockfile hợp lệ, TypeScript/Vite thành công | PASS |
| Playwright HTTP fixture | 12 ca UI đạt | PASS · 12/12 |
| Playwright API thật, DB mới | Admin/Agent, upload 202, READY, publish/search/detail/archive; corpus MD đầy đủ | PASS · 2/2, không giả HTTP; sau archive giữ tổng 4 chunk/2 tài liệu, vector 768 chiều |
| Corpus SCRUM-51 | Manifest và 20 tài liệu hợp lệ | PASS · 20 tài liệu, 4/4 test crawler |
| Gemini live và chất lượng ngữ nghĩa | Key hợp lệ, DB/vector live riêng, bộ đánh giá SCRUM-54 | NOT RUN · Chưa có GEMINI_API_KEY/bộ đánh giá live |
| GitHub Actions và review nhận contract | PR/checks thực tế, reviewer ghi đã kiểm tra | NOT RUN · Chưa commit/push/PR trong phiên này |

Mode kiểm thử: **mock embedding**, model `mock-gemini-embedding-2-768d`, dimension **768**; test cô lập có provider/LLM stub khi kiểm tra lỗi và tranh chấp. Kiểm thử mock xác nhận luồng, SQL và contract; không xác nhận chất lượng tìm kiếm ngữ nghĩa. Coverage phần trăm chưa đo.

Phiên này dùng DB `clarune_test` cho integration test và `clarune_ui_smoke` mới cho JAR/browser, cùng container `pgvector/pgvector:pg16` tạm. DB mới chạy đủ V1–V5; verify tiếp trên schema V5 thành công, không có migration/checksum mới cần upgrade. Nhật ký cục bộ: `/tmp/clarune-s37-tools/phase6-verify.log`, `phase6-http.log`, `phase6-playwright.log`, `phase6-real-api.log`, `phase6-build.log`, `phase6-npm.log`. Bằng chứng tự chạy nằm trong `backend/target/surefire-reports/` và `frontend/test-results/`; các thư mục build/test đều được gitignore, không phải link CI đã công bố. Tất cả có thể tái tạo bằng source test và lệnh bên dưới. Bốn ca HTTP mới đã chạy thành công trong lần full verify cuối; lỗi trong lần thử trước không được tính thành kết quả PASS.

## Truy vết TC-KB-01..07

Mã TC giữ nguyên nghĩa trong SRS. **Actual cục bộ: PASS cho cả bảy dòng** trong lần Maven verify 128 test, không skip. Các phương thức dưới đây là bằng chứng triển khai, không đổi số test JUnit thành số test case SRS.

Cập nhật SCRUM-47 ngày 07/12/2026: TC-KB-02 đổi expected lỗi định dạng từ 400 sang 415 theo xác nhận của người phụ trách; 413 giữ nguyên. Hai suite upload unit/HTTP được chạy lại đạt 8/8, và một ca UI nhận lỗi 415 đạt 1/1. Chi tiết ở [nhật ký SCRUM-47](../../ai-usage/mvp-template3/lam.md). Đây là kiểm thử tập trung cho thay đổi mới; số 128 phía trên vẫn là kết quả lịch sử SCRUM-37.

| TC / FR | Kịch bản và actual đã xác nhận | Test làm bằng chứng |
| --- | --- | --- |
| TC-KB-01 / FR-KB-01..04 | PDF có chữ qua HTTP trả 202/PENDING, chưa embed; worker READY/unpublished, chunk 768 chiều, giữ trang 2 | `KnowledgeHttpPostgresTest.pdfTxtAndMarkdownReachReadyThroughHttpAndWorkerWithoutPublishing` |
| TC-KB-02 / FR-KB-02 | File giả PDF trả 415 UNSUPPORTED_FILE_TYPE theo cập nhật SCRUM-47; 10 MiB + 1 byte trả 413 FILE_TOO_LARGE, không file/document mồ côi; đúng 10 MiB được tiếp nhận | `KnowledgeHttpPostgresTest.actualMultipartRejectsSpoofedAndOversizedFilesAndAcceptsTheExactLimit`; `KnowledgeUploadTest.detectsContentAndRejectsSpoofedOrOversizedFiles` |
| TC-KB-03 / FR-KB-03,05,06 | PDF chỉ có ảnh trả 202, worker FAILED/UNSUPPORTED_SCANNED_PDF, không embed/chunk/publish | `KnowledgeHttpPostgresTest.imageOnlyPdfIsAcceptedThenFailsWithAnExplicitCodeWithoutEmbedding` |
| TC-KB-04 / FR-KB-05 | Tối đa 3 attempts kể cả lần đầu; không chunk dở dang; retry cùng job giữ attempts, cạnh tranh chỉ một lần được xếp lại | `KnowledgeWorkerPostgresTest.transientFailureRetriesThreeTimesAndKeepsNoPartialChunks`; `KnowledgePublicationPostgresTest.retriesSameJobOnlyOnceAndPreservesItsBudget` |
| TC-KB-05 / FR-KB-06..08 | Lọc quyền/READY/published/ngưỡng trước top-k; archive cập nhật đủ ba trường, search rỗng, chunk còn | `KnowledgePublicationPostgresTest.searchFiltersBeforeTopKAndEmbedsEachQueryOnlyOnce`; Playwright `real-api.spec.ts` |
| TC-KB-06 / FR-KB-05 | Hết lease được nhận lại bằng token mới; completion/failure cũ bị từ chối; duplicate completion không nhân đôi; crash lần 3 chuyển FAILED; SKIP LOCKED chọn job khác | `KnowledgeWorkerPostgresTest.expiredLeaseRejectsOldCompletionAndRecoversFinalCrash`; `skipLockedDoesNotBlockOrAcquireTheSameJob` |
| TC-KB-07 / FR-KB-01..05,07,09 | TXT/MD được xử lý, pageNumber=null; nguồn private, path/symlink bị từ chối, không có route public/download nhị phân; retry không nhân đôi job | `KnowledgeHttpPostgresTest.pdfTxtAndMarkdownReachReadyThroughHttpAndWorkerWithoutPublishing`; `privateSourcesHaveNoPublicOrBinaryDownloadRoute`; `KnowledgeUploadTest.storageRejectsPathsAndCleansOnlyOldUnreferencedFiles`; test retry ở TC-KB-04 |

Các suite nằm trong [Knowledge tests](../../backend/src/test/java/vn/edu/hcmus/helpdesk/knowledge/), [worker/parser tests](../../backend/src/test/java/vn/edu/hcmus/helpdesk/knowledge/infrastructure/) và [UI tests](../../frontend/tests/knowledge/knowledge.spec.ts). Đây là đầu vào cho SCRUM-47/63, chưa tự xác nhận các task đó Done.

Các ca tích hợp AI bổ sung trong [KnowledgePublicationPostgresTest](../../backend/src/test/java/vn/edu/hcmus/helpdesk/knowledge/KnowledgePublicationPostgresTest.java): `archiveWaitsForSourceGuardUntilTheSaveTransactionCommits`, `aiSaveKeepsCitationSnapshotAfterArchive`, `archiveBeforeAiSavePreventsNewCitation`. Chúng dùng service AI thật cùng transaction DB và LLM stub, kiểm tra khóa nguồn, từ chối lưu citation mới sau archive và giữ snapshot cũ.

## Hợp đồng HTTP cho frontend

Prefix `/api/v1/knowledge`; JWT của tài khoản enabled, principal từ server. Knowledge không dùng header `X-Actor-*` thay JWT. Không có migration mới ngoài V1–V5 hiện có.

| API | Quyền / kết quả |
| --- | --- |
| `POST /documents` multipart `title`, `file` | Admin, 202 `{data: metadata}` sau khi lưu private + document UPLOADED + job PENDING; request không gọi AI |
| `GET /documents?page=0&size=20` | Admin, `{data: metadata[], page}`; size 1..100, sort createdAt DESC/id |
| `GET /documents/{id}?chunkPage=0&chunkSize=20` | Admin đọc mọi trạng thái; Agent chỉ READY/published, ngoài phạm vi trả 404; chunkSize 1..100 |
| `POST /documents/{id}/publish` | Admin, 200 metadata; chỉ READY, gọi lặp giữ publishedAt ban đầu |
| `POST /documents/{id}/archive` | Admin, 200 metadata; ARCHIVED, published=false, archivedAt; hủy lease đang hoạt động, giữ chunk và snapshot |
| `POST /documents/{id}/retry` | Admin, 200 metadata; document/job FAILED và còn lượt, dùng lại job, không reset attempts |
| `GET /search?q=...&limit=10` | Agent/Admin, q 1..4000 ký tự, limit 1..20; `{data: results[]}`, dùng ngưỡng cấu hình mặc định 0.72 |

Metadata gồm `id`, `title`, `originalFilename`, `mimeType`, `sizeBytes`, `status`, `published`, `uploadedBy`, `failureCode`, `publishedAt`, `archivedAt`, `createdAt`, `updatedAt`. Chi tiết giữ các trường này ngay dưới `data`, thêm `chunks`, `chunkCount`, `chunkPage`, `attempts`, `maxAttempts`. Mỗi chunk có `id`, `chunkIndex` bắt đầu 0, `pageNumber` nullable và `content`. Kết quả search có `chunkId`, `documentId`, `documentTitle`, **`chunkIndex`**, `pageNumber`, `excerpt`, `similarityScore`.

Không trả storageKey, contentHash hay vector cho browser. Không có route tải binary gốc trong contract này; Agent đọc các đoạn đã công bố qua API chi tiết. Sổ chưa có aggregate chunkCount/attempts trên từng dòng, category hoặc bộ lọc server; UI không giả lập các dữ liệu đó. Frontend phân trang sổ 7 tài liệu và chi tiết 4 đoạn, mở trang `floor(chunkIndex/4)` cho nguồn tìm kiếm.

Lỗi ánh xạ sau cập nhật SCRUM-47 ngày 07/12/2026: 415 `UNSUPPORTED_FILE_TYPE` cho extension/nội dung không được hỗ trợ, PDF giả/hỏng/mã hóa, văn bản sai UTF-8 hoặc chứa dữ liệu nhị phân; 400 `INVALID_REQUEST`/`VALIDATION_FAILED` cho validation khác (gồm thiếu/rỗng/tên tệp không hợp lệ); 401 thiếu JWT, 403 sai role/disabled, 404 nguồn không khả dụng, 409 `DOCUMENT_NOT_READY` hoặc `INGESTION_ATTEMPTS_EXHAUSTED`, 413 `FILE_TOO_LARGE`, lỗi provider theo envelope hiện có. Upload giới hạn 10 MiB = 10.485.760 byte; multipart request tối đa 12 MiB. Tệp đúng giới hạn upload còn phải qua giới hạn parser ở bước worker. Kết quả 128 test phía trên là lần nghiệm thu SCRUM-37 trước cập nhật này; kết quả kiểm tra thay đổi mới ghi trong nhật ký SCRUM-47.

## Hợp đồng KnowledgeRetriever cho Quý Phúc

[Public port](../../backend/src/main/java/vn/edu/hcmus/helpdesk/knowledge/port/KnowledgeRetriever.java) giữ hai chữ ký:

```java
List<RetrievedChunk> search(String queryText, ActorPrincipal actor, int limit, double minSimilarity);
boolean areChunksStillPublishable(Collection<UUID> chunkIds);
```

`search` yêu cầu gọi ngoài DB transaction (`Propagation.NEVER`), kiểm tra Agent/Admin enabled trước khi embed, nhúng query đúng một lần rồi mở transaction DB ngắn để tìm nguồn. `minSimilarity` phải hữu hạn trong 0..1, limit 1..20. DTO port dùng `content`; JSON search frontend dùng `excerpt`. Query SQL lọc điều kiện trước ORDER BY cosine/LIMIT.

`areChunksStillPublishable` **phải gọi trong transaction lưu suggestion/snapshot** (`Propagation.MANDATORY`), ngay trước lưu. Tất cả chunk ID duy nhất phải tồn tại và thuộc tài liệu READY/published; null/rỗng/thiếu một ID trả false. Service giữ shared document locks, theo thứ tự ID, đến khi transaction caller commit; không bọc guard bằng transaction riêng rồi trả về. `AISuggestionApplicationService` hiện có đã gọi đúng ranh giới này. Worker/archive cùng khóa job trước document; archive không xóa chunk được lịch sử tham chiếu.

Owner phía nhận cần xác nhận đã kiểm tra caller AI, trường `content`/`excerpt`, transaction guard và các ca archive/save nêu trên. Chưa có xác nhận hoặc tin nhắn bàn giao tự động trong phiên này.

## Chạy lại kiểm thử

Yêu cầu Java 21, Node 22+ (phiên này dùng Node 24), Docker và PostgreSQL 16 có pgvector. Dùng DB test riêng; không đổi mode trên một kho vector đã có dữ liệu của mode khác.

```bash
docker run --rm -d --name clarune-kb-acceptance \
  -e POSTGRES_DB=clarune_test -e POSTGRES_USER=clarune_test \
  -e POSTGRES_PASSWORD=kb-local-test-only -p 127.0.0.1:55437:5432 pgvector/pgvector:pg16
export DB_URL=jdbc:postgresql://127.0.0.1:55437/clarune_test
export DB_USERNAME=clarune_test DB_PASSWORD=kb-local-test-only
export JWT_SECRET=knowledge-local-test-only-signing-key-at-least-32-chars
export AI_MODE=mock KNOWLEDGE_POLL_DELAY_MS=3600000
cd backend
./mvnw --batch-mode --no-transfer-progress verify
cd ../frontend
npm ci
npm run build
npx playwright install chromium
npm run test:knowledge
```

Chờ `docker exec clarune-kb-acceptance pg_isready -U clarune_test -d clarune_test` thành công trước Maven. Chỉ thêm `--offline` và Maven repository tùy chỉnh khi đã tải đủ dependency. Nếu thiếu DB_URL, integration test PostgreSQL bị skip; không báo PASS nghiệm thu chỉ từ build mặc định không DB.

Ca API/browser thật và yêu cầu CORS ở [frontend README](../../frontend/README.md). Dùng DB mới riêng cho smoke, khởi động JAR trong thư mục tạm sạch để không tự nạp `.env` của DB dùng chung; cấu hình `AI_MODE=mock`, poll 200 ms, `CORS_ALLOWED_ORIGINS=http://127.0.0.1:4173`, private storage tạm và tài khoản bootstrap test. Cung cấp `KNOWLEDGE_SMOKE_EMAIL`, `KNOWLEDGE_SMOKE_PASSWORD`, `VITE_BACKEND_PROXY_TARGET`, rồi chạy `KNOWLEDGE_REAL_API=1 npm run test:knowledge`. Dừng JAR và container test sau kiểm tra.

Smoke gồm một TXT trích nguyên văn đoạn corpus để query một dòng khớp hash mock và một MD corpus đầy đủ. MD được upload/đọc/archive qua UI; query nhiều dòng được gửi nguyên văn qua HTTP API, vì input một dòng loại ký tự xuống dòng. Hai ca không giả HTTP và không đánh giá chất lượng ngữ nghĩa live.

## Vận hành, giới hạn và việc chờ review

Worker poll mặc định 5 giây, deadline 60 giây, lease 120 giây; tối đa 3 lượt kể cả lần đầu và khôi phục crash. Parser giới hạn 200 trang PDF, 2.000.000 ký tự và 200 đoạn; chunk 2.100 Unicode code point, overlap 300 là ước lượng token cần đánh giá với SCRUM-54. Tệp UTF-8; PDF scan/OCR không thuộc phạm vi P0. Tệp mồ côi quá 24 giờ được đối soát mỗi giờ; upload rollback dọn file ngay.

Kiểm thử HTTP thật phát hiện client mất phản hồi JSON khi upload vượt giới hạn, do kết nối bị đóng lúc vẫn gửi body. Đã đặt `server.tomcat.max-swallow-size=12MB`, hữu hạn và cùng mức max-request-size, giữ max-file-size 10 MiB. Ca hồi quy xác nhận tệp 10 MiB + 1 byte trả 413 FILE_TOO_LARGE và không tạo file/document, tệp đúng 10 MiB trả 202. Cơ chế đọc bỏ body và mặc định 2 MiB được mô tả trong [Tomcat HTTP Connector](https://tomcat.apache.org/tomcat-10.1-doc/config/http.html). Ca này ban đầu fail với cả HttpURLConnection và JDK HttpClient, sau sửa đạt với HttpURLConnection; không nới validator hoặc tắt giới hạn để làm test đạt.

CI [Application CI](../../.github/workflows/ci.yml) được bổ sung AI_MODE=mock, poll một giờ cho test có điều khiển worker, và Playwright Knowledge sau frontend build. Chưa có URL chạy GitHub Actions của thay đổi cục bộ. Repo chưa có OpenAPI hoàn chỉnh đã kiểm chứng; hợp đồng Knowledge hiện được ghi ở tài liệu này, [chỉ mục API](../../reports/04-api-contract.md), DTO và test.

Phần còn chờ: reviewer và owner AI xác nhận contract; CI GitHub sau PR; smoke Gemini live trên DB/storage live riêng và bộ >=30 câu SCRUM-54; hoàn thiện kết quả Template 3 trong SCRUM-47/63 và demo/release SCRUM-49/64. Không tự xác nhận đóng task, merge hoặc bàn giao được chấp nhận từ kết quả tự động cục bộ.
