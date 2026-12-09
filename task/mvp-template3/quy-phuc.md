# Task Code MVP & Template 3 — Lê Quý Phúc (`24120121`)

> **Luồng 2:** Triển khai mã nguồn Code MVP P0 & Template 3 (Demo App)  
> **Phạm vi:** Module 4 — AI Assistance (RAG Pipeline Đồ điện tử), CI Pipeline & UI Figma ver3  
> **Tham chiếu thiết kế chuẩn:** [`reports/template2/report/report.md`](../../reports/template2/report/report.md) (Mục 3.3.4, Bảng 4.9–4.10, Mục 5.2.4)

---

## 1. Danh mục công việc & Mốc thời gian (Đã đồng bộ Jira Cloud)
- [x] **`SCRUM-43` (`T1-CI-01`)**: Cấu hình GitHub Actions build Backend + PostgreSQL test + Frontend Vite *(Đã merge PR [#16](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/pull/16))*
- [ ] **`SCRUM-38` (`T1-DEV-05`)**: Code AI (RAG Pipeline Đồ điện tử, Citation Verification & Snapshot, Abstention) & UI Copilot (`A03, A05, A11`) *(Hạn chót: **05/12/2026**)*
- [x] **`SCRUM-48` (`T1-TST-AI`)**: Kiểm thử RAG Citation, Abstention & Double-Send Suggestion Race (`TC-AI-01..07`) *(Đã merge PR [#21](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/pull/21))*
- [ ] **`SCRUM-63` *(Phần AI Copilot)***: Đặc tả 6–7 ca kiểm thử chức năng AI Copilot & điền `Actual Output` cho Template 3 *(Hạn chót: **09/12 – 10/12/2026**)*
- [ ] **`SCRUM-54` (`QA1-EVAL-01`)**: Đánh giá chất lượng AI RAG trên bộ ≥30 câu hỏi Đồ điện tử có nhãn *(Hạn chót: **10/12/2026**)*

---

## 2. Bộ khung đã có sẵn trên `main` (Import trực tiếp, KHÔNG tạo lại)
1. **Flyway Schema (Bảng `ai_suggestions` & `ai_suggestion_sources`):**
   - [`backend/src/main/resources/db/migration/V4__init_ai.sql`](../../backend/src/main/resources/db/migration/V4__init_ai.sql) & [`V5__add_ticket_message_suggestion_fk.sql`](../../backend/src/main/resources/db/migration/V5__add_ticket_message_suggestion_fk.sql)
2. **Public Ports & Domain Enums (Backend):**
   - [`AISuggestionCommandPort.java`](../../backend/src/main/java/vn/edu/hcmus/helpdesk/ai/port/AISuggestionCommandPort.java) (`lockGenerated`, `markApplied`, `discard`), [`AISuggestionDto.java`](../../backend/src/main/java/vn/edu/hcmus/helpdesk/ai/port/AISuggestionDto.java), [`AISuggestionStatus.java`](../../backend/src/main/java/vn/edu/hcmus/helpdesk/ai/domain/AISuggestionStatus.java)
   - [`TicketContextProvider.java`](../../backend/src/main/java/vn/edu/hcmus/helpdesk/ticket/port/TicketContextProvider.java) (Gọi `getForSuggestion(ticketId, actor)` để lấy ngữ cảnh hội thoại công khai đã lọc bỏ `INTERNAL` notes)
   - [`KnowledgeRetriever.java`](../../backend/src/main/java/vn/edu/hcmus/helpdesk/knowledge/port/KnowledgeRetriever.java) (Gọi `search(...)` để lấy Top-K đoạn tri thức và gọi `areChunksStillPublishable(...)` trước khi lưu gợi ý)
   - [`@CurrentActor`](../../backend/src/main/java/vn/edu/hcmus/helpdesk/common/security/CurrentActor.java), [`AppException.java`](../../backend/src/main/java/vn/edu/hcmus/helpdesk/common/error/AppException.java), [`ErrorCode.java`](../../backend/src/main/java/vn/edu/hcmus/helpdesk/common/error/ErrorCode.java)
3. **Frontend API Client & Service (Đã viết sẵn 100% hàm gọi API):**
   - [`frontend/src/types/api.ts`](../../frontend/src/types/api.ts) (`AISuggestionDto`, `AISuggestionCitationDto`, `AISuggestionStatus`...)
   - [`frontend/src/services/aiWorkflowApi.ts`](../../frontend/src/services/aiWorkflowApi.ts) (`generateSuggestion`, `listSuggestionHistory`, `applySuggestionAndSendReply`, `discardSuggestion`)

---

## 3. Vị trí thư mục & Danh sách File cần code (`SCRUM-38` & `SCRUM-48`)

### 3.1. Backend Module AI (`backend/src/main/java/vn/edu/hcmus/helpdesk/ai/` — `SCRUM-38`)
- **`domain/`**:
  - `AISuggestion.java` (JPA Entity bảng `ai_suggestions` — có các factory/domain methods theo Mục 3.3.4: `generated(...)`, `insufficientEvidence(...)`, `markApplied(now)`, `markDiscarded()`)
  - `AISuggestionSource.java` (JPA Entity bảng `ai_suggestion_sources` — lưu bản chụp bất biến `documentTitleSnapshot`, `excerptSnapshot`, `pageNumberSnapshot`, `citationOrder`, `score`)
- **`infrastructure/`**:
  - `AISuggestionRepository.java` (có query `findByIdAndTicketIdForUpdate` dùng `@Lock(LockModeType.PESSIMISTIC_WRITE)`), `AISuggestionSourceRepository.java`
  - `LLMChatProviderPort.java`, `LiveLLMProviderAdapter.java` (khi `app.ai.mode=live`) và `MockLLMProviderAdapter.java` (khi `app.ai.mode=mock`, tổng hợp câu trả lời tiếng Việt có gắn trích dẫn `[1]`, `[2]` từ các `RetrievedChunk` để chạy CI test tất định)
- **`application/`**:
  - `AISuggestionApplicationService.java` (implements `AISuggestionCommandPort`):
    1. **`generateSuggestion(ActorPrincipal actor, UUID ticketId)`**:
       - Mở giao dịch ngắn đọc ngữ cảnh qua `ticketContextProvider.getForSuggestion(ticketId, actor)` (lấy `subject`, danh sách tin nhắn `PUBLIC` và `version` ban đầu của ticket).
       - Gọi `knowledgeRetriever.search(queryText, actor, topK, minSimilarity)`:
         - Nếu danh sách trả về rỗng (thiếu căn cứ): **dừng ngay không gọi LLM**, lưu `AISuggestion.insufficientEvidence(...)` (`status = INSUFFICIENT_EVIDENCE`, `suggestedText = null`, `modelName = null`) và trả về.
       - Gọi `llmChatProviderPort.generateDraft(...)` **bên ngoài DB transaction** (không giữ kết nối DB khi chờ mạng).
       - Kiểm chứng mọi `chunkId` mà LLM trích dẫn đều nằm trong tập `RetrievedChunk` vừa truy xuất (chống hallucination / prompt injection).
       - Mở giao dịch ngắn để lưu kết quả: gọi lại `ticketContextProvider.getForSuggestion(ticketId, actor)` kiểm tra quyền hiện hành & `version` chưa bị đổi, gọi `knowledgeRetriever.areChunksStillPublishable(citedChunkIds)`, rồi lưu `AISuggestion` (`GENERATED`) kèm danh sách `AISuggestionSource` snapshot.
    2. **`listHistory(ActorPrincipal actor, UUID ticketId)`**: Kiểm tra quyền trên ticket rồi trả về danh sách `AISuggestionDto` sắp xếp `createdAt DESC`.
    3. **3 hàm của `AISuggestionCommandPort`** (`lockGenerated`, `markApplied`, `discard`) để `ApplySuggestionWorkflowService` của Gia Phúc gọi.
- **`api/`**:
  - `AISuggestionController.java`:
    - `POST /api/v1/tickets/{id}/ai-suggestions` $\to$ `generateSuggestion`
    - `GET /api/v1/tickets/{id}/ai-suggestions` $\to$ `listHistory`
  - *(Lưu ý: 2 route `POST /api/v1/tickets/{id}/messages` và `POST /api/v1/ai-suggestions/{id}/discard` đặt tại `WorkflowController` của Gia Phúc theo Hình 3.3a Template 2).*

### 3.2. Frontend (`frontend/src/features/ticket/TicketWorkspace.tsx` & Copilot components)
- Cập nhật khung **AI Copilot Panel** bên phải màn hình xử lý Ticket theo Figma ver3:
  - **`A05`**: Trạng thái đang sinh gợi ý (loading skeleton, khóa nút bấm lặp).
  - **`A03`**: Hiển thị bản nháp `suggestedText`, các chip trích dẫn `[1] Tên tài liệu · Trang X` (bấm vào xem hộp thoại đoạn trích snapshot), cảnh báo *"Vui lòng kiểm tra trước khi gửi"*, nút **Chèn vào phản hồi** (gắn `suggestionId` vào ô soạn thảo công khai; nếu ô soạn đang có chữ thì hiện modal xác nhận ghi đè) và nút **Bỏ gợi ý** (mở modal **`A-DiscardConfirm`** $\to$ gọi `aiWorkflowApi.discardSuggestion`).
  - **`INSUFFICIENT_EVIDENCE` & `A-AIError`**: Hiển thị thông báo *"Kho chính sách chưa đủ căn cứ để đề xuất câu trả lời"* hoặc thông báo lỗi dịch vụ AI ngay trong khung Copilot mà không làm mất nội dung nhân viên đang gõ tay.
  - **`A11` / `D-AIHistory`**: Ngăn kéo xem lịch sử các lần gợi ý AI & bản chụp nguồn trích dẫn (`aiWorkflowApi.listSuggestionHistory`).

### 3.3. Kiểm thử tự động (`backend/src/test/java/vn/edu/hcmus/helpdesk/ai/` — `SCRUM-48`)
- `TC-AI-01..07`: Kiểm tra `getForSuggestion` không bao giờ đưa `INTERNAL` note vào prompt AI; trả về `INSUFFICIENT_EVIDENCE` khi không có chunk đạt ngưỡng `0.72`; từ chối gợi ý nếu LLM trả về `chunkId` bịa đặt ngoài tập truy xuất; giữ nguyên bản chụp `AISuggestionSource` ngay cả khi tài liệu gốc bị Admin chuyển sang `ARCHIVED`; và chặn áp dụng trùng lặp cùng một `suggestionId` (`409 SUGGESTION_NOT_APPLICABLE`).
