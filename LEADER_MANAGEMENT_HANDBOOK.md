# SỔ TAY QUẢN LÝ & ĐIỀU PHỐI DÀNH CHO TRƯỞNG NHÓM (LEADER MANAGEMENT HANDBOOK)

> **Người quản lý:** Ngô Viết Thanh Bình (`24120269` — Trưởng nhóm Nhóm 04 · Dự án **Clarune**)  
> **Cập nhật lần cuối:** 30/11/2026 (Đã đồng bộ 100% lên Jira Cloud `SCRUM-22..SCRUM-66` & Sprint 38)  
> **Mục đích:** Bản quản lý nội bộ tại máy local giúp Trưởng nhóm theo dõi sát tiến độ từng ngày, nắm rõ **các điểm kỹ thuật nhạy cảm dễ lệch giữa 4 thành viên** (theo đúng bản chốt **Template 1** và **Template 2**) để đôn đốc, nghiệm thu PR và kiểm soát rủi ro từ nay đến ngày khóa code (**08/12**) và nộp **Template 3** (**12/12**).

---

## 1. BẢNG THEO DÕI TIẾN ĐỘ TỔNG THỂ & TRẠNG THÁI JIRA CLOUD HIỆN TẠI

### 1.1. Các hạng mục đã hoàn tất & đã chuyển trạng thái `DONE` trên Jira
| Mã Jira | Hạng mục | Người phụ trách | Trạng thái Jira | Minh chứng trên nhánh `main` |
| :---: | :--- | :--- | :---: | :--- |
| **`SCRUM-24`** | **[Epic] Luồng 1 — Thiết kế phần mềm Template 2** | Đức Lãm & Cả nhóm | ✅ **DONE** | [`reports/template2/4.zip`](reports/template2/4.zip) (Commit `84b5b12`) |
| **`SCRUM-58..62, 66, 55`** | Toàn bộ 7 Task soạn thảo, vẽ sơ đồ, review chéo & đóng gói Template 2 | Cả 4 thành viên | ✅ **DONE** | [`reports/template2/report/Report.pdf`](reports/template2/report/Report.pdf) & [`report.md`](reports/template2/report/report.md) |
| **`SCRUM-26`** | Khởi tạo Spring Boot 3.3.5 (Java 21), Docker `pgvector`, `ErrorEnvelope`, `ActorPrincipal` | Thanh Bình | ✅ **DONE** | PR `#14` (`8f14001`, `67f18d2`) |
| **`SCRUM-43`** | Cấu hình GitHub Actions CI (`ci.yml`: Postgres `pgvector` + Maven + Frontend build) | Quý Phúc | ✅ **DONE** | PR `#16` (`d875718`) |
| **`SCRUM-44`** | Bộ 5 file Flyway Baseline Migrations `V1–V5` khớp 100% Bảng 4.1..4.10 Template 2 | Đức Lãm / Thanh Bình | ✅ **DONE** | [`backend/src/main/resources/db/migration/`](backend/src/main/resources/db/migration/) (Commit `1257f98`) |
| **`SCRUM-42`** | Bộ 5 Public Ports & 13 DTO/Enum giao tiếp liên module khớp Hình 3.3a..3.3e Template 2 | Gia Phúc / Thanh Bình | ✅ **DONE** | `backend/src/main/java/.../{identity,ticket,knowledge,ai}/port/` (Commit `1257f98`) |

---

### 1.2. Các hạng mục ĐANG TRIỂN KHAI (Cần Trưởng nhóm theo dõi sát từ 01/12 – 12/12)

| Thứ tự ưu tiên | Mã Jira | Đầu việc | Thành viên | Hạn mới trên Jira | Trạng thái hiện tại |
| :---: | :---: | :--- | :--- | :---: | :---: |
| **Đợt 0** | **`SCRUM-51`** | Crawl bộ dữ liệu FAQ + Chính sách Đồ điện tử & Cài đặt `EmbeddingProvider` (768 chiều) | **Đức Lãm** | **03/12/2026** | ⏳ `To Do` |
| **Đợt 1** | **`SCRUM-35`** | Code Module **Identity** (Backend Auth JWT, Refresh Rotation, RBAC, Admin Agents + UI ver3) | **Thanh Bình** | **04/12/2026** | ⏳ `To Do` |
| **Đợt 1** | **`SCRUM-36`** | Code Module **Ticket** (State Machine 5 bước, Atomic Claim Lock 409, Chat Public/Internal + UI ver3) | **Gia Phúc** | **04/12/2026** | ⏳ `To Do` |
| **Đợt 2** | **`SCRUM-37`** | Code Module **Knowledge Base** (Upload 202, Worker `SKIP LOCKED`, Chunking, `pgvector` Search + UI ver3) | **Đức Lãm** | **05/12/2026** | ⏳ `To Do` |
| **Đợt 2** | **`SCRUM-38`** | Code Module **AI Copilot** (RAG Đồ điện tử, Citation Verification & Snapshot, Abstention + UI ver3) | **Quý Phúc** | **05/12/2026** | ⏳ `To Do` |
| **Đợt 2** | **`SCRUM-56`** | Code Module **Workflow** (`WorkflowController` & `ApplySuggestionWorkflowService`: Apply/Discard nguyên tử) | **Gia Phúc** | **05/12/2026** | ⏳ `To Do` |
| **Đợt 3** | **`SCRUM-45`** | Unit & Integration Test bảo mật **Identity**, JWT Rotation & Disabled Agent 403 (`TC-ID-01..06`) | **Thanh Bình** | **07/12/2026** | ⏳ `To Do` |
| **Đợt 3** | **`SCRUM-46`** | Integration Test tranh chấp đồng thời **Ticket Claim 409** & State Machine (`TC-CON-01/02`, `TC-TK`) | **Gia Phúc** | **07/12/2026** | ⏳ `To Do` |
| **Đợt 3** | **`SCRUM-47`** | Unit & Integration Test **Worker Lease/Retry**, File Security & Vector Search (`TC-KB-01..07`) | **Đức Lãm** | **07/12/2026** | ⏳ `To Do` |
| **Đợt 3** | **`SCRUM-48`** | Unit & Integration Test **RAG Citation**, Abstention & Double-Send Race (`TC-AI-01..07`) | **Quý Phúc** | **07/12/2026** | ⏳ `To Do` |
| **Đợt 4** | **`SCRUM-39`** | Tổng hợp kết quả chạy test tự động cả 4 phân hệ | **Gia Phúc** | **08/12/2026** | ⏳ `To Do` |
| **Đợt 4** | **`SCRUM-49`** | Clean Docker Environment Smoke Test & Seed bộ dữ liệu FAQ/Policy Đồ điện tử | **Đức Lãm** | **08/12/2026** | ⏳ `To Do` |
| **Đợt 4** | **`SCRUM-40`** | Kiểm thử tích hợp E2E toàn luồng & **CHỐT CODE FREEZE MVP P0** | **Gia Phúc & Nhóm** | **08/12/2026** | ⏳ `To Do` |
| **Đợt 5 (T3)** | **`SCRUM-63`** | [Template 3] Lập Test Plan & Đặc tả $\ge 25$ ca kiểm thử (5 chức năng × 5 ca) | **Gia Phúc & Nhóm** | **09/12/2026** | ⏳ `To Do` |
| **Đợt 5 (T3)** | **`SCRUM-53`** | [Template 3] Chạy Regression Test thực tế trên bản Code Freeze & Điền `Actual Output` | **Gia Phúc & Nhóm** | **10/12/2026** | ⏳ `To Do` |
| **Đợt 5 (T3)** | **`SCRUM-54`** | [Template 3] Đánh giá chất lượng AI RAG trên bộ $\ge 30$ câu hỏi Đồ điện tử có nhãn | **Quý Phúc** | **10/12/2026** | ⏳ `To Do` |
| **Đợt 6 (T3)** | **`SCRUM-64`** | [Template 3] Tổng hợp gói nộp `reports/template3/4.zip`, kịch bản Demo App & Nộp bài | **Đức Lãm & Bình** | **11/12/2026**<br>*(Nộp trường 12/12)* | ⏳ `To Do` |

---

## 2. 7 QUY CHUẨN KỸ THUẬT ĐÃ CHỐT CỨNG TRÊN JIRA & BỘ KHUNG CODE `main` (CHECKLIST REVIEW PR CHO TRƯỞNG NHÓM)

> **Lưu ý:** Toàn bộ các quy chuẩn dưới đây **ĐÃ ĐƯỢC CHỐT CỨNG** trong mô tả Jira Cloud của từng thành viên và khóa sẵn bằng code tại nhánh `main`:
> - **Backend Shared & Ports:** `V1..V5` Flyway SQL, 5 interface `Public Ports`, `ErrorCode` (đủ 28 mã lỗi), `GlobalExceptionHandler` (tự bắt `@Version` Optimistic Lock -> `409 TICKET_VERSION_CONFLICT` và file > 10 MiB -> `413 FILE_TOO_LARGE`), `@CurrentActor` / `ActorContext` (tự động inject `ActorPrincipal` vào Controller và chặn `403 ACCOUNT_DISABLED`), `DeterministicMockEmbeddingProvider` (sinh vector 768 chiều tất định).
> - **Frontend Shared & Services:** `frontend/src/types/api.ts` (toàn bộ DTO 4 phân hệ & 19 màn hình Figma ver3), `frontend/src/lib/apiClient.ts` (tự gắn Bearer token in-memory, single-flight 401 refresh, ném `ApiClientError`), và 4 file service `frontend/src/services/{identityApi,ticketApi,knowledgeApi,aiWorkflowApi}.ts`.

Khi các thành viên mở Pull Request từ ngày **03/12 đến 08/12**, Trưởng nhóm dùng danh sách dưới đây để nghiệm thu trước khi bấm Merge:

### 2.1. Những điểm dễ lệch về Phạm vi P0 vs P1 (Đã chốt trong Template 1 & Template 2)
1. **Không làm 3 Use Case P1 trong code backend P0:**
   - `UC-16` (Quên/Đặt lại mật khẩu qua email — bảng `password_reset_tokens` thuộc V6+ P1).
   - `UC-17` (Thống kê ticket `D03` — `AnalyticsController` thuộc P1; nếu trên UI Admin có tab Thống kê `D03` thì chỉ hiển thị màn hình tĩnh/nhãn `PLANNED (P1)`).
   - `UC-19` (Đánh giá gợi ý AI Hữu ích / Không hữu ích — bảng `ai_suggestion_feedback` thuộc V6+ P1).
2. **Mức độ ưu tiên Ticket (`priority`):**
   - Trong phạm vi P0, mọi ticket khi tạo mới luôn gán mặc định `priority = NORMAL`.
   - Giao diện Figma ver3 không có ô chọn hay nút đổi `priority`; thao tác `updatePriority` và sự kiện `PRIORITY_CHANGED` đã được đánh dấu rõ trong Template 2 là **Backlog/P1**.

### 2.2. Điểm cần kiểm tra ở phần của Ngô Viết Thanh Bình (`SCRUM-35` & `SCRUM-45` — Identity)
- **Chống leo thang đặc quyền (`UC-01`):** `POST /api/v1/auth/register` luôn tạo `role = CUSTOMER`, `enabled = true`, chuẩn hóa `email = email.trim().toLowerCase()`.
- **Kiểm tra `confirmPassword` trên UI (`Comment #5` Template 2):** Form đăng ký (`I02`) và đổi mật khẩu (`I03/I04`) phải kiểm tra `confirmPassword` khớp mật khẩu mới ở client trước khi gửi request.
- **Thu hồi phiên tức thời khi khóa Agent (`UC-04` / `BR-16`):**
  - Khi Admin gọi `PATCH /api/v1/admin/agents/{id}/enabled` với `enabled = false`, phải thu hồi toàn bộ `AuthSession` đang mở của Agent đó trong cùng giao dịch.
  - `JwtAuthenticationFilter` ở mọi request phải gọi `UserPrincipalPort.loadActiveActor(userId)`: nếu `enabled == false` thì chặn ngay bằng `HTTP 403 ACCOUNT_DISABLED` (không đợi Access JWT hết hạn 15 phút).

### 2.3. Điểm cần kiểm tra ở phần của Phan Gia Phúc (`SCRUM-36`, `SCRUM-56`, `SCRUM-46` — Ticket & Workflow)
- **Vị trí endpoint gửi tin nhắn (`Hình 3.3a & 3.3c` Template 2):**
  - Nhắc Gia Phúc: Endpoint `POST /api/v1/tickets/{id}/messages` đặt ở **`WorkflowController`** (gói `workflow.api`), **không** đặt trùng ở `TicketController` để tránh xung đột mapping route của Spring MVC!
  - Trong `WorkflowController.postMessage(...)`:
    - Nếu `request.suggestionId() == null` (tin nhắn hoặc ghi chú nội bộ soạn tay) $\to$ gọi `TicketApplicationService.addMessage(...)`.
    - Nếu `request.suggestionId() != null` (gửi phản hồi từ gợi ý AI) $\to$ gọi `ApplySuggestionWorkflowService.sendPublicReplyFromSuggestion(...)`.
- **Thứ tự khóa cố định trong `ApplySuggestionWorkflowService` (`Hình 3.3a`):**
  - Bắt buộc khóa theo thứ tự: **(1) `TicketContextProvider.lockTicket(ticketId, actor)` $\to$ (2) `AISuggestionCommandPort.lockGenerated(suggestionId, ticketId)` $\to$ (3) `TicketContextProvider.appendSuggestionReply(...)` $\to$ (4) `AISuggestionCommandPort.markApplied(suggestionId, now)`**.
- **Bắt buộc truyền `version` và trả `HTTP 409` (`Comment #6` Template 2):**
  - Cả 3 API: `POST /api/v1/tickets/{id}/claim`, `PATCH /api/v1/tickets/{id}/assignment` (`{assignedAgentId, version}`), `POST /api/v1/tickets/{id}/transitions` (`{action, version}`) đều phải kiểm tra `version` và trả `HTTP 409 TICKET_VERSION_CONFLICT` khi có xung đột đồng thời.
- **Tự động mở lại xử lý khi khách phản hồi:**
  - Khi ticket đang ở `WAITING_CUSTOMER` và Customer gửi tin nhắn `PUBLIC`, tự động chuyển trạng thái về `IN_PROGRESS` và ghi `TicketEvent` (`STATUS_CHANGED`).

### 2.4. Điểm cần kiểm tra ở phần của Nguyễn Đức Lãm (`SCRUM-51`, `SCRUM-37`, `SCRUM-47`, `SCRUM-49` — Crawler & Knowledge)
- **Khớp dữ liệu Đồ điện tử với giao diện Figma ver3:**
  - Bộ tài liệu crawl trong `crawler/corpus/electronics-faq-policy/` phải có các chủ đề khớp với ví dụ trên UI ver3 và Template 2 (chính sách bảo hành TV không lên nguồn sau 3 tuần sử dụng — phiếu `HD-1048`, FAQ mất tiếng khi kết nối HDMI trên TV model `TV-55A` — phiếu `HD-1054`, chính sách đổi trả TV trong 7 ngày...) để khi nạp vào DB, tính năng tìm kiếm `K01` và gợi ý AI `A03` ra kết quả đẹp và thuyết phục nhất khi Demo.
- **Hai chế độ `AI_MODE` (`mock` vs `live`) cho `EmbeddingProvider`:**
  - Phải có cả `MockEmbeddingProviderAdapter` (sinh vector 768 chiều tất định không cần API key để chạy test trên CI) và `LiveEmbeddingProviderAdapter` (gọi `gemini-embedding-2` trả vector 768 chiều).
- **Hai cột trạng thái tách biệt trên màn hình `K04` (`Comment #1` Template 2):**
  - Cột **Xử lý** hiển thị `UPLOADED / PROCESSING / READY / FAILED / ARCHIVED`.
  - Cột **Công bố** hiển thị `Đã công bố (published = true)` hoặc `Chưa công bố (published = false)`.
  - Khi lưu trữ tài liệu (`archive`), phải cập nhật đồng thời `status = ARCHIVED` và `published = false`.
- **Hợp đồng `KnowledgeRetriever`:**
  - Lọc `status = 'READY' AND published = true` **trước** khi `ORDER BY embedding <=> query_vec LIMIT k`.

### 2.5. Điểm cần kiểm tra ở phần của Lê Quý Phúc (`SCRUM-38`, `SCRUM-48`, `SCRUM-54` — AI Copilot)
- **Không giữ DB transaction khi chờ gọi LLM bên ngoài:**
  - `AISuggestionApplicationService.generateSuggestion(...)` chỉ mở transaction ngắn khi đọc ngữ cảnh `TicketContextProvider.getForSuggestion(...)` và khi lưu kết quả cuối cùng; lúc gọi `LLMChatProviderPort.generateDraft(...)` phải nằm ngoài transaction để không làm nghẽn HikariCP connection pool (tối đa 10 kết nối).
- **Dừng sớm khi thiếu căn cứ (`INSUFFICIENT_EVIDENCE`):**
  - Nếu `KnowledgeRetriever.search(...)` không có đoạn nào đạt ngưỡng `minSimilarity`, dừng ngay **trước khi gọi LLM**, lưu `AISuggestion` với `status = INSUFFICIENT_EVIDENCE`, `suggestedText = null`, `modelName = null`.
- **Kiểm tra lại trước khi lưu gợi ý (`GENERATED`):**
  - Ngay trước khi commit gợi ý `GENERATED`, phải kiểm tra lại `ticket.version` (nếu đổi thì trả `HTTP 409`) và gọi `KnowledgeRetriever.areChunksStillPublishable(chunkIds)` (nếu tài liệu nguồn vừa bị Admin lưu trữ thì không lưu gợi ý sử dụng nguồn đó).

---

## 3. CÔNG CỤ ĐỒNG BỘ JIRA CLOUD DÀNH CHO TRƯỞNG NHÓM

Khi cần điều chỉnh thêm bất kỳ hạn chót (`duedate`), tiêu đề hoặc nội dung mô tả nào trên Jira Cloud, bạn chỉ cần chỉnh trong [`scripts/jira/sync_phase2_jira.py`](scripts/jira/sync_phase2_jira.py) và chạy lệnh:

```bash
python3 scripts/jira/sync_phase2_jira.py
```
