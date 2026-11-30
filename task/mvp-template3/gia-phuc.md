# Task Code MVP & Template 3 — Phan Gia Phúc (`24120503`)

> **Luồng 2:** Triển khai mã nguồn Code MVP P0 & Template 3 (Demo App)  
> **Phạm vi:** Module 2 — Ticket Management + Module Workflow (Apply/Discard AI Suggestion) & QA Lead  
> **Tham chiếu thiết kế chuẩn:** [`reports/template2/report/report.md`](../../reports/template2/report/report.md) (Mục 3.3.2, Mục 3.3.4 — Workflow, Bảng 4.3–4.5, Mục 5.2.2, 5.2.3 & 5.2.6.1)

---

## 1. Danh mục công việc & Mốc thời gian (Đã đồng bộ Jira Cloud)
- [x] **`SCRUM-42` (`T1-CONTRACT-01`)**: Chốt OpenAPI Spec, DTO Ports & Error Codes giữa 4 module *(Đã đẩy lên `main` tại commit `1257f98` & `c9f1eb9`)*
- [ ] **`SCRUM-36` (`T1-DEV-03`)**: Code Ticket (State Machine 5 bước, Claim Lock 409, Chat Public/Internal) & UI Ticket (Figma ver3) *(Hạn chót: **04/12/2026**)*
- [ ] **`SCRUM-56` (`T1-WF-01`)**: Code `WorkflowController` & `ApplySuggestionWorkflowService` (Transaction nguyên tử Apply/Discard AI Suggestion) *(Hạn chót: **05/12/2026**)*
- [ ] **`SCRUM-46` (`T1-TST-TK`)**: Test tranh chấp đồng thời Claim 409 & State Machine (`TC-CON-01/02`, `TC-TK`) *(Hạn chót: **07/12/2026**)*
- [ ] **`SCRUM-39` (`T1-TST-01`)**: Tổng hợp kết quả chạy test tự động cả 4 phân hệ *(Hạn chót: **08/12/2026**)*
- [ ] **`SCRUM-40` (`T1-INT-01`)**: Kiểm thử tích hợp E2E toàn luồng & Code Freeze MVP P0 *(Hạn chót: **08/12/2026**)*
- [ ] **`SCRUM-63` (`T3-CASE-01`)**: Lập Test Plan & Đặc tả ≥25 ca kiểm thử (5 chức năng × 5 ca) *(Hạn chót: **09/12/2026**)*
- [ ] **`SCRUM-53` (`QA1-REG-01`)**: Chạy Regression Test thực tế & Điền kết quả Actual Output *(Hạn chót: **10/12/2026**)*

---

## 2. Bộ khung đã có sẵn trên `main` (Import trực tiếp, KHÔNG tạo lại)
1. **Flyway Schema (Bảng `tickets`, `ticket_messages`, `ticket_events` + FK `V5`):**
   - [`V2__init_ticketing.sql`](../../backend/src/main/resources/db/migration/V2__init_ticketing.sql) & [`V5__add_ticket_message_suggestion_fk.sql`](../../backend/src/main/resources/db/migration/V5__add_ticket_message_suggestion_fk.sql)
2. **Public Ports & Domain Enums (Backend):**
   - [`TicketContextProvider.java`](../../backend/src/main/java/vn/edu/hcmus/helpdesk/ticket/port/TicketContextProvider.java), [`TicketContext.java`](../../backend/src/main/java/vn/edu/hcmus/helpdesk/ticket/port/TicketContext.java), [`TicketMessageDto.java`](../../backend/src/main/java/vn/edu/hcmus/helpdesk/ticket/port/TicketMessageDto.java)
   - [`TicketStatus.java`](../../backend/src/main/java/vn/edu/hcmus/helpdesk/ticket/domain/TicketStatus.java), [`TicketPriority.java`](../../backend/src/main/java/vn/edu/hcmus/helpdesk/ticket/domain/TicketPriority.java), [`TicketAction.java`](../../backend/src/main/java/vn/edu/hcmus/helpdesk/ticket/domain/TicketAction.java), [`MessageVisibility.java`](../../backend/src/main/java/vn/edu/hcmus/helpdesk/ticket/domain/MessageVisibility.java), [`TicketEventType.java`](../../backend/src/main/java/vn/edu/hcmus/helpdesk/ticket/domain/TicketEventType.java)
   - [`AISuggestionCommandPort.java`](../../backend/src/main/java/vn/edu/hcmus/helpdesk/ai/port/AISuggestionCommandPort.java) (dùng trong `ApplySuggestionWorkflowService`)
   - [`@CurrentActor`](../../backend/src/main/java/vn/edu/hcmus/helpdesk/common/security/CurrentActor.java), [`AppException.java`](../../backend/src/main/java/vn/edu/hcmus/helpdesk/common/error/AppException.java), [`ErrorCode.java`](../../backend/src/main/java/vn/edu/hcmus/helpdesk/common/error/ErrorCode.java), [`PageResponse.java`](../../backend/src/main/java/vn/edu/hcmus/helpdesk/common/api/PageResponse.java)
3. **Frontend API Client & Services (Đã viết sẵn 100% hàm gọi API):**
   - [`frontend/src/types/api.ts`](../../frontend/src/types/api.ts) (`TicketDto`, `CreateTicketRequest`, `ClaimTicketRequest`, `AssignTicketRequest`, `TransitionTicketRequest`, `TicketMessageDto`, `CreateTicketMessageRequest`, `TicketEventDto`...)
   - [`frontend/src/services/ticketApi.ts`](../../frontend/src/services/ticketApi.ts) & [`frontend/src/services/aiWorkflowApi.ts`](../../frontend/src/services/aiWorkflowApi.ts)

---

## 3. Vị trí thư mục & Danh sách File cần code (`SCRUM-36`, `SCRUM-56` & `SCRUM-46`)

### 3.1. Backend Module Ticket (`backend/src/main/java/vn/edu/hcmus/helpdesk/ticket/`)
- **`domain/`**:
  - `Ticket.java` (JPA Entity bảng `tickets` với `@Version private long version;` — có các phương thức theo Mục 3.3.2: `createNew`, `applyTransition`, `assignToAgent`, `resumeOnCustomerReply`, `canAcceptMessage`)
  - `TicketMessage.java` (JPA Entity bảng `ticket_messages` — `createPublic`, `createInternalNote`)
  - `TicketEvent.java` (JPA Entity bảng `ticket_events` — `record(...)`)
- **`infrastructure/`**:
  - `TicketRepository.java`, `TicketMessageRepository.java`, `TicketEventRepository.java`
- **`application/`**:
  - `TicketApplicationService.java` (implements `TicketContextProvider`: xử lý `createTicket`, `listTickets`, `getTicket`, `claimTicket`, `assignTicket`, `transitionTicket`, `addMessage`, `listMessages`, `listEvents` + 3 hàm của `TicketContextProvider`: `getForSuggestion`, `lockTicket`, `appendSuggestionReply`).
- **`api/`**:
  - `TicketController.java` (`/api/v1/tickets`: `POST`, `GET`, `GET /{id}`, `POST /{id}/claim`, `PATCH /{id}/assignment`, `POST /{id}/transitions`, `GET /{id}/messages`, `GET /{id}/events`).
  - ⚠️ **LƯU Ý QUAN TRỌNG:** **KHÔNG** đặt `POST /api/v1/tickets/{id}/messages` trong `TicketController`! Route đó thuộc về `WorkflowController` bên dưới để giữ chiều phụ thuộc 1 chiều (DAG) theo Hình 3.3a & 3.3c Template 2.

### 3.2. Backend Module Workflow (`backend/src/main/java/vn/edu/hcmus/helpdesk/workflow/` — `SCRUM-56`)
- **`application/ApplySuggestionWorkflowService.java`**:
  - `sendPublicReplyFromSuggestion(ActorPrincipal actor, UUID ticketId, UUID suggestionId, String editedBody)`:
    - Trong 1 `@Transactional` duy nhất, thực hiện **đúng thứ tự khóa cố định**:
      1. `ticketContextProvider.lockTicket(ticketId, actor)`
      2. `aiSuggestionCommandPort.lockGenerated(suggestionId, ticketId)`
      3. `TicketMessageDto msg = ticketContextProvider.appendSuggestionReply(ticketId, actor, suggestionId, editedBody, now)`
      4. `aiSuggestionCommandPort.markApplied(suggestionId, now)`
      5. Trả về `msg`.
  - `discardSuggestion(ActorPrincipal actor, UUID suggestionId)`: gọi `aiSuggestionCommandPort.discard(suggestionId, actor)`.
- **`api/WorkflowController.java`**:
  - `POST /api/v1/tickets/{id}/messages`:
    - Nếu `request.suggestionId() == null` $\to$ gọi `ticketApplicationService.addMessage(...)`
    - Nếu `request.suggestionId() != null` $\to$ gọi `applySuggestionWorkflowService.sendPublicReplyFromSuggestion(...)`
  - `POST /api/v1/ai-suggestions/{id}/discard`: gọi `applySuggestionWorkflowService.discardSuggestion(...)`.

### 3.3. Frontend (`frontend/src/features/`)
- **Cổng Khách hàng (`frontend/src/features/customer/CustomerPortal.tsx`):**
  - Màn hình **`C01..C07`** (Danh sách, Tạo yêu cầu `C02`, Chi tiết `C03`, Đã giải quyết `C04` với 2 nút *Xác nhận đóng* & *Mở lại* gửi kèm `version`, Đã đóng `C05` chỉ đọc) kết nối với `ticketApi`.
- **Không gian Nhân viên & Quản trị yêu cầu (`frontend/src/features/ticket/`):**
  - Màn hình **`A01`, `A06`** (Hàng đợi OPEN, bấm Nhận xử lý gửi `{ version }`, nếu lỗi `409` hiện hộp thoại xung đột `A06`), **`A02`, `A03-Internal`, `A07`** (2 tab tách biệt *Trả lời khách hàng* vs *Ghi chú nội bộ*, timeline `TicketEvent`), và **`D01`, `D01-Phân công`, `D-Detail`** cho Admin.

### 3.4. Kiểm thử tự động (`backend/src/test/java/vn/edu/hcmus/helpdesk/ticket/` — `SCRUM-46`)
- `TC-CON-01 / TC-CON-02`: 2 luồng Agent cùng gọi `POST /api/v1/tickets/{id}/claim` (hoặc `PATCH /assignment`, `POST /transitions`) với cùng `version`: đúng 1 luồng `200 OK` (`version` tăng lên 1), luồng còn lại nhận `409 Conflict` (`TICKET_ALREADY_CLAIMED` / `TICKET_VERSION_CONFLICT`).
- `TC-TK-01..06`: Kiểm tra máy trạng thái 5 bước, Customer gửi tin nhắn khi `WAITING_CUSTOMER` tự động chuyển về `IN_PROGRESS`, và Customer tuyệt đối không nhìn thấy tin nhắn `INTERNAL`.
