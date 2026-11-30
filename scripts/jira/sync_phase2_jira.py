#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""Synchronize all Phase 2 (Template 2, Code MVP P0, QA & Template 3) Jira Cloud issues:
- Updates duedate, summary, and richly structured ADF description (aligned 100% with submitted Template 1 & Template 2)
- Highlights key architectural adjustments, shared conventions, and alignment checkpoints for each member
- Transitions completed Template 2 & foundation tasks (SCRUM-24, SCRUM-55, SCRUM-60, SCRUM-62, SCRUM-42, SCRUM-43, SCRUM-44) to Done
- Updates active Sprint 38 endDate & goal to cover the Dec 03–12 MVP & Template 3 milestones.
"""
import base64
import json
import os
import urllib.error
import urllib.request
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
ENV_FILE = ROOT / '.env'


def load_env() -> dict:
    env = dict(os.environ)
    if ENV_FILE.exists():
        for line in ENV_FILE.read_text(encoding='utf-8').splitlines():
            line = line.strip()
            if line and not line.startswith('#') and '=' in line:
                k, v = line.split('=', 1)
                env[k.strip()] = v.strip().strip('"').strip("'")
    return env


def adf_doc(blocks: list) -> dict:
    return {'version': 1, 'type': 'doc', 'content': blocks}


def adf_h3(text: str) -> dict:
    return {
        'type': 'heading',
        'attrs': {'level': 3},
        'content': [{'type': 'text', 'text': text}],
    }


def adf_p(text: str, bold_prefix: str = None) -> dict:
    content = []
    if bold_prefix:
        content.append({'type': 'text', 'text': bold_prefix, 'marks': [{'type': 'strong'}]})
    if text:
        content.append({'type': 'text', 'text': text})
    return {'type': 'paragraph', 'content': content or [{'type': 'text', 'text': ''}]}


def adf_bullets(items: list) -> dict:
    list_items = []
    for item in items:
        if isinstance(item, tuple):
            prefix, rest = item
            p = adf_p(rest, bold_prefix=prefix)
        else:
            p = adf_p(item)
        list_items.append({'type': 'listItem', 'content': [p]})
    return {'type': 'bulletList', 'content': list_items}


ISSUES_CONFIG = {
    'SCRUM-24': {
        'summary': '[Luồng 1 - Template 2] Thiết kế phần mềm (Hạn nội bộ 26/11, hạn trường 28/11 — ĐÃ HOÀN THÀNH)',
        'duedate': '2026-11-28',
        'mark_done': True,
        'description': adf_doc([
            adf_h3('1. Trạng thái tổng thể (ĐÃ HOÀN THÀNH & NỘP TRƯỜNG)'),
            adf_bullets([
                ('Gói nộp chính thức: ', 'reports/template2/4.zip (gồm 3 thư mục chuẩn: report/, ai-usage/, git-contributions/), đã vượt qua 6/6 bài kiểm toán độc lập và hợp nhất vào nhánh main (commit 84b5b12).'),
                ('Báo cáo thiết kế (84 trang): ', 'reports/template2/report/Report.pdf và report.md kèm 26 hình ảnh (10 sơ đồ EER, Cây phân rã, Kiến trúc 3-Tier/Modular Monolith, 5 Class Diagrams 2000px, Physical ERD, Screen Flow + 16 màn hình Figma ver3).'),
                ('Nhật ký AI & Lịch sử Git: ', 'Tổng hợp 19 phiên sử dụng AI (T2-01..T2-19) và 21+ commits của 4 thành viên theo đúng định dạng chuẩn Template 1.'),
            ]),
        ]),
    },
    'SCRUM-55': {
        'summary': '[Template 2] Commit Markdown/Minh chứng cá nhân lên GitHub & Tổng hợp chốt bản nộp (ĐÃ HOÀN THÀNH)',
        'duedate': '2026-11-26',
        'mark_done': True,
        'description': adf_doc([
            adf_h3('1. Kết quả thực hiện (DONE)'),
            adf_bullets([
                ('Hợp nhất 4 nhánh thành viên: ', 'docs/t2-binh (PR #18), docs/t2-giaphuc (PR #20), docs/t2-lam (PR #19), docs/t2-quy-phuc (PR #17) vào nhánh merge-template2 và merge lên main.'),
                ('Đóng gói chuẩn Template 1: ', 'Tạo scripts/package_template2.py, xuất reports/template2/4.zip (SHA-256 đã kiểm chứng) và lưu trữ toàn bộ nguồn cá nhân trong reports/template2/sources/.'),
            ]),
        ]),
    },
    'SCRUM-60': {
        'summary': '[Template 2] Mục 4.1 Sơ đồ dữ liệu (ERD) & Mục 4.2 Đặc tả dữ liệu khớp Flyway V1-V5 (ĐÃ HOÀN THÀNH)',
        'duedate': '2026-11-23',
        'mark_done': True,
        'description': adf_doc([
            adf_h3('1. Kết quả bàn giao (DONE)'),
            adf_bullets([
                ('Sơ đồ Physical ERD (Hình 4.1): ', 'reports/template2/report/assets/diagrams/physical-erd.png (6000x4090) & physical-erd.drawio mô tả 10 bảng P0 trên PostgreSQL 16 + pgvector.'),
                ('Đặc tả dữ liệu (Bảng 4.1–4.12): ', 'Đồng bộ 100% với 5 file Flyway V1–V5 (vector(768) theo DEC-06, tách FK source_suggestion_id sang V5 kèm partial unique index idx_msg_source_suggestion_unique).'),
            ]),
        ]),
    },
    'SCRUM-62': {
        'summary': '[Template 2] Review chéo toàn diện trực tiếp trên Google Doc chung & đối soát nhất quán (ĐÃ HOÀN THÀNH)',
        'duedate': '2026-11-24',
        'mark_done': True,
        'description': adf_doc([
            adf_h3('1. Kết quả đối soát nhất quán (DONE)'),
            adf_bullets([
                ('Rà soát & xử lý 15 điểm nhất quán + 8 bình luận review chéo: ', 'Đồng bộ 4 Module nghiệp vụ + 1 gói điều phối Workflow (DAG một chiều), làm sạch thuộc tính vật lý khỏi bảng EER 2.3.1, thống nhất gemini-embedding-2 (768 chiều) và đồng bộ chữ ký phương thức giữa Hình 3.3a..e với Bảng 3.3.1..3.3.4.'),
            ]),
        ]),
    },
    'SCRUM-44': {
        'summary': '[Schema] Flyway Baseline Migrations V1-V5 khớp Thiết kế dữ liệu Template 2 (ĐÃ HOÀN THÀNH)',
        'duedate': '2026-11-30',
        'mark_done': True,
        'description': adf_doc([
            adf_h3('1. Kết quả bàn giao trên nhánh main (Commit 1257f98 — DONE)'),
            adf_bullets([
                ('V1__init_identity.sql: ', 'Bảng users (idx_users_email_lower trên LOWER(email), CHECK role IN CUSTOMER/AGENT/ADMIN) và auth_sessions (UNIQUE refresh_token_hash).'),
                ('V2__init_ticketing.sql: ', 'Bảng tickets (version BIGINT DEFAULT 0, 5 trạng thái, priority LOW/NORMAL/HIGH), ticket_messages (source_suggestion_id UUID NULL), ticket_events (JSONB old_value/new_value).'),
                ('V3__init_knowledge.sql: ', 'CREATE EXTENSION IF NOT EXISTS vector; bảng knowledge_documents (size_bytes <= 10485760, status != ARCHIVED OR published = FALSE), knowledge_ingestion_jobs (idx_ingestion_one_active_job WHERE status IN PENDING/RUNNING), knowledge_chunks (embedding vector(768) NOT NULL).'),
                ('V4__init_ai.sql: ', 'Bảng ai_suggestions (5 trạng thái) và ai_suggestion_sources (document_title_snapshot, excerpt_snapshot, page_number_snapshot).'),
                ('V5__add_ticket_message_suggestion_fk.sql: ', 'ALTER TABLE ticket_messages ADD CONSTRAINT fk_ticket_messages_source_suggestion + UNIQUE INDEX idx_msg_source_suggestion_unique WHERE source_suggestion_id IS NOT NULL.'),
            ]),
            adf_h3('2. Lưu ý bắt buộc cho cả 4 thành viên'),
            adf_bullets([
                ('Cấm sửa đè V1–V5: ', 'Tuyệt đối không sửa trực tiếp nội dung V1–V5 sau khi đã merge để tránh lỗi Flyway checksum mismatch. Nếu cần tinh chỉnh khi code, phải báo Trưởng nhóm (Bình) và Lãm để thống nhất.'),
            ]),
        ]),
    },
    'SCRUM-42': {
        'summary': '[Contract] Chốt OpenAPI Spec, DTO Ports & Error Codes giữa 4 module (ĐÃ HOÀN THÀNH)',
        'duedate': '2026-11-30',
        'mark_done': True,
        'description': adf_doc([
            adf_h3('1. Kết quả bàn giao trên nhánh main (Commit 1257f98 — DONE)'),
            adf_bullets([
                ('UserPrincipalPort (identity.port): ', 'loadActiveActor(UUID userId) : ActorPrincipal — gọi bởi JwtAuthenticationFilter ở mọi request.'),
                ('TicketContextProvider (ticket.port): ', 'getForSuggestion(ticketId, actor), lockTicket(ticketId, actor), appendSuggestionReply(ticketId, actor, suggestionId, editedBody, now) kèm TicketContext (chỉ chứa tin PUBLIC) và TicketMessageDto.'),
                ('KnowledgeRetriever & EmbeddingProvider (knowledge.port): ', 'search(queryText, actor, limit, minSimilarity), areChunksStillPublishable(chunkIds) và embed(text) : EmbeddingResult (768 chiều).'),
                ('AISuggestionCommandPort (ai.port): ', 'lockGenerated(suggestionId, ticketId), markApplied(suggestionId, now), discard(suggestionId, actor) kèm AISuggestionDto.'),
            ]),
            adf_h3('2. Điểm đã thống nhất theo Template 2 cần tuân thủ'),
            adf_bullets([
                ('Chiều phụ thuộc một chiều (DAG): ', 'Module Ticket và Module AI tuyệt đối không import lẫn nhau và không import gói workflow. Gói workflow đứng ở tầng điều phối gọi xuống TicketContextProvider và AISuggestionCommandPort.'),
            ]),
        ]),
    },
    'SCRUM-43': {
        'summary': '[CI] Cấu hình GitHub Actions build Backend + PostgreSQL test + Frontend Vite (ĐÃ HOÀN THÀNH)',
        'duedate': '2026-11-24',
        'mark_done': True,
        'description': adf_doc([
            adf_h3('1. Kết quả bàn giao (PR #16 — DONE)'),
            adf_bullets([
                ('Workflow .github/workflows/ci.yml: ', 'Tự động khởi chạy service container pgvector/pgvector:pg16, kiểm tra extension vector, chạy ./mvnw verify (Java 21) và npm ci && npm run build (Node 22) trên mọi Pull Request.'),
            ]),
        ]),
    },
    'SCRUM-22': {
        'summary': '[Luồng 2 - Code MVP P0] Triển khai mã nguồn MVP & Crawler Đồ điện tử (Hạn Code 04-05/12 | Freeze 08/12)',
        'duedate': '2026-12-08',
        'mark_done': False,
        'description': adf_doc([
            adf_h3('1. Lộ trình điều chỉnh chính thức (Cập nhật ngày 30/11/2026)'),
            adf_bullets([
                ('30/11 (Đã xong): ', 'Hoàn tất nộp Template 2, merge Flyway V1–V5 (SCRUM-44) và bộ Public Ports liên module (SCRUM-42) lên nhánh main.'),
                ('03/12: ', 'Hoàn tất Crawl bộ dữ liệu FAQ + Chính sách bảo hành/đổi trả Đồ điện tử & cài đặt EmbeddingProvider 768 chiều (SCRUM-51 — Lãm).'),
                ('04/12: ', 'Hoàn tất Code Backend + Frontend Figma ver3 cho Module Identity (SCRUM-35 — Bình) và Module Ticket (SCRUM-36 — Gia Phúc).'),
                ('05/12: ', 'Hoàn tất Code Backend + Frontend Figma ver3 cho Module Knowledge Base (SCRUM-37 — Lãm), Module AI Copilot (SCRUM-38 — Quý Phúc) và Module Workflow (SCRUM-56 — Gia Phúc).'),
                ('07/12: ', 'Hoàn tất bộ Unit & Integration Tests tự động cho cả 4 phân hệ (SCRUM-45, SCRUM-46, SCRUM-47, SCRUM-48).'),
                ('08/12: ', 'Tổng hợp QA 4 phân hệ (SCRUM-39), Clean Docker Smoke Test + Seed Đồ điện tử (SCRUM-49), Kiểm thử E2E toàn luồng & CHỐT CODE FREEZE MVP P0 (SCRUM-40).'),
            ]),
            adf_h3('2. Các nguyên tắc kiến trúc & thiết kế bắt buộc đồng bộ với Template 1 & Template 2'),
            adf_bullets([
                ('Phạm vi P0 vs P1 (PLANNED): ', 'Không cài đặt 3 Use Case P1 (UC-16 Đặt lại mật khẩu qua email, UC-17 Thống kê ticket D03, UC-19 Đánh giá gợi ý AI hữu ích/không hữu ích) và không làm chức năng đổi mức ưu tiên ticket (priority mặc định là NORMAL). Trên UI ver3 nếu có tab/màn hình P1 thì hiển thị nhãn PLANNED (P1) đúng thiết kế.'),
                ('Chuẩn Error Envelope: ', 'Mọi lỗi HTTP 400, 401, 403, 404, 409, 413, 415, 429, 502, 504 đều trả về ErrorEnvelope chuẩn đã dựng sẵn trong common.error.'),
            ]),
        ]),
    },
    'SCRUM-51': {
        'summary': '[Crawler & Embedding] Crawl bộ dữ liệu FAQ + Policy Đồ điện tử & Chốt EmbeddingProvider (Hạn: 03/12)',
        'duedate': '2026-12-03',
        'mark_done': False,
        'description': adf_doc([
            adf_h3('1. Mục tiêu & Phạm vi (Hạn chót mới: 03/12/2026)'),
            adf_bullets([
                ('Thu thập bộ dữ liệu Đồ điện tử (Consumer Electronics): ', 'Viết script tại crawler/scripts/ và lưu bộ tài liệu sạch (.md, .txt, .pdf <= 10 MiB) tại crawler/corpus/electronics-faq-policy/ bao phủ: Chính sách bảo hành Tivi/Tủ lạnh/Máy giặt/Điện thoại, Chính sách đổi trả 7–30 ngày, Hướng dẫn xử lý lỗi thường gặp (VD: TV không lên nguồn, TV mất tiếng khi cắm HDMI, tủ lạnh không đông đá...).'),
                ('Cài đặt EmbeddingProvider (knowledge.port.EmbeddingProvider): ', 'Thực thi interface EmbeddingProvider đã có trên main (trả về EmbeddingResult gồm model, dimension = 768, float[] vector).'),
            ]),
            adf_h3('2. Các điểm cần lưu ý, cân nhắc & thống nhất với nhóm (Theo Template 2 Mục 3.1.7, 3.3.3 & 4.2)'),
            adf_bullets([
                ('Quyết định DEC-06 (768 chiều): ', 'Cột knowledge_chunks.embedding trong V3__init_knowledge.sql đã chốt cứng là vector(768) NOT NULL theo mô hình Google gemini-embedding-2 (768 chiều).'),
                ('Hai chế độ AI_MODE (live vs mock): ', 'Bắt buộc cài đặt 2 Adapter theo Strategy Pattern: (1) LiveEmbeddingProviderAdapter gọi Gemini Embedding API trả vector 768 chiều; (2) MockEmbeddingProviderAdapter sinh vector 768 chiều tất định (deterministic hash-based normalized vector) để chạy Unit/Integration Test và GitHub Actions CI mà không tốn quota hay phụ thuộc mạng ngoài. Không trộn vector của chế độ mock và live trong cùng một kho dữ liệu khi demo.'),
                ('Đồng bộ với Quý Phúc (SCRUM-38 & SCRUM-54): ', 'Bộ tài liệu trong crawler/corpus/electronics-faq-policy/ phải khớp với các ví dụ trên giao diện Figma ver3 (như phiếu HD-1048 TV không lên nguồn sau 3 tuần sử dụng, mất tiếng HDMI, đổi trả trong 7 ngày) để khi Quý Phúc làm bộ >= 30 câu hỏi đánh giá AI (SCRUM-54) có sẵn căn cứ trích dẫn chuẩn.'),
            ]),
            adf_h3('3. Tiêu chí hoàn thành (DoD) & Vị trí nộp'),
            adf_bullets([
                ('Mã nguồn & dữ liệu: ', 'crawler/scripts/, crawler/corpus/electronics-faq-policy/ (tối thiểu 10–15 tài liệu chính sách/FAQ Đồ điện tử chất lượng cao), backend/.../knowledge/infrastructure/embedding/.'),
                ('Nhật ký AI: ', 'Cập nhật phiên làm việc vào ai-usage/mvp-template3/lam.md.'),
            ]),
        ]),
    },
    'SCRUM-35': {
        'summary': '[Code Identity] API Auth JWT, Refresh Rotation, RBAC & Giao diện Identity Figma ver3 (Hạn: 04/12)',
        'duedate': '2026-12-04',
        'mark_done': False,
        'description': adf_doc([
            adf_h3('1. Mục tiêu & Phạm vi (Hạn chót mới: 04/12/2026 — Phụ trách: Ngô Viết Thanh Bình)'),
            adf_bullets([
                ('Backend Module Identity (UC-01, UC-02, UC-03, UC-04): ', 'Cài đặt đầy đủ các lớp đã đặc tả tại Mục 3.3.1 và Hình 3.3b của Template 2 trong gói vn.edu.hcmus.helpdesk.identity: thực thể User (bảng users), AuthSession (bảng auth_sessions), AuthController (/api/v1/auth), UserController (/api/v1/users), AdminAgentController (/api/v1/admin/agents), AuthApplicationService, UserApplicationService và thực thi UserPrincipalPort.'),
                ('Frontend Giao diện Identity & Quản trị Nhân viên (Figma ver3): ', 'Cài đặt các màn hình I01 (Đăng nhập — node 113:4387), I02 (Đăng ký Customer — node 114:4766), I03 (Hồ sơ Customer — node 113:3580), I04 (Hồ sơ Agent/Admin — node 113:3461), D02 (Danh sách Nhân viên, Tạo mới D02-Thêm, Khóa tài khoản D02-Vô hiệu hóa — node 112:2142, 112:2985, 112:2883).'),
            ]),
            adf_h3('2. Các điểm cần điều chỉnh, cân nhắc & thống nhất tuyệt đối với Template 1 & Template 2'),
            adf_bullets([
                ('Chống leo thang đặc quyền khi đăng ký (UC-01 / BR-01): ', 'API POST /api/v1/auth/register chỉ dùng User.createCustomer(...) gán cứng role = CUSTOMER và enabled = true, bỏ qua hoặc từ chối mọi trường role từ phía client. Email phải chuẩn hóa lowercase trước khi kiểm tra trùng và lưu (khớp idx_users_email_lower).'),
                ('Xác nhận mật khẩu (confirmPassword — Comment review #5 trên Template 2): ', 'Biểu mẫu I02 (Đăng ký) và I03/I04 (Đổi mật khẩu) kiểm tra confirmPassword khớp mật khẩu mới trước khi gửi; nếu không khớp thì báo lỗi ngay trên form và không gọi API. Nếu mật khẩu hiện tại sai khi đổi mật khẩu, API PUT /api/v1/users/me/password trả HTTP 400 (hiển thị biến thể I04-Lỗi 115:531).'),
                ('Refresh Token Rotation & HttpOnly Cookie (UC-02): ', 'Access Token JWT có hạn 15 phút (900s); Refresh Token có hạn 7 ngày (604800s) đặt trong HttpOnly Cookie và lưu bản băm SHA-256 trong bảng auth_sessions. Khi gọi POST /api/v1/auth/refresh, AuthApplicationService.rotateRefreshSession(...) thực thi trong 1 giao dịch nguyên tử: thu hồi phiên cũ (revoked_at = now) và tạo phiên mới.'),
                ('Thu hồi phiên tức thời khi khóa Agent (UC-04 / BR-16): ', 'Khi Admin gọi PATCH /api/v1/admin/agents/{id}/enabled với enabled = false, UserApplicationService.setEnabled(...) phải đồng thời thu hồi toàn bộ AuthSession đang mở của Agent đó trong cùng giao dịch. Ở mọi request tiếp theo, JwtAuthenticationFilter gọi UserPrincipalPort.loadActiveActor(userId) thấy enabled = false sẽ từ chối ngay với HTTP 403 ACCOUNT_DISABLED (kể cả khi Access JWT vẫn còn hạn 15 phút).'),
                ('Khởi tạo tài khoản Admin ban đầu (Bảng Flyway V1): ', 'Tài khoản System Administrator đầu tiên được khởi tạo qua cấu hình biến môi trường bảo mật của máy chủ khi khởi động (DataInitializer đọc ADMIN_EMAIL / ADMIN_PASSWORD), không hard-code mật khẩu thô trong SQL migration.'),
                ('Phạm vi P1 (UC-16 Đặt lại mật khẩu): ', 'Bảng password_reset_tokens thuộc V6+ (PLANNED P1), không cài đặt trong phạm vi P0.'),
            ]),
        ]),
    },
    'SCRUM-36': {
        'summary': '[Code Ticket] State Machine, Claim Lock 409, Chat Public/Internal & Giao diện Ticket Figma ver3 (Hạn: 04/12)',
        'duedate': '2026-12-04',
        'mark_done': False,
        'description': adf_doc([
            adf_h3('1. Mục tiêu & Phạm vi (Hạn chót mới: 04/12/2026 — Phụ trách: Phan Gia Phúc)'),
            adf_bullets([
                ('Backend Module Ticket (UC-05..UC-10): ', 'Cài đặt đầy đủ các lớp tại Mục 3.3.2 và Hình 3.3c của Template 2 trong gói vn.edu.hcmus.helpdesk.ticket: thực thể Ticket (bảng tickets), TicketMessage (bảng ticket_messages), TicketEvent (bảng ticket_events), TicketController (/api/v1/tickets), TicketApplicationService và thực thi cổng TicketContextProvider.'),
                ('Frontend Giao diện Customer Portal, Agent Workspace & Admin Tickets (Figma ver3): ', 'Ghép UI C01..C05 (Danh sách yêu cầu, Tạo yêu cầu C02, Chi tiết & hội thoại C03, Xác nhận đóng/mở lại C04, Đã đóng C05), A01..A07 (Hàng đợi & Nhận xử lý A01, Xung đột nhận A06, Chi tiết xử lý A02, Ghi chú nội bộ A03-Internal, Chờ khách A07) và D01 / D01-Phân công / D-Detail.'),
            ]),
            adf_h3('2. Các điểm cần điều chỉnh, cân nhắc & thống nhất tuyệt đối theo Template 2 đã chốt'),
            adf_bullets([
                ('Tách route gửi tin nhắn sang WorkflowController (Hình 3.3a & 3.3c — Quan trọng): ', 'Theo đúng thiết kế đã chốt ở Mục 3.3.2 & 3.3.4: TicketController tiếp nhận các thao tác nội bộ (tạo phiếu, danh sách, chi tiết, claim, assign, đọc tin nhắn, chuyển trạng thái, đọc lịch sử sự kiện). Riêng endpoint POST /api/v1/tickets/{id}/messages được đặt tại WorkflowController: nếu suggestionId == null (tin soạn tay) thì gọi TicketApplicationService.addMessage(...); nếu suggestionId != null thì gọi ApplySuggestionWorkflowService.sendPublicReplyFromSuggestion(...) để giữ đồ thị phụ thuộc một chiều (DAG).'),
                ('Truyền version và xử lý xung đột HTTP 409 (Comment review #6 trên Template 2): ', 'Cả 3 thao tác thay đổi cạnh tranh gồm: (1) Agent nhận ticket POST /api/v1/tickets/{id}/claim, (2) Admin phân công/chuyển giao PATCH /api/v1/tickets/{id}/assignment ({assignedAgentId, version}), và (3) Chuyển trạng thái POST /api/v1/tickets/{id}/transitions ({action, version}) đều kiểm tra Optimistic Locking (@Version version). Nếu version đã thay đổi hoặc đã có người nhận trước, trả về HTTP 409 TICKET_VERSION_CONFLICT (trên UI hiện hộp thoại A06 và tải lại danh sách/phiếu).'),
                ('Máy trạng thái 5 bước & Tự động chuyển trạng thái khi nhắn tin: ', 'Khi tạo ticket mới (POST /api/v1/tickets): tạo Ticket (OPEN, priority = NORMAL), tạo TicketMessage PUBLIC đầu tiên chứa description và ghi TicketEvent TICKET_CREATED trong cùng 1 transaction. Khi ticket đang ở WAITING_CUSTOMER mà Customer gửi tin nhắn PUBLIC mới, tự động chuyển về IN_PROGRESS (resumeOnCustomerReply) và ghi sự kiện STATUS_CHANGED. Khi ticket ở RESOLVED hoặc CLOSED, chặn gửi thêm tin nhắn (BR-07).'),
                ('Cô lập tuyệt đối Ghi chú nội bộ (INTERNAL): ', 'Customer chỉ được gửi và xem tin nhắn PUBLIC. Khi truy vấn GET /api/v1/tickets/{id}/messages cho Customer hoặc khi trích ngữ cảnh qua TicketContextProvider.getForSuggestion(...), bắt buộc lọc cứng visibility = PUBLIC ở tầng truy vấn.'),
                ('Phạm vi P1 (Đổi mức ưu tiên & Thống kê UC-17): ', 'Trong P0, mọi ticket khởi tạo mặc định priority = NORMAL (không hiển thị hay cho chọn mức ưu tiên trên UI theo mục Giới hạn của man-hinh-v3.md). Thao tác updatePriority / sự kiện PRIORITY_CHANGED và AnalyticsController (UC-17, màn hình D03) thuộc phạm vi mở rộng P1.'),
            ]),
        ]),
    },
    'SCRUM-37': {
        'summary': '[Code Knowledge] Ingestion Worker SKIP LOCKED, Chunking, pgvector Search & UI KB Figma ver3 (Hạn: 05/12)',
        'duedate': '2026-12-05',
        'mark_done': False,
        'description': adf_doc([
            adf_h3('1. Mục tiêu & Phạm vi (Hạn chót mới: 05/12/2026 — Phụ trách: Nguyễn Đức Lãm)'),
            adf_bullets([
                ('Backend Module Knowledge (UC-11, UC-12, UC-13): ', 'Cài đặt đầy đủ các lớp tại Mục 3.3.3 và Hình 3.3d của Template 2 trong gói vn.edu.hcmus.helpdesk.knowledge: thực thể KnowledgeDocument, KnowledgeIngestionJob, KnowledgeChunk; KnowledgeController (/api/v1/knowledge); KnowledgeApplicationService (uploadDocument, searchPublished, publish, archive, retry); KnowledgeIngestionWorker; DocumentParserPort (PdfBoxDocumentParser, PlainTextMarkdownParser); FileStoragePort; và thực thi cổng KnowledgeRetriever.'),
                ('Frontend Giao diện Knowledge Base (Figma ver3): ', 'Cài đặt màn hình K01..K03 (Tìm kiếm ngữ nghĩa K01 node 111:3691, Không có kết quả K02, Chi tiết đoạn/tài liệu K03/K06 node 113:819) và màn hình quản trị K04..K06 (Danh sách sổ tài liệu K04 node 111:4066, Tải lên K05 node 113:693 kèm biến thể lỗi 10MB/sai định dạng, Lưu trữ K04-Lưu trữ / K06-Lưu trữ).'),
            ]),
            adf_h3('2. Các điểm cần điều chỉnh, cân nhắc & thống nhất tuyệt đối theo Template 2 đã chốt'),
            adf_bullets([
                ('Hai trục trạng thái tách biệt trên bảng K04 (Comment review #1 trên Template 2): ', 'Trong bảng knowledge_documents và trên giao diện K04, trạng thái xử lý/lưu trữ (status: UPLOADED, PROCESSING, READY, FAILED, ARCHIVED) và tình trạng công bố (published: true/false) được tách thành 2 cột/badge riêng biệt: cột Xử lý hiển thị Đang xử lý / Sẵn sàng / Thất bại / Lưu trữ (ARCHIVED); cột Công bố hiển thị Đã công bố hoặc Chưa công bố. Ràng buộc bất biến: khi gọi archive(), phải đặt đồng thời status = ARCHIVED, published = false, archivedAt = now (khớp CHECK constraint trong V3).'),
                ('Tải lên bất đồng bộ (HTTP 202 Accepted) & Ranh giới Transaction của Worker: ', 'Request POST /api/v1/knowledge/documents kiểm tra MIME thực tế (PDF/TXT/MD) và dung lượng <= 10 MiB (10,485,760 bytes), lưu tệp vào Private File Storage, tạo bản ghi KnowledgeDocument (UPLOADED) + KnowledgeIngestionJob (PENDING) và trả ngay HTTP 202 mà không gọi AI trong request HTTP. KnowledgeIngestionWorker quét job bằng SELECT ... FOR UPDATE SKIP LOCKED trong transaction ngắn, cấp leaseToken mới và tăng attempts (tối đa maxAttempts = 3); quá trình bóc tách chữ và gọi EmbeddingProvider.embed(...) chạy ngoài DB transaction; trước khi lưu các KnowledgeChunk và cập nhật READY + COMPLETED, phải kiểm tra lại leaseToken vẫn còn hợp lệ.'),
                ('Xử lý PDF scan rỗng & Lưu trữ lịch sử trích dẫn: ', 'Nếu tệp PDF không trích xuất được văn bản (PDF scan ảnh), PdfBoxDocumentParser trả lỗi rõ ràng (failureCode = UNSUPPORTED_SCANNED_PDF) và đánh dấu FAILED. Không xóa cứng (hard delete) các bảng knowledge_chunks đã được ai_suggestion_sources tham chiếu.'),
                ('Hợp đồng KnowledgeRetriever (Hình 3.3a & 3.3d): ', 'Phương thức search(...) phải lọc điều kiện status = READY AND published = true cùng quyền của Actor (Agent/Admin) TRƯỚC mệnh đề ORDER BY embedding <=> query_vec LIMIT k. Phương thức areChunksStillPublishable(chunkIds) kiểm tra toàn bộ chunk được trích dẫn vẫn thuộc tài liệu READY và published = true ngay trước khi Module AI lưu gợi ý.'),
            ]),
        ]),
    },
    'SCRUM-38': {
        'summary': '[Code AI] RAG Pipeline Đồ điện tử, Citation Verification, Abstention & UI Copilot Figma ver3 (Hạn: 05/12)',
        'duedate': '2026-12-05',
        'mark_done': False,
        'description': adf_doc([
            adf_h3('1. Mục tiêu & Phạm vi (Hạn chót mới: 05/12/2026 — Phụ trách: Lê Quý Phúc)'),
            adf_bullets([
                ('Backend Module AI (UC-14, UC-15, UC-18): ', 'Cài đặt đầy đủ các lớp tại Mục 3.3.4 và Hình 3.3a, 3.3e của Template 2 trong gói vn.edu.hcmus.helpdesk.ai: thực thể AISuggestion (bảng ai_suggestions), AISuggestionSource (bảng ai_suggestion_sources); AISuggestionController (POST /api/v1/tickets/{id}/ai-suggestions và GET /api/v1/tickets/{id}/ai-suggestions); AISuggestionApplicationService; LLMChatProviderPort (LiveLLMProviderAdapter & MockLLMProviderAdapter); và thực thi cổng AISuggestionCommandPort.'),
                ('Frontend Giao diện Ngăn Trợ lý AI Copilot (Figma ver3): ', 'Ghép UI ngăn Copilot trên A02 (Chưa tạo gợi ý node 132:5676), A05 (Đang tạo gợi ý node 118:2229), A03 (Có gợi ý & chip trích dẫn nguồn node 111:1700), A-AIError (Lỗi AI node 118:2508), A-DiscardConfirm (Xác nhận bỏ gợi ý node 118:8823), A-ManualAfterDiscard (Tiếp tục soạn thủ công node 118:14515), A11 (Lịch sử gợi ý Agent node 118:6210) và D-AIHistory (Lịch sử gợi ý Admin node 118:10738).'),
            ]),
            adf_h3('2. Các điểm cần điều chỉnh, cân nhắc & thống nhất tuyệt đối theo Template 2 đã chốt'),
            adf_bullets([
                ('Ranh giới Transaction & Dừng sớm khi thiếu căn cứ (INSUFFICIENT_EVIDENCE): ', 'Trong AISuggestionApplicationService.generateSuggestion(actor, ticketId): (1) Mở giao dịch ngắn gọi TicketContextProvider.getForSuggestion(...) để kiểm tra quyền (Agent đang phụ trách hoặc Admin) và đọc hội thoại PUBLIC + ticket.version; (2) Gọi KnowledgeRetriever.search(...) lấy top-k đoạn tri thức Đồ điện tử đã công bố; (3) Nếu không có đoạn nào đạt ngưỡng tương đồng minSimilarity, DỪNG NGAY trước khi gọi LLM, lưu AISuggestion với status = INSUFFICIENT_EVIDENCE, suggestedText = null, modelName = null, citations = [] (trên UI hiện thông báo: "Kho chính sách chưa đủ căn cứ để đề xuất câu trả lời").'),
                ('Chống Prompt Injection, Kiểm chứng Citation & Kiểm tra lại trước khi lưu: ', 'Lời gọi LLMChatProviderPort.generateDraft(...) thực hiện ngoài DB transaction. Khi nhận phản hồi từ LLM, bắt buộc kiểm tra mọi mã nguồn trích dẫn đều nằm trong tập chunkIds đã truy xuất (nếu LLM bịa trích dẫn hoặc timeout thì lưu status = FAILED kèm errorCode an toàn). Ngay trước khi lưu AISuggestion (GENERATED) và các bản chụp AISuggestionSource trong giao dịch ngắn cuối, phải kiểm tra lại quyền/version trên Ticket (nếu version đổi trả HTTP 409) và gọi KnowledgeRetriever.areChunksStillPublishable(chunkIds) để chắc chắn tài liệu nguồn chưa bị Admin lưu trữ trong lúc chờ LLM.'),
                ('Bản chụp nguồn bất biến (Snapshot — BR-12): ', 'Khi lưu AISuggestionSource, sao chép cứng documentTitleSnapshot, excerptSnapshot, pageNumberSnapshot. Khi xem lịch sử gợi ý (UC-18), đọc trực tiếp từ bản chụp này để dù tài liệu gốc sau đó bị ARCHIVED thì lịch sử vẫn hiển thị nguyên vẹn.'),
                ('Phạm vi P1 (UC-19 Đánh giá gợi ý AI): ', 'Bảng ai_suggestion_feedback và nút Hữu ích / Không hữu ích thuộc phạm vi mở rộng P1 (PLANNED), không cài đặt API đánh giá trong P0.'),
            ]),
        ]),
    },
    'SCRUM-56': {
        'summary': '[Workflow] Transaction nguyên tử Apply/Discard AI Suggestion (Human-in-the-loop) (Hạn: 05/12)',
        'duedate': '2026-12-05',
        'mark_done': False,
        'description': adf_doc([
            adf_h3('1. Mục tiêu & Phạm vi (Hạn chót mới: 05/12/2026 — Phụ trách: Phan Gia Phúc)'),
            adf_bullets([
                ('Gói điều phối vn.edu.hcmus.helpdesk.workflow (Hình 3.3a & 3.3c Template 2): ', 'Cài đặt WorkflowController và ApplySuggestionWorkflowService để điều phối giao dịch liên module giữa Ticket và AI mà không tạo phụ thuộc vòng.'),
            ]),
            adf_h3('2. Các điểm kỹ thuật bắt buộc tuân thủ theo Hình 3.3a & Mục 3.3.4 Template 2'),
            adf_bullets([
                ('Hai route tại WorkflowController: ', '(1) POST /api/v1/tickets/{id}/messages (postMessage): nếu request không có suggestionId (tin nhắn/ghi chú soạn tay) thì ủy quyền xuống TicketApplicationService.addMessage(...); nếu có suggestionId (gửi phản hồi từ gợi ý AI theo UC-15) thì gọi ApplySuggestionWorkflowService.sendPublicReplyFromSuggestion(...). (2) POST /api/v1/ai-suggestions/{id}/discard: gọi ApplySuggestionWorkflowService.discardSuggestion(...).'),
                ('Thứ tự khóa cố định chống Deadlock & Race Condition (Hình 3.3a): ', 'Trong sendPublicReplyFromSuggestion(actor, ticketId, suggestionId, editedBody): thực thi trong 1 @Transactional duy nhất theo đúng thứ tự: Bước 1: gọi TicketContextProvider.lockTicket(ticketId, actor) để khóa bản ghi Ticket trước, xác minh quyền phụ trách hiện hành và trạng thái ticket chưa đóng/giải quyết -> Bước 2: gọi AISuggestionCommandPort.lockGenerated(suggestionId, ticketId) để khóa bản ghi gợi ý và xác nhận gợi ý thuộc đúng ticketId và đang ở trạng thái GENERATED (nếu đã APPLIED hoặc DISCARDED thì trả HTTP 409 CONFLICT) -> Bước 3: gọi TicketContextProvider.appendSuggestionReply(...) tạo 1 tin nhắn PUBLIC duy nhất gắn sourceSuggestionId -> Bước 4: gọi AISuggestionCommandPort.markApplied(suggestionId, now) chuyển trạng thái gợi ý sang APPLIED.'),
                ('Luồng hủy bỏ gợi ý (Discard — UC-15): ', 'Trong discardSuggestion(actor, suggestionId): khóa Ticket -> khóa Suggestion ở trạng thái GENERATED -> chuyển trạng thái sang DISCARDED mà không gửi bất kỳ tin nhắn nào cho khách hàng. Trên UI, nếu người xử lý bấm "Tiếp tục soạn thủ công" (A-ManualAfterDiscard), client gỡ suggestionId khỏi bản nháp cục bộ và giữ nguyên văn bản để gửi như tin soạn tay.'),
            ]),
        ]),
    },
    'SCRUM-45': {
        'summary': '[Test Identity] Unit & Integration Test bảo mật Identity, JWT & RBAC (TC-ID-01..06) (Hạn: 07/12)',
        'duedate': '2026-12-07',
        'mark_done': False,
        'description': adf_doc([
            adf_h3('1. Mục tiêu & Phạm vi (Hạn chót mới: 07/12/2026 — Phụ trách: Ngô Viết Thanh Bình)'),
            adf_bullets([
                ('TC-ID-01 (Đăng ký ép role & chuẩn hóa email): ', 'Gửi request đăng ký kèm role = ADMIN hoặc email chữ hoa -> xác nhận tài khoản tạo ra luôn có role = CUSTOMER, email lưu chữ thường, đăng ký trùng email khác hoa/thường bị chặn HTTP 409.'),
                ('TC-ID-02 (Đăng nhập & BCrypt): ', 'Đăng nhập đúng/sai mật khẩu; kiểm tra password_hash trong DB là chuỗi BCrypt, thông báo lỗi đăng nhập chung không làm lộ email nào tồn tại.'),
                ('TC-ID-03 (Refresh Token Rotation & Chống dùng lại token cũ): ', 'Gọi refresh token lần 1 thành công và nhận token mới; dùng lại refresh token cũ gọi lần 2 phải bị từ chối HTTP 401.'),
                ('TC-ID-04 (Thu hồi tức thời khi Admin khóa Agent — BR-16): ', 'Agent đang có Access JWT còn hạn -> Admin gọi PATCH /api/v1/admin/agents/{id}/enabled (false) -> Agent dùng Access JWT đó gọi API ngay lập tức nhận HTTP 403 ACCOUNT_DISABLED và mọi AuthSession bị revoked.'),
                ('TC-ID-05 & TC-ID-06 (RBAC & Hồ sơ cá nhân): ', 'Customer/Agent gọi vào /api/v1/admin/agents bị chặn HTTP 403; đổi mật khẩu sai currentPassword trả HTTP 400.'),
            ]),
        ]),
    },
    'SCRUM-46': {
        'summary': '[Test Ticket] Kiểm thử tranh chấp đồng thời Claim 409 & State Machine (TC-CON-01/02, TC-TK) (Hạn: 07/12)',
        'duedate': '2026-12-07',
        'mark_done': False,
        'description': adf_doc([
            adf_h3('1. Mục tiêu & Phạm vi (Hạn chót mới: 07/12/2026 — Phụ trách: Phan Gia Phúc)'),
            adf_bullets([
                ('TC-CON-01 (Atomic Claim Concurrency trên PostgreSQL thật): ', 'Dùng CountDownLatch bắn đồng thời 2 request POST /api/v1/tickets/{id}/claim từ 2 Agent khác nhau vào cùng 1 ticket OPEN -> bắt buộc đúng 1 request trả 200 OK (assignedAgentId được gán, status = IN_PROGRESS, version tăng lên 1) và 1 request trả HTTP 409 CONFLICT.'),
                ('TC-CON-02 (Optimistic Locking trên Assign & Transition): ', 'Gửi PATCH assignment hoặc POST transitions với version cũ (stale version) -> bị từ chối HTTP 409 TICKET_VERSION_CONFLICT.'),
                ('TC-TK-01..06 (State Machine & Cô lập INTERNAL Note): ', 'Kiểm tra các phép chuyển trạng thái hợp lệ/bất hợp lệ; kiểm tra Customer gọi GET messages hoặc TicketContextProvider.getForSuggestion tuyệt đối không bao giờ thấy tin nhắn INTERNAL.'),
            ]),
        ]),
    },
    'SCRUM-47': {
        'summary': '[Test Knowledge] Kiểm thử Worker Lease/Retry, File Security & Vector Search (TC-KB-01..07) (Hạn: 07/12)',
        'duedate': '2026-12-07',
        'mark_done': False,
        'description': adf_doc([
            adf_h3('1. Mục tiêu & Phạm vi (Hạn chót mới: 07/12/2026 — Phụ trách: Nguyễn Đức Lãm)'),
            adf_bullets([
                ('TC-KB-01 (File Upload Validation): ', 'Từ chối tệp vượt quá 10 MiB (HTTP 413) hoặc sai định dạng MIME/magic bytes (HTTP 415); sanitize originalFilename chống path traversal.'),
                ('TC-KB-02 (Worker Lease Token & Chống Stale Worker ghi đè): ', 'Mô phỏng worker 1 hết hạn lease, worker 2 nhận job với leaseToken mới -> khi worker 1 chạy xong không được phép commit đè kết quả.'),
                ('TC-KB-03 (Retry giới hạn <= 3 lần & PDF Scan rỗng): ', 'Khi lỗi tạm thời, tăng attempts và đặt nextRunAt backoff tối đa 3 lần rồi chuyển FAILED; với PDF scan không có text, chuyển FAILED kèm UNSUPPORTED_SCANNED_PDF.'),
                ('TC-KB-04..07 (Hai trục READY/published & Archive): ', 'Tài liệu READY nhưng published = false không xuất hiện trong KnowledgeRetriever.search; sau khi publish() thì tìm thấy; sau khi archive() thì status = ARCHIVED, published = false, biến mất khỏi tìm kiếm mới nhưng không làm mất snapshot trong ai_suggestion_sources.'),
            ]),
        ]),
    },
    'SCRUM-48': {
        'summary': '[Test AI] Kiểm thử RAG Citation, Abstention & Double-Send Suggestion Race (TC-AI-01..07) (Hạn: 07/12)',
        'duedate': '2026-12-07',
        'mark_done': False,
        'description': adf_doc([
            adf_h3('1. Mục tiêu & Phạm vi (Hạn chót mới: 07/12/2026 — Phụ trách: Lê Quý Phúc)'),
            adf_bullets([
                ('TC-AI-01 (Nhánh thiếu căn cứ INSUFFICIENT_EVIDENCE): ', 'Khi KnowledgeRetriever.search không trả về đoạn tri thức nào đạt ngưỡng -> dừng trước khi gọi LLM, lưu trạng thái INSUFFICIENT_EVIDENCE, suggestedText = null, modelName = null.'),
                ('TC-AI-02 (Fail-closed khi LLM bịa Citation): ', 'Khi Mock LLM trả về chunkId không thuộc danh sách chunk đã truy xuất hoặc tài liệu nguồn vừa bị archive (areChunksStillPublishable = false) -> từ chối lưu gợi ý GENERATED, ghi nhận lỗi an toàn.'),
                ('TC-AI-03 (Chống Double-Send / Apply trùng 1 gợi ý AI hai lần): ', 'Bắn 2 request đồng thời POST /api/v1/tickets/{id}/messages cùng truyền 1 suggestionId -> nhờ thứ tự khóa (Ticket -> Suggestion) và unique partial index idx_msg_source_suggestion_unique, đúng 1 request thành công (201/200, trạng thái APPLIED) và 1 request nhận HTTP 409 CONFLICT.'),
                ('TC-AI-04 (Thu hồi quyền xem lịch sử AI sau khi Reassign): ', 'Sau khi Admin chuyển ticket sang Agent B, Agent A cũ gọi GET /api/v1/tickets/{id}/ai-suggestions hoặc bấm apply/discard gợi ý cũ trên ticket đó phải bị chặn HTTP 403/404.'),
            ]),
        ]),
    },
    'SCRUM-39': {
        'summary': '[QA Coordination] Tổng hợp kết quả chạy test tự động cả 4 phân hệ (Hạn: 08/12)',
        'duedate': '2026-12-08',
        'mark_done': False,
        'description': adf_doc([
            adf_h3('1. Mục tiêu & Phạm vi (Hạn chót mới: 08/12/2026 — Phụ trách: Phan Gia Phúc)'),
            adf_bullets([
                ('Tổng hợp kết quả pass/fail từ 4 bộ test: ', 'TC-ID (SCRUM-45), TC-TK/CON (SCRUM-46), TC-KB (SCRUM-47), TC-AI (SCRUM-48) trên GitHub Actions CI và môi trường PostgreSQL pgvector.'),
                ('Rà soát lỗi tích hợp liên module: ', 'Đảm bảo tất cả các lời gọi qua 5 Public Ports hoạt động trơn tru trước khi đóng băng mã nguồn.'),
            ]),
        ]),
    },
    'SCRUM-49': {
        'summary': '[Ops] Clean Environment Smoke Test & Seed bộ dữ liệu FAQ/Policy Đồ điện tử (Hạn: 08/12)',
        'duedate': '2026-12-08',
        'mark_done': False,
        'description': adf_doc([
            adf_h3('1. Mục tiêu & Phạm vi (Hạn chót mới: 08/12/2026 — Phụ trách: Nguyễn Đức Lãm)'),
            adf_bullets([
                ('Clean Docker Smoke Test: ', 'Kiểm thử chạy mới hoàn toàn từ docker compose down -v && docker compose up, đảm bảo Flyway V1–V5 tạo bảng sạch sẽ không lỗi.'),
                ('Seed dữ liệu mẫu chuẩn cho Demo & Template 3: ', 'Tự động nạp tài khoản mẫu (Admin, 2 Agents, 2 Customers), bộ tài liệu FAQ/Chính sách Đồ điện tử đã công bố (READY & published = true) kèm vector 768 chiều, và các phiếu hỗ trợ mẫu (như HD-1048 TV không lên nguồn, HD-1054 mất tiếng HDMI) để cả nhóm chạy Regression Test và quay Demo.'),
            ]),
        ]),
    },
    'SCRUM-40': {
        'summary': '[Integration] Kiểm thử tích hợp E2E toàn luồng & Code Freeze MVP P0 (Hạn: 08/12)',
        'duedate': '2026-12-08',
        'mark_done': False,
        'description': adf_doc([
            adf_h3('1. Mục tiêu & Phạm vi (Hạn chót mới: 08/12/2026 — Phụ trách: Phan Gia Phúc & Cả nhóm)'),
            adf_bullets([
                ('Kịch bản E2E chuẩn: ', 'Customer đăng ký/đăng nhập -> Tạo ticket bảo hành Đồ điện tử -> Agent xem hàng đợi & Claim ticket -> Admin tải lên & Publish tài liệu chính sách Đồ điện tử -> Agent bấm Tạo gợi ý AI Copilot -> Kiểm tra trích dẫn nguồn -> Chỉnh sửa/Duyệt gửi phản hồi PUBLIC -> Chuyển trạng thái RESOLVED -> Customer xác nhận CLOSED.'),
                ('Chốt Code Freeze MVP P0 (23:59 ngày 08/12): ', 'Khóa nhánh main để lấy bản build ổn định phục vụ đo kiểm thực tế cho báo cáo Template 3.'),
            ]),
        ]),
    },
    'SCRUM-23': {
        'summary': '[Luồng 2 - QA & Eval] Regression Test & Đánh giá RAG Đồ điện tử (09/12 - 10/12)',
        'duedate': '2026-12-10',
        'mark_done': False,
        'description': adf_doc([
            adf_h3('1. Lộ trình điều chỉnh (09/12 – 10/12/2026)'),
            adf_bullets([
                ('Chạy Regression Test thực tế (SCRUM-53 — hạn 10/12): ', 'Thực thi toàn bộ >= 25 ca kiểm thử trên bản Code Freeze, ghi nhận Actual Output và bằng chứng.'),
                ('Đánh giá chất lượng AI RAG trên bộ >= 30 câu hỏi Đồ điện tử (SCRUM-54 — hạn 10/12): ', 'Đo tỷ lệ trích dẫn đúng và tỷ lệ từ chối an toàn (INSUFFICIENT_EVIDENCE) làm phụ lục thực nghiệm cho Template 3.'),
            ]),
        ]),
    },
    'SCRUM-25': {
        'summary': '[Luồng 2 - Template 3] Kiểm thử phần mềm (≥25 ca) & Demo App (Tổng hợp 11/12 | Hạn nộp 12/12)',
        'duedate': '2026-12-12',
        'mark_done': False,
        'description': adf_doc([
            adf_h3('1. Lộ trình hoàn thiện Template 3 (09/12 – 12/12/2026)'),
            adf_bullets([
                ('09/12 (SCRUM-63): ', 'Hoàn thành đặc tả >= 25 Test Cases (5 chức năng chính x 5 ca) theo đúng biểu mẫu Kiểm thử phần mềm.'),
                ('10/12 (SCRUM-53 & SCRUM-54): ', 'Điền kết quả chạy thực tế (Actual Output, Pass/Fail) và bảng đánh giá 30 câu hỏi AI RAG.'),
                ('11/12 (SCRUM-64): ', 'Đóng gói reports/template3/4.zip (report/, ai-usage/, git-contributions/) theo chuẩn Template 1 & Template 2, tổng duyệt Demo App và nộp trường trước hạn 12/12/2026.'),
            ]),
        ]),
    },
    'SCRUM-63': {
        'summary': '[Template 3] Lập Test Plan & Đặc tả ≥25 ca kiểm thử (5 chức năng × 5 ca) (Hạn: 09/12)',
        'duedate': '2026-12-09',
        'mark_done': False,
        'description': adf_doc([
            adf_h3('1. Mục tiêu & Phạm vi (Hạn chót mới: 09/12/2026 — Chủ trì: Phan Gia Phúc + Cả 4 thành viên)'),
            adf_bullets([
                ('Phân bổ >= 25 ca kiểm thử (5 nhóm chức năng cốt lõi x tối thiểu 5–7 ca/người): ', '(1) Thanh Bình: Định danh, Phiên đăng nhập & Quản lý Agent (UC-01..04); (2) Gia Phúc: Vòng đời Ticket, Concurrency Claim & Hội thoại Public/Internal (UC-05..10); (3) Đức Lãm: Tải lên, Ingestion Worker, Công bố/Lưu trữ & Tìm kiếm Tri thức (UC-11..13); (4) Quý Phúc: Sinh gợi ý AI RAG, Kiểm chứng Trích dẫn, Từ chối thiếu căn cứ & Kiểm duyệt gửi/hủy (UC-14, 15, 18).'),
                ('Định dạng chuẩn mỗi Test Case: ', 'Gồm đủ các trường theo biểu mẫu Template 3: Test Case ID, Tên ca kiểm thử, Use Case liên quan (UC-xx), Điều kiện tiên quyết (Pre-conditions), Dữ liệu đầu vào (Input Data cụ thể theo miền Đồ điện tử), Các bước thực hiện (Test Steps), Kết quả mong đợi (Expected Result), Kết quả thực tế (Actual Output) và Trạng thái (PASS/FAIL).'),
            ]),
        ]),
    },
    'SCRUM-53': {
        'summary': '[Template 3 - QA] Chạy Regression Test thực tế & Điền kết quả Actual Output (Hạn: 10/12)',
        'duedate': '2026-12-10',
        'mark_done': False,
        'description': adf_doc([
            adf_h3('1. Mục tiêu & Phạm vi (Hạn chót mới: 10/12/2026 — Phụ trách: Phan Gia Phúc & Cả nhóm)'),
            adf_bullets([
                ('Chạy kiểm thử thực tế trên bản Code Freeze ngày 08/12: ', 'Thực thi từng ca trong >= 25 Test Cases trên ứng dụng thật, ghi nhận chính xác mã phản hồi HTTP, dữ liệu JSON/giao diện thực tế vào cột Actual Output (tuyệt đối trung thực, không bịa số liệu).'),
            ]),
        ]),
    },
    'SCRUM-54': {
        'summary': '[Template 3 - Eval] Đánh giá chất lượng AI RAG trên bộ ≥30 câu hỏi Đồ điện tử có nhãn (Hạn: 10/12)',
        'duedate': '2026-12-10',
        'mark_done': False,
        'description': adf_doc([
            adf_h3('1. Mục tiêu & Phạm vi (Hạn chót mới: 10/12/2026 — Phụ trách: Lê Quý Phúc)'),
            adf_bullets([
                ('Bộ dữ liệu đánh giá (crawler/eval/): ', 'Xây dựng >= 30 câu hỏi hỗ trợ khách hàng lĩnh vực Đồ điện tử có gán nhãn chuẩn (gồm ~20–22 câu có câu trả lời trong bộ FAQ/Chính sách bảo hành đã nạp và ~8–10 câu ngoài phạm vi hoặc thiếu thông tin để kiểm tra nhánh INSUFFICIENT_EVIDENCE).'),
                ('Chỉ số đo lường: ', 'Ghi nhận tỷ lệ trích dẫn đúng tài liệu nguồn, tỷ lệ từ chối an toàn khi thiếu căn cứ, và độ trễ phản hồi (latencyMs) để đưa vào báo cáo Template 3.'),
            ]),
        ]),
    },
    'SCRUM-64': {
        'summary': '[Template 3 - Release] Tổng hợp Báo cáo Kiểm thử cuối kỳ, kịch bản Demo App & Nộp bài (Hạn: 11/12)',
        'duedate': '2026-12-11',
        'mark_done': False,
        'description': adf_doc([
            adf_h3('1. Mục tiêu & Phạm vi (Hạn tổng hợp: 11/12/2026 | Hạn nộp trường: 12/12/2026 — Phụ trách: Đức Lãm & Thanh Bình)'),
            adf_bullets([
                ('Đóng gói chuẩn reports/template3/4.zip: ', 'Gồm 3 thư mục report/ (Report.pdf, report.md, assets/), ai-usage/ (ai-usage.md, ai-usage.html), git-contributions/ (git-contributions.md, git-contributions.html) đồng nhất 100% quy chuẩn của Template 1 & Template 2.'),
                ('Chuẩn bị kịch bản Demo App: ', 'Kiểm tra toàn bộ luồng chạy thực tế trên Docker/Supabase để sẵn sàng thuyết trình và nộp bài đúng hạn 12/12/2026.'),
            ]),
        ]),
    },
}


def jira_request(base_url: str, auth: str, method: str, endpoint: str, payload: dict = None) -> tuple:
    url = f'{base_url}{endpoint}'
    data = json.dumps(payload).encode('utf-8') if payload is not None else None
    req = urllib.request.Request(
        url,
        data=data,
        method=method,
        headers={
            'Authorization': f'Basic {auth}',
            'Accept': 'application/json',
            'Content-Type': 'application/json',
        },
    )
    try:
        with urllib.request.urlopen(req, timeout=30) as resp:
            body = resp.read().decode('utf-8')
            return resp.status, body
    except urllib.error.HTTPError as e:
        return e.code, e.read().decode('utf-8')


def transition_to_done(base_url: str, auth: str, key: str) -> str:
    status, body = jira_request(base_url, auth, 'GET', f'/rest/api/3/issue/{key}/transitions')
    if status != 200:
        return f'GET transitions failed ({status})'
    transitions = json.loads(body).get('transitions', [])
    done_t = next(
        (
            t
            for t in transitions
            if t.get('to', {}).get('statusCategory', {}).get('key') == 'done'
            or t.get('name', '').lower() in {'done', 'hoàn thành', 'closed', 'resolve'}
        ),
        None,
    )
    if not done_t:
        return 'No Done transition found'
    t_status, t_body = jira_request(
        base_url,
        auth,
        'POST',
        f'/rest/api/3/issue/{key}/transitions',
        {'transition': {'id': done_t['id']}},
    )
    return 'Transitioned to Done' if t_status in (200, 204) else f'Transition failed ({t_status}: {t_body})'


def main():
    env = load_env()
    base_url = env['JIRA_BASE'].rstrip('/')
    email = env['JIRA_EMAIL']
    token = env['JIRA_TOKEN']
    auth = base64.b64encode(f'{email}:{token}'.encode('utf-8')).decode('utf-8')

    print(f'Synchronizing {len(ISSUES_CONFIG)} Jira issues on {base_url}...')
    for key, cfg in ISSUES_CONFIG.items():
        payload = {
            'fields': {
                'summary': cfg['summary'],
                'duedate': cfg['duedate'],
                'description': cfg['description'],
            }
        }
        status, body = jira_request(base_url, auth, 'PUT', f'/rest/api/3/issue/{key}', payload)
        t_msg = ''
        if cfg.get('mark_done'):
            t_msg = ' | ' + transition_to_done(base_url, auth, key)
        if status in (200, 204):
            print(f'  [OK] {key:8s} -> due={cfg["duedate"]} | {cfg["summary"][:62]}{t_msg}')
        else:
            print(f'  [ERR] {key:8s} -> HTTP {status}: {body}')

    # Also update active Sprint 38 end date and goal to cover Dec 12
    sprint_payload = {
        'id': 38,
        'state': 'active',
        'name': 'Sprint 2 - Template 2, Code MVP P0 & Template 3',
        'startDate': '2026-11-05T00:00:00.000+07:00',
        'endDate': '2026-12-12T23:59:00.000+07:00',
        'goal': 'Hoàn thành nộp Template 2 (28/11), Code MVP P0 4 phân hệ theo Figma ver3 (04-05/12), Unit/Integration Test & Code Freeze (07-08/12) và nộp Template 3 + Demo App (12/12).',
    }
    s_status, s_body = jira_request(base_url, auth, 'PUT', '/rest/agile/1.0/sprint/38', sprint_payload)
    print(f'\nSprint 38 update: HTTP {s_status}')


if __name__ == '__main__':
    main()
