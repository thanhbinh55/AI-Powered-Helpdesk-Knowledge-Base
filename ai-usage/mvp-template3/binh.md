# Nhật ký sử dụng AI — Code MVP & Template 3 (Ngô Viết Thanh Bình - `24120269`)

> Ghi nhận các phiên làm việc với AI phục vụ cài đặt mã nguồn MVP & kiểm thử Template 3.
> Mỗi phiên ghi đủ 7 trường: Thời gian, Tác giả, Công cụ/Model, Prompt đã khử dữ liệu nhạy cảm, Nội dung AI tạo, Nội dung tự kiểm chứng & hiệu chỉnh, Minh chứng/Commit.

---

### Phiên 01 — Khởi tạo Spring Boot 3 Foundation, Supabase Config & ErrorEnvelope (21/11/2026)
* **Thời gian:** 2026-11-21 11:22
* **Tác giả:** Ngô Viết Thanh Bình (MSSV: `24120269`)
* **Công cụ & Model:** Antigravity (Gemini 2.5 Flash)
* **Mục đích & Prompt:** "Khởi tạo khung dự án Spring Boot 3 Java 21, cấu hình kết nối PostgreSQL/Supabase Singapore qua biến môi trường JDBC, định nghĩa lớp ActorPrincipal và ErrorEnvelope theo đặc tả MVP_CONTRACTS.md"
* **Nội dung AI tạo ra:**
  - Khung file `backend/pom.xml` với các dependency: Spring Web, Data JPA, PostgreSQL Driver, Flyway, Validation, Lombok, Dotenv.
  - Cấu trúc thư mục `src/main/java/vn/edu/hcmus/helpdesk/common/`.
  - Mã nguồn `ApiResponse.java`, `PageResponse.java`, `ErrorEnvelope.java`, `ErrorCode.java`, `AppException.java`, `GlobalExceptionHandler.java`, `ActorPrincipal.java`, `UserRole.java`, `HealthController.java`.
  - File cấu hình `application.yml` liên kết biến môi trường DB Supabase Singapore với pooling HikariCP.
  - Cấu hình dự phòng `infra/docker-compose.yml` (PostgreSQL 16 + pgvector) và script `infra/postgres/init.sql`.
* **Nội dung tự kiểm chứng & hiệu chỉnh:**
  - Kiểm tra tính tương thích của Java 21 và Spring Boot 3.3.5.
  - Đối chiếu cấu trúc JSON của `ErrorEnvelope` khớp 100% với mục 8 của `reports/MVP_CONTRACTS.md` (`error: {code, message, requestId, timestamp, details}`).
  - Kiểm tra `ActorPrincipal` đầy đủ thuộc tính `userId`, `email`, `role`, `enabled` theo đúng Mục 2 `MVP_CONTRACTS.md`.
* **Minh chứng:** Commit `f561235` & `0bc6f33` trên nhánh `feat/backend-foundation-scrum26`, Pull Request [#14](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/pull/14) (Jira: `SCRUM-26`).

---

## Nhật ký sử dụng AI cho hồ sơ kiểm thử Template 3

> **Dự án** Clarune — AI-Powered Helpdesk & Knowledge Base<br>
> **Nhóm** 04, học phần Nhập môn Công nghệ Phần mềm (CS10014), Trường ĐHKHTN, ĐHQG-HCM<br>
> **Thành viên chịu trách nhiệm** Ngô Viết Thanh Bình (`24120269`), trưởng nhóm và người phụ trách SCRUM-71<br>
> **Phạm vi** Hoàn thiện Template 3 chung, điều phối công việc trên Jira và bàn giao 25 ca kiểm thử tài khoản, phiên làm việc, hồ sơ và quản lý nhân viên<br>
> **Tài liệu bàn giao** [Phần kiểm thử cá nhân](../../docs/template3/members/binh/test-cases-identity.md) · [Template 3 của nhóm](https://docs.google.com/document/d/1xczx2-ZIpk1optPVunAbMWxj3WDv2yXIVjYA6P-iWA4/edit?tab=t.0)

Các mục dưới đây nhóm những lượt trao đổi liên quan theo công việc và ngày có thể đối chiếu. Prompt được tóm lược và lược bỏ thông tin xác thực. Nhật ký ghi riêng quan sát từ lượt chạy, quyết định hoặc hiệu chỉnh của thành viên và phần AI hỗ trợ. Phiên Code MVP đã lưu ở đầu tệp tiếp tục là một phần của nhật ký.

### 1. Bảng tổng hợp

| Mã phiên | Thời gian | Thành viên (MSSV) | Công cụ | Công việc | Kiểm chứng và hiệu chỉnh | Minh chứng |
|---|---|---|---|---|---|---|
| T3-BINH-01 | 10/12/2026 | Ngô Viết Thanh Bình (`24120269`) | OpenAI Codex, Google Docs | Đối chiếu và hoàn thiện Template 3 | Đối chiếu biểu mẫu, Template 0–2, chức năng hiện hành và kết quả từng lượt kiểm thử | Template 3, các mục 2 và 3 |
| T3-BINH-02 | 10/12/2026 | Ngô Viết Thanh Bình (`24120269`) | OpenAI Codex, Jira Cloud | Phân công 96 ca cho bốn thành viên | Soát phạm vi giao việc, người phụ trách và liên kết tài liệu | SCRUM-71 đến SCRUM-74 |
| T3-BINH-03 | 11/12/2026 | Ngô Viết Thanh Bình (`24120269`) | OpenAI Codex, Chromium | Chạy lại đăng ký, đăng nhập và sửa hồ sơ trên Render | Chạy bằng dữ liệu khớp đặc tả, phân biệt dữ liệu trùng với lỗi sản phẩm | Test case 1–9 và 17 |
| T3-BINH-04 | 11/12/2026 | Ngô Viết Thanh Bình (`24120269`) | OpenAI Codex, Chromium, API Clarune | Kiểm chứng tài khoản theo vai trò, đổi mật khẩu và quản lý nhân viên | Kiểm tra tài khoản thử riêng, quyền truy cập và trạng thái sau từng bước | Test case 10, 16, 18–25 |
| T3-BINH-05 | 11/12/2026 | Ngô Viết Thanh Bình (`24120269`) | OpenAI Codex, Chromium, Chrome DevTools | Kiểm chứng gia hạn, hết hạn và gián đoạn phiên | Chờ hết hạn thật, đối chiếu phản hồi và ghi rõ điều kiện riêng ở ca 15 | Test case 11–15, ảnh Network |
| T3-BINH-06 | 11/12/2026 | Ngô Viết Thanh Bình (`24120269`) | OpenAI Codex, Chromium, Google Docs | Chọn ảnh và hoàn thiện bố cục báo cáo | Soát ảnh giao diện ca 18–19, số đề mục, chú thích, bề rộng ảnh và mục lục | 30 ảnh, 39 chú thích trong phần SCRUM-71 |
| T3-BINH-07 | 11/12/2026 | Ngô Viết Thanh Bình (`24120269`) | OpenAI Codex, Google Docs, Git | Xuất Markdown và bàn giao cá nhân | Đối chiếu 25 bảng đặc tả, trạng thái và đường dẫn ảnh với Google Docs | Nhánh local `docs/t3-binh` |

### 2. Chi tiết từng phiên

#### Phiên T3-BINH-01 — Đối chiếu và hoàn thiện Template 3

1. **Thời gian** 10/12/2026.
2. **Tác giả** Ngô Viết Thanh Bình (`24120269`).
3. **Công cụ và mô hình** OpenAI Codex qua Codex desktop, kết nối Google Docs. Nhật ký không ghi mã phiên bản mô hình cụ thể.
4. **Prompt đã khử dữ liệu nhạy cảm** “Kiểm tra hệ thống hiện tại, tham khảo hai mẫu Template 3 của năm trước và Template 0–2, hoàn thiện báo cáo học thuật. Bổ sung các chức năng cơ bản còn thiếu, sắp theo luồng sử dụng và chỉ ghi Passed hoặc Failed theo kết quả đã kiểm chứng.”
5. **Nội dung AI hỗ trợ** Đối chiếu phạm vi chức năng và ca sử dụng, biên soạn kế hoạch và đặc tả, đưa đăng ký vào đầu luồng, bổ sung các ca về tài khoản, phiếu hỗ trợ, kho tri thức và trợ lý AI, đồng bộ danh sách và số ca sau khi mở rộng.
6. **Nội dung tự kiểm chứng và hiệu chỉnh** Thành viên yêu cầu trình bày tự nhiên theo văn phong bài nộp, tách điều kiện chạy khỏi kết quả, sửa số mục cấp cao và đưa đăng ký lên trước đăng nhập. AI đối chiếu các lượt kiểm thử sẵn có với hành vi và ca tương ứng trước khi điền kết quả; số ca trong một lượt hồi quy không được dùng làm số ca của cả tài liệu.
7. **Minh chứng hoặc commit** [Template 3 của nhóm](https://docs.google.com/document/d/1xczx2-ZIpk1optPVunAbMWxj3WDv2yXIVjYA6P-iWA4/edit?tab=t.0), phần kế hoạch, danh sách và bảng đặc tả.

#### Phiên T3-BINH-02 — Phân công rà soát và chụp minh chứng

1. **Thời gian** 10/12/2026.
2. **Tác giả** Ngô Viết Thanh Bình (`24120269`).
3. **Công cụ và mô hình** OpenAI Codex qua Codex desktop và Jira Cloud. Nhật ký không ghi mã phiên bản mô hình cụ thể.
4. **Prompt đã khử dữ liệu nhạy cảm** “Chia 96 ca cho bốn thành viên theo nhóm chức năng, cân đối công việc, tạo một task Jira cho mỗi người và thay liên kết khi tài liệu chung chuyển sang địa chỉ mới.”
5. **Nội dung AI hỗ trợ** Đề xuất phân bổ 25, 25, 25 và 21 ca, tạo bốn task dưới epic Template 3. Mô tả từng task ghi dải ca, việc cần đối chiếu, minh chứng cần bổ sung và cách bàn giao.
6. **Nội dung tự kiểm chứng và hiệu chỉnh** Thành viên xác nhận cách gộp một task mỗi người và cung cấp liên kết Google Docs chính thức. AI kiểm tra mỗi ca thuộc đúng một người, người phụ trách khớp tài khoản Jira và cả bốn task mở đúng tài liệu mới.
7. **Minh chứng hoặc commit** [SCRUM-25](https://ngovietthanhbinh2006-1790671331599.atlassian.net/browse/SCRUM-25), [SCRUM-71](https://ngovietthanhbinh2006-1790671331599.atlassian.net/browse/SCRUM-71), [SCRUM-72](https://ngovietthanhbinh2006-1790671331599.atlassian.net/browse/SCRUM-72), [SCRUM-73](https://ngovietthanhbinh2006-1790671331599.atlassian.net/browse/SCRUM-73) và [SCRUM-74](https://ngovietthanhbinh2006-1790671331599.atlassian.net/browse/SCRUM-74).

#### Phiên T3-BINH-03 — Đăng ký, đăng nhập và cập nhật hồ sơ

1. **Thời gian** 11/12/2026.
2. **Tác giả** Ngô Viết Thanh Bình (`24120269`).
3. **Công cụ và mô hình** OpenAI Codex qua Codex desktop và trình duyệt Chromium. Nhật ký không ghi mã phiên bản mô hình cụ thể.
4. **Prompt đã khử dữ liệu nhạy cảm** “Chạy từng ca SCRUM-71 trên Clarune đã triển khai, dùng dữ liệu đúng theo đặc tả, chụp bằng khung màn hình laptop và báo rõ lỗi sản phẩm, dữ liệu đã tồn tại cũng như các ca còn thiếu điều kiện.”
5. **Nội dung AI hỗ trợ** Thao tác trên biểu mẫu đăng ký, đăng nhập và hồ sơ. Ghi nhận chuẩn hóa email, từ chối email trùng, hai tình huống mật khẩu không khớp hoặc sai, kiểm tra trường bắt buộc và lưu tên mới. Chụp lại giao diện ở khung 1440 × 900.
6. **Nội dung tự kiểm chứng và hiệu chỉnh** Thành viên phát hiện email của lượt đầu khác đặc tả và khung chụp chưa đúng tỷ lệ laptop. Sau khi hai địa chỉ cũ đã tồn tại, thành viên chọn cập nhật dữ liệu thử. AI thay đồng bộ địa chỉ trong ca 1–3 rồi chạy lại. Việc hệ thống từ chối email được chủ động gửi trùng ở ca 3 khớp kết quả mong đợi.
7. **Minh chứng hoặc commit** [Đặc tả và ảnh](../../docs/template3/members/binh/test-cases-identity.md) cho Test case 1–9 và Test case 17.

#### Phiên T3-BINH-04 — Quyền người dùng, nhân viên và đổi mật khẩu

1. **Thời gian** 11/12/2026.
2. **Tác giả** Ngô Viết Thanh Bình (`24120269`).
3. **Công cụ và mô hình** OpenAI Codex qua Codex desktop, Chromium và API của Clarune trên Render. Nhật ký không ghi mã phiên bản mô hình cụ thể.
4. **Prompt đã khử dữ liệu nhạy cảm** “Tiếp tục các ca còn lại trên Render bằng tài khoản thử đã được cung cấp. Tạo tài khoản nhân viên kiểm thử có tên tự nhiên để kiểm tra tạo, khóa, mở khóa và vô hiệu hóa. Báo cáo đủ trước khi đưa vào Google Docs.”
5. **Nội dung AI hỗ trợ** Chạy kiểm tra hồ sơ nhân viên, quyền đọc danh sách theo ba vai trò, mật khẩu khởi tạo chỉ gồm số, vô hiệu hóa và từ chối đăng nhập, khóa sau năm lần nhập sai và mở khóa. Kiểm chứng yêu cầu đổi mật khẩu hiện tại sai, đăng nhập bằng mật khẩu mới và từ chối gia hạn các phiên cũ.
6. **Nội dung tự kiểm chứng và hiệu chỉnh** Thành viên cung cấp vai trò thử và xác nhận dùng tài khoản nhân viên tạo riêng. AI đối chiếu vai trò và trạng thái trước, sau thao tác. Tài khoản thử Phạm Minh Khôi được kích hoạt lại sau khi kiểm tra vô hiệu hóa. Hai ca đổi mật khẩu dùng tài khoản khách hàng thử, và nhật ký loại bỏ toàn bộ mật khẩu.
7. **Minh chứng hoặc commit** [Đặc tả và ảnh](../../docs/template3/members/binh/test-cases-identity.md) cho Test case 10, 16 và 18–25.

#### Phiên T3-BINH-05 — Gia hạn, hết hạn và gián đoạn phiên

1. **Thời gian** 11/12/2026.
2. **Tác giả** Ngô Viết Thanh Bình (`24120269`).
3. **Công cụ và mô hình** OpenAI Codex qua Codex desktop, Chromium, Chrome DevTools và API Clarune trên Render. Nhật ký không ghi mã phiên bản mô hình cụ thể.
4. **Prompt đã khử dữ liệu nhạy cảm** “Kiểm thử trên bản đã triển khai. Với ca cần kiểm tra mã HTTP, chụp tab Network. Đối chiếu lại các ca xử lý lỗi phiên bằng phản hồi thực tế và giải thích rõ điều kiện kiểm thử.”
5. **Nội dung AI hỗ trợ** Kiểm tra lần gia hạn thành công và lần từ chối thông tin phiên cũ. Chờ quyền truy cập hết hạn theo thời hạn thực tế rồi kiểm tra đăng xuất. Với ca 13, quan sát phiên thật không gia hạn được. Với ca 14, quan sát ứng dụng phản hồi khi tài khoản thật bị vô hiệu hóa. Với ca 15, giới hạn sự cố kết nối vào trình duyệt thử và xác nhận tải lại được danh sách sau khi khôi phục.
6. **Nội dung tự kiểm chứng và hiệu chỉnh** Thành viên yêu cầu phân biệt kết quả mô phỏng và kết quả trên Render, đối chiếu kiểu ảnh Network bằng lượt tải trang của mình. AI thay lần kiểm tra mô phỏng ban đầu của ca 13–14 bằng bằng chứng trực tiếp, ghi rõ điều kiện riêng ở ca 15 và kiểm tra thứ tự mã phản hồi của ảnh chụp. Ảnh ca 12 hiển thị chuỗi `401 → 204 → 401`. Bản ghi Network dùng trong báo cáo đã lược thông tin xác thực.
7. **Minh chứng hoặc commit** [Đặc tả và ảnh](../../docs/template3/members/binh/test-cases-identity.md) cho Test case 11–15, gồm ảnh giao diện và ảnh Chrome Network.

#### Phiên T3-BINH-06 — Đưa minh chứng vào báo cáo và soát bố cục

1. **Thời gian** 11/12/2026.
2. **Tác giả** Ngô Viết Thanh Bình (`24120269`).
3. **Công cụ và mô hình** OpenAI Codex qua Codex desktop, Chromium và Google Docs. Nhật ký không ghi mã phiên bản mô hình cụ thể.
4. **Prompt đã khử dữ liệu nhạy cảm** “Cập nhật ca 13–15 theo lượt chạy cuối. Dùng ảnh giao diện cho ca 18–19. Chèn minh chứng, đặt chú thích theo số ca, ghép ảnh trước và sau cạnh nhau, căn giữa, sửa đánh số và giảm khoảng trống. Bề rộng ảnh bằng bề rộng bảng.”
5. **Nội dung AI hỗ trợ** Cập nhật ngữ cảnh và kết quả, chụp hai ảnh xác nhận đăng nhập bằng mật khẩu cũ hoặc mới, đưa 30 ảnh và 39 chú thích vào đúng ca. Gỡ số mục khỏi các dòng ảnh, bỏ ngắt trang dư và cập nhật mục lục.
6. **Nội dung tự kiểm chứng và hiệu chỉnh** Thành viên xem bản trình bày, chỉ ra các số mục thừa, khoảng trắng và yêu cầu căn ngang theo bảng. AI xuất PDF để kiểm tra lại vị trí, bề rộng, căn giữa và thứ tự đề mục. Ảnh ca 18 thể hiện lần đăng nhập lại bằng mật khẩu cũ; việc từ chối yêu cầu đổi đã được đối chiếu từ phản hồi của hệ thống.
7. **Minh chứng hoặc commit** [Template 3 của nhóm](https://docs.google.com/document/d/1xczx2-ZIpk1optPVunAbMWxj3WDv2yXIVjYA6P-iWA4/edit?tab=t.0) và [30 ảnh minh chứng](../../docs/template3/members/binh/evidence/).

#### Phiên T3-BINH-07 — Bàn giao Markdown và kiểm tra trước khi đẩy

1. **Thời gian** 11/12/2026.
2. **Tác giả** Ngô Viết Thanh Bình (`24120269`).
3. **Công cụ và mô hình** OpenAI Codex qua Codex desktop, Google Docs và Git. Nhật ký không ghi mã phiên bản mô hình cụ thể.
4. **Prompt đã khử dữ liệu nhạy cảm** “Lấy phần Template 3 đúng nhiệm vụ cá nhân và chuyển thành Markdown. Bổ sung AI usage theo cách trình bày ở Template 2. Commit trên nhánh cá nhân ở máy và báo để tôi duyệt trước khi đẩy.”
5. **Nội dung AI hỗ trợ** Trích 25 dòng danh mục, 25 bảng đặc tả cùng các chú thích từ tài liệu chung. Ghép đúng ảnh ở từng ca bằng đường dẫn tương đối, bổ sung nhật ký cá nhân và chuẩn bị commit gắn với SCRUM-71.
6. **Nội dung tự kiểm chứng và hiệu chỉnh** Thành viên xác định phạm vi bàn giao cá nhân và yêu cầu duyệt trước khi đẩy. AI kiểm tra số thứ tự, ô Result, liên kết ảnh và phạm vi thay đổi trên nhánh riêng. Việc tổng hợp báo cáo của nhóm và xuất HTML thuộc bước sau khi các thành viên bàn giao đủ.
7. **Minh chứng hoặc commit** [Bản Markdown](../../docs/template3/members/binh/test-cases-identity.md), thư mục ảnh đi kèm và commit bàn giao local trên nhánh `docs/t3-binh` (SCRUM-71).
