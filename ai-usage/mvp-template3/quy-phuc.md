# Nhật ký sử dụng AI — Code MVP & Template 3 (Lê Quý Phúc - `24120121`)

> Ghi nhận các phiên làm việc với AI phục vụ cài đặt mã nguồn MVP & kiểm thử Template 3.
> Mỗi phiên ghi đủ 7 trường: Thời gian, Tác giả, Công cụ/Model, Prompt đã khử dữ liệu nhạy cảm, Nội dung AI tạo, Nội dung tự kiểm chứng & hiệu chỉnh, Minh chứng/Commit.


## Phiên 1 — Chuyển AI Copilot sang bộ khung chung (`SCRUM-38`, `SCRUM-48`)

- **Thời gian:** 01/12/2026
- **Tác giả:** Lê Quý Phúc
- **Công cụ/Model:** Claude Code (Claude Opus 5.5)
- **Prompt (đã khử dữ liệu nhạy cảm):** "Đọc `task/mvp-template3/quy-phuc.md` và bộ khung trên `main` (ports, Flyway V1–V5, `aiWorkflowApi`). Chuyển phần RAG Copilot đã làm trước đó sang cấu trúc `ai/domain|infrastructure|application|api`, dùng `TicketContextProvider`, `KnowledgeRetriever`, `AISuggestionCommandPort` có sẵn, không tạo trùng lớp ở `common/` hay module khác; viết test TC-AI; nối panel Copilot ở frontend vào `aiWorkflowApi`."
- **Nội dung AI tạo:**
  - Backend: entity `AISuggestion`, `AISuggestionSource` (bản chụp nguồn); `AISuggestionRepository` (khóa `PESSIMISTIC_WRITE`); `LLMChatProviderPort` với `MockLLMProviderAdapter`/`LiveLLMProviderAdapter`; `AISuggestionApplicationService` (gọi LLM ngoài transaction, kiểm chứng `chunkId` trích dẫn, kiểm tra lại version phiếu và trạng thái công bố của nguồn, `INSUFFICIENT_EVIDENCE` không gọi LLM); `AISuggestionController`.
  - Test: `AISuggestionApplicationServiceTest`, `AISuggestionTest`, `LiveLLMProviderAdapterTest`, `AISuggestionPostgresTest` (TC-AI-05 bản chụp còn sau khi tài liệu bị lưu trữ, TC-AI-07 hai lần áp dụng đồng thời).
  - Frontend: `useCopilot`, `AISuggestionCard` (A03, A05, A-AIError, A-DiscardConfirm, A11), `CitationModal`, nối vào `TicketWorkspace`.
- **Nội dung tự kiểm chứng & hiệu chỉnh:**
  - Chạy `mvn verify` bằng JDK 21 với PostgreSQL pgvector giống CI: 21 test đạt; Hibernate `validate` khớp schema V4.
  - Thử gỡ `@Lock` khỏi repository: test TC-AI-07 thất bại như mong đợi, xác nhận test thật sự kiểm tra khóa; sau đó khôi phục.
  - Sửa test Postgres để dùng bean Spring thật (lần đầu tạo service bằng `new` nên `@Transactional` không có hiệu lực).
  - Chạy giao diện bằng Playwright với API giả lập: kiểm tra A05, A03, xem nguồn, chèn vào phản hồi có xác nhận ghi đè, bỏ gợi ý, lịch sử, trạng thái lỗi; sửa bố cục khi panel mở làm cột chi tiết phiếu bị ép hẹp.
  - Không thêm migration V6–V8 của bản cũ; mã lỗi riêng chỉ lưu ở cột `error_code`, phản hồi API dùng `ErrorCode` chung.
- **Minh chứng/Commit:** backend `257431e`..`65f764b`, test `ba92f75`..`bfa3a51`, frontend `79d5768`..`33f4d5a` (16 commit); PR #21, nhánh `feat/ai-copilot`.
