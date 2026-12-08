# Task Code MVP & Template 3 — Nguyễn Đức Lãm (`24120083`)

> **Luồng 2:** Triển khai mã nguồn Code MVP P0 & Template 3 (Demo App)  
> **Phạm vi:** Module 3 — Knowledge Base, Crawler Đồ điện tử, EmbeddingProvider & Ops/Release  
> **Tham chiếu thiết kế chuẩn:** [`reports/template2/report/report.md`](../../reports/template2/report/report.md) (Mục 3.3.3, Bảng 4.6–4.8, Mục 5.2.5)

---

## 1. Danh mục công việc & Mốc thời gian (Đã đồng bộ Jira Cloud)
- [x] **`SCRUM-44` (`T1-SCHEMA-01`)**: Flyway Baseline Migrations V1–V5 khớp Thiết kế dữ liệu Template 2 *(Đã đẩy lên `main` tại commit `1257f98`)*
- [ ] **`SCRUM-51` (`T1-EMBED-01`)**: Crawl bộ dữ liệu FAQ + Chính sách Đồ điện tử & Cài đặt `EmbeddingProvider` *(Hạn chót: **03/12/2026**)*
- [ ] **`SCRUM-37` (`T1-DEV-04`)**: Code Knowledge Base (Upload 202, Worker `SKIP LOCKED`, Chunking, pgvector Search) & UI KB (`K01..K06`) *(Hạn chót: **05/12/2026**)*
- [ ] **`SCRUM-47` (`T1-TST-KB`)**: Kiểm thử Worker Lease/Retry, File Security & Vector Search (`TC-KB-01..07`) *(Hạn chót: **07/12/2026**)*
- [ ] **`SCRUM-49` (`T1-OPS-01`)**: Clean Environment Smoke Test & Seed bộ dữ liệu FAQ/Policy Đồ điện tử *(Hạn chót: **08/12/2026**)*
- [ ] **`SCRUM-63` *(Phần Knowledge)***: Đặc tả 6–7 ca kiểm thử chức năng Knowledge Base & điền `Actual Output` cho Template 3 *(Hạn chót: **09/12 – 10/12/2026**)*
- [ ] **`SCRUM-64` (`T3-RELEASE-01`)**: Tổng hợp Báo cáo Kiểm thử cuối kỳ, kịch bản Demo App & Nộp bài *(Hạn tổng hợp: **11/12/2026**; Hạn trường: **12/12/2026**)*

---

## 2. Bộ khung đã có sẵn trên `main` (Import trực tiếp, KHÔNG tạo lại)

Tiến độ triển khai SCRUM-37 và bằng chứng kiểm thử cục bộ ở [hồ sơ bàn giao Knowledge](../../docs/testing/2026-12-06-scrum-37-handoff.md). Các checkbox task phía trên giữ nguyên cho tới khi owner/reviewer xác nhận; kết quả này chưa tự đóng SCRUM-47/49/63/64 hoặc thay thế nghiệm thu nhóm.

Bằng chứng kiểm thử SCRUM-47 theo TC-KB-01..07 và hướng dẫn chạy lại ở [báo cáo kiểm thử Knowledge ngày 07/12/2026](../../docs/testing/2026-12-07-scrum-47-results.md).

1. **Flyway Schema (Extension `vector` + Bảng `knowledge_documents`, `knowledge_ingestion_jobs`, `knowledge_chunks`):**
   - [`backend/src/main/resources/db/migration/V3__init_knowledge.sql`](../../backend/src/main/resources/db/migration/V3__init_knowledge.sql) (Cột `embedding` đã khai báo `vector(768) NOT NULL`)
2. **Public Ports, Enums & Mock Embedding 768 chiều (Backend):**
   - [`KnowledgeRetriever.java`](../../backend/src/main/java/vn/edu/hcmus/helpdesk/knowledge/port/KnowledgeRetriever.java) (`search`, `areChunksStillPublishable`), [`RetrievedChunk.java`](../../backend/src/main/java/vn/edu/hcmus/helpdesk/knowledge/port/RetrievedChunk.java)
   - [`EmbeddingProvider.java`](../../backend/src/main/java/vn/edu/hcmus/helpdesk/knowledge/port/EmbeddingProvider.java), [`EmbeddingResult.java`](../../backend/src/main/java/vn/edu/hcmus/helpdesk/knowledge/port/EmbeddingResult.java)
   - [`DeterministicMockEmbeddingProvider.java`](../../backend/src/main/java/vn/edu/hcmus/helpdesk/common/ai/DeterministicMockEmbeddingProvider.java) (Đã cài sẵn bean sinh vector 768 chiều chuẩn hóa khi chạy `AI_MODE=mock`)
   - [`DocumentStatus.java`](../../backend/src/main/java/vn/edu/hcmus/helpdesk/knowledge/domain/DocumentStatus.java), [`KnowledgeIngestionJobStatus.java`](../../backend/src/main/java/vn/edu/hcmus/helpdesk/knowledge/domain/KnowledgeIngestionJobStatus.java)
3. **Frontend API Client & Service (Đã viết sẵn 100% hàm gọi API):**
   - [`frontend/src/types/api.ts`](../../frontend/src/types/api.ts) (`KnowledgeDocumentDto`, `KnowledgeDocumentStatus`, `RetrievedChunkDto`...)
   - [`frontend/src/services/knowledgeApi.ts`](../../frontend/src/services/knowledgeApi.ts) (`uploadDocument`, `listDocuments`, `getDocument`, `publishDocument`, `archiveDocument`, `retryIngestion`, `searchPublished`)

---

## 3. Vị trí thư mục & Danh sách File cần code (`SCRUM-51`, `SCRUM-37`, `SCRUM-47`, `SCRUM-49`)

### 3.1. Crawler & Corpus Đồ điện tử (`crawler/` — `SCRUM-51`)
- `crawler/scripts/crawl_electronics_kb.py`: Thu thập và chuẩn hóa bộ tài liệu **FAQ + Chính sách bảo hành, đổi trả, hướng dẫn xử lý sự cố Đồ điện tử** (khớp các kịch bản trên UI Figma ver3: *TV không lên nguồn sau 3 tuần sử dụng `HD-1048`*, *TV model `TV-55A` mất tiếng khi kết nối HDMI `HD-1054`*, *Chính sách đổi trả TV trong 7 ngày*...).
- `crawler/corpus/electronics-faq-policy/`: Lưu các file `.md` / `.txt` / `.pdf` sạch kèm manifest để seed vào DB ở `SCRUM-49`.

### 3.2. Backend Module Knowledge (`backend/src/main/java/vn/edu/hcmus/helpdesk/knowledge/` — `SCRUM-37`)
- **`domain/`**:
  - `KnowledgeDocument.java` (JPA Entity bảng `knowledge_documents` — 2 trục trạng thái tách biệt `status` và `published`; có các hàm `markProcessing`, `markReady`, `publish`, `archive`, `isQueryableByAgent`)
  - `KnowledgeIngestionJob.java` (JPA Entity bảng `knowledge_ingestion_jobs` — `claimWithLease`, `markCompleted`, `handleFailure` với `maxAttempts = 3`)
  - `KnowledgeChunk.java` (JPA Entity bảng `knowledge_chunks` — lưu `chunkIndex`, `pageNumber`, `content`, `embedding` `vector(768)`)
- **`infrastructure/`**:
  - `KnowledgeDocumentRepository.java`, `KnowledgeIngestionJobRepository.java`, `KnowledgeChunkRepository.java`
  - `PdfBoxDocumentParser.java` & `PlainTextMarkdownParser.java` (Bắt lỗi `UNSUPPORTED_SCANNED_PDF` nếu file PDF chỉ có ảnh quét không trích xuất được text)
  - `LocalPrivateFileStorageAdapter.java` (Lưu file vào thư mục cấu hình `app.storage.knowledge-dir`)
  - `LiveGeminiEmbeddingProvider.java` (Kích hoạt khi `app.ai.mode=live`, gọi `gemini-embedding-2` trả vector 768 chiều; khi `app.ai.mode=mock` thì dùng `DeterministicMockEmbeddingProvider` đã có sẵn)
  - `KnowledgeIngestionWorker.java` (Quét job `PENDING` có `next_run_at <= now` hoặc `RUNNING` hết hạn `locked_until`, tách text + gọi `EmbeddingProvider.embed(...)` **bên ngoài** DB transaction, kiểm tra lại `leaseToken` trước khi lưu `KnowledgeChunk`)
- **`application/`**:
  - `KnowledgeApplicationService.java` (implements `KnowledgeRetriever`: `uploadDocument`, `listDocuments`, `getDocument`, `publish`, `archive`, `retry`, `search`, `areChunksStillPublishable`)
  - ⚠️ **Ràng buộc bắt buộc trong `KnowledgeRetriever.search(...)`:** Phải lọc `d.status = 'READY' AND d.published = true` **trước** khi `ORDER BY c.embedding <=> CAST(:queryVec AS vector) LIMIT :limit` và chỉ giữ các đoạn có `similarity >= minSimilarity`.
- **`api/`**:
  - `KnowledgeController.java` (`/api/v1/knowledge`: `POST /documents` trả `202 Accepted`, `GET /documents`, `GET /documents/{id}`, `POST /documents/{id}/publish`, `POST /documents/{id}/archive`, `POST /documents/{id}/retry`, `GET /search`).

### 3.3. Frontend (`frontend/src/features/knowledge/KnowledgeBaseView.tsx`)
- Cập nhật màn hình **`K01..K03`** (Tìm kiếm ngữ nghĩa & đọc chi tiết tài liệu đã công bố) và **`K04..K06`** (Quản trị tài liệu hiển thị rõ **2 cột badge tách biệt**: cột **Xử lý** `UPLOADED / PROCESSING / READY / FAILED` và cột **Công bố** `Chưa công bố / ĐÃ CÔNG BỐ / ĐÃ LƯU TRỮ`; modal tải lên `K05` giới hạn $\le 10\text{ MiB}$) kết nối với `knowledgeApi`.

### 3.4. Kiểm thử tự động (`backend/src/test/java/vn/edu/hcmus/helpdesk/knowledge/` — `SCRUM-47`)
- `TC-KB-01..07`: Kiểm tra upload trả `202 Accepted` + tạo job `PENDING`; từ chối file $> 10\text{ MiB}$ (`413 FILE_TOO_LARGE`) hoặc sai định dạng/nội dung (`415 UNSUPPORTED_FILE_TYPE`). PDF scan hợp lệ được nhận `202`, sau đó worker chuyển `FAILED / UNSUPPORTED_SCANNED_PDF`. Kiểm tra worker lease/retry tối đa 3 lần; `KnowledgeRetriever.search` chỉ trả về chunk của tài liệu `READY` + `published = true` và tự động loại trừ ngay sau khi Admin bấm `archive`.
