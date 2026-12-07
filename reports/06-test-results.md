# BÁO CÁO KẾT QUẢ KIỂM THỬ (TEST EXECUTION RESULTS)

> **Dự án:** AI-Powered Helpdesk & Knowledge Base  
> **Mã nhóm:** Group 04  
> **Môn học:** Nhập môn Công nghệ Phần mềm - HCMUS

---

## THÔNG TIN TÀI LIỆU
- **Tiêu đề (Title):** Test Execution Results & Defect Summary
- **Phiên bản (Version):** 1.0.0-draft
- **Ngày tạo (Date):** 2026-10-19
- **Tác giả & Đóng góp (Authors + Contributions):**
  - `24120121` - `Lê Quý Phúc`: Kết quả test Module A (AI Suggestion; Analytics P1 chưa nhận)
  - `24120083` - `Nguyễn Đức Lãm`: Kết quả test Module B (Knowledge Base & Vector Search)
  - `24120503` - `Phan Gia Phúc`: Kết quả test Module C (Tickets & Messages)
  - `24120269` - `Ngô Viết Thanh Bình`: Kết quả test Module D (Auth & Users) *(Nhóm trưởng)*
- **Phạm vi (Scope):** Tổng hợp số lượng test cases thực thi, tỷ lệ pass/fail, độ bao phủ mã (Coverage) và danh sách lỗi phát hiện trong quá trình kiểm thử.

---

## 1. TỔNG HỢP KẾT QUẢ KIỂM THỬ (SUMMARY)
| Phân hệ / Module | Tổng số Test Cases | Passed | Failed | Skipped | Ghi chú chạy thực tế |
| :--- | :---: | :---: | :---: | :---: | :--- |
| **Module A (AI Assistance — `SCRUM-48`)** | 62 | 62 | 0 | 0 | 52 unit/controller + 10 Postgres (`AISuggestionPostgresTest`) |
| **Module B (Knowledge Base — `SCRUM-47`)** | 46 (+14 UI) | 46 (+14 UI) | 0 | 0 | 46 backend tests (`Knowledge*Test`) + 14 Playwright UI/real-API trên CI |
| **Module C (Ticket & Workflow — `SCRUM-46`)** | 13 | 13 | 0 | 0 | `TicketPostgresTest` (4), `SuggestionWorkflowPostgresTest` (6), `WorkflowMessageTest` (3) |
| **Module D (Identity & Auth — `SCRUM-45`)** | 12 | 12 | 0 | 0 | `IdentitySecurityUnitTest` (6) + `IdentityPostgresTest` (6) |
| **Common, E2E & Startup** | 8 | 8 | 0 | 0 | `GlobalExceptionHandlerTest` (6), `HelpdeskApplicationTests` (1), `FullSystemE2EPostgresTest` (1) |
| **TỔNG CỘNG BACKEND** | **141** | **141** | **0** | **0** | **Pass trên GitHub Actions CI & PostgreSQL** |

*Cập nhật tổng hợp ngày `2026-12-07` (`SCRUM-39`): GitHub Actions `Application CI` (`47751431538`, commit `023deac`) chạy pass cả `Backend build and tests` trên PostgreSQL 16/pgvector và `Frontend build and Knowledge UI tests` (`npm run build` + Playwright `test:knowledge`). Chi tiết nghiệm thu Module B xem thêm tại [hồ sơ nghiệm thu và bàn giao](../docs/testing/2026-12-06-scrum-37-handoff.md).*

---

## 2. NHẬT KÝ THEO DÕI LỖI (DEFECT LOG)
| Mã Lỗi (Defect ID) | Tiêu đề lỗi | Module | Mức độ | Người phát hiện | Trạng thái | Jira Bug Key |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| *Chưa có lỗi ghi nhận trong giai đoạn khởi tạo cấu trúc dự án* | - | - | - | - | - | - |

---

## TÀI LIỆU THAM KHẢO (REFERENCES)
1. Kế hoạch kiểm thử: `reports/05-test-plan.md`.
2. Tài liệu đặc tả tổng thể: `reports/SRS-master.md`.

---

## NHẬT KÝ THAY ĐỔI (CHANGE LOG)
| Phiên bản | Ngày | Người sửa | Nội dung thay đổi | Mã Task Jira |
| :--- | :--- | :--- | :--- | :--- |
| `0.1.0` | 2026-10-19 | DevOps Engineer | Khởi tạo bảng biểu kết quả kiểm thử | SCRUM-6 |
