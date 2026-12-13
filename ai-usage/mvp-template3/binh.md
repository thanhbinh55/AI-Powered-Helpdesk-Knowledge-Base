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

Các mục dưới đây nhóm những lượt trao đổi liên quan theo công việc và ngày có thể đối chiếu. Mục prompt ghi các đoạn trích từ yêu cầu của thành viên. Các đoạn ghép nhiều lượt được tách riêng; phần diễn giải được ghi là tóm lược. Thông tin xác thực được lược bỏ. Nhật ký ghi riêng quan sát từ lượt chạy, quyết định hoặc hiệu chỉnh của thành viên và phần AI hỗ trợ. Phiên Code MVP đã lưu ở đầu tệp tiếp tục là một phần của nhật ký.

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
| T3-BINH-08 | 10/12/2026 | Ngô Viết Thanh Bình (`24120269`) | OpenAI Codex, Render, API Clarune, Playwright | Xác minh và sửa thông báo khóa ở lần nhập sai thứ năm | Đối chiếu commit đang chạy, phản hồi API và câu chữ trên giao diện; chạy kiểm thử lại frontend | `3173609`, `08d3656`; liên quan Test case 25 |
| T3-BINH-09 | 10/12/2026 | Ngô Viết Thanh Bình (`24120269`) | OpenAI Codex, Docker, Render, Supabase, Git | Chuẩn bị bản triển khai để kiểm thử trên Render | Đối chiếu cấu hình và chạy thử image với PostgreSQL tạm | `a73870d`, `4eaf070` |
| T3-BINH-10 | 12/12/2026 | Ngô Viết Thanh Bình (`24120269`) | OpenAI Codex, Google Docs, Git | Tổng hợp báo cáo và minh chứng kiểm thử | Đối chiếu 106 đặc tả, mục lục PDF và đóng góp của từng thành viên | [Báo cáo sử dụng AI, mục 2.5](../../reports/template3/ai-usage/ai-usage.md) |

### 2. Chi tiết từng phiên

#### Phiên T3-BINH-01 — Đối chiếu và hoàn thiện Template 3

1. **Thời gian** 10/12/2026.
2. **Tác giả** Ngô Viết Thanh Bình (`24120269`).
3. **Công cụ và mô hình** OpenAI Codex qua Codex desktop, kết nối Google Docs. Nhật ký không ghi mã phiên bản mô hình cụ thể.
4. **Prompt đã khử dữ liệu nhạy cảm** “Tham khảo template 0,1,2 trước đó trong mã nguồn để các mã hay nội dung khớp.” Sau khi rà bản đầu. “Bổ sung luôn các chức năng cơ bản còn thiếu vào Template 3. Sắp các ca theo luồng sử dụng, cập nhật mục lục và số thứ tự. Viết tự nhiên như bản hiện tại, ô Result chỉ ghi Passed hoặc Failed theo kết quả đã kiểm chứng.”
5. **Nội dung AI hỗ trợ** Đối chiếu phạm vi chức năng và ca sử dụng, biên soạn kế hoạch và đặc tả, đưa đăng ký vào đầu luồng, bổ sung các ca về tài khoản, phiếu hỗ trợ, kho tri thức và trợ lý AI, đồng bộ danh sách và số ca sau khi mở rộng.
6. **Nội dung tự kiểm chứng và hiệu chỉnh** Thành viên yêu cầu trình bày tự nhiên theo văn phong bài nộp, tách điều kiện chạy khỏi kết quả, sửa số mục cấp cao và đưa đăng ký lên trước đăng nhập. AI đối chiếu các lượt kiểm thử sẵn có với hành vi và ca tương ứng trước khi điền kết quả; số ca trong một lượt hồi quy không được dùng làm số ca của cả tài liệu.
7. **Minh chứng hoặc commit** [Template 3 của nhóm](https://docs.google.com/document/d/1xczx2-ZIpk1optPVunAbMWxj3WDv2yXIVjYA6P-iWA4/edit?tab=t.0), phần kế hoạch, danh sách và bảng đặc tả.

#### Phiên T3-BINH-02 — Phân công rà soát và chụp minh chứng

1. **Thời gian** 10/12/2026.
2. **Tác giả** Ngô Viết Thanh Bình (`24120269`).
3. **Công cụ và mô hình** OpenAI Codex qua Codex desktop và Jira Cloud. Nhật ký không ghi mã phiên bản mô hình cụ thể.
4. **Prompt đã khử dữ liệu nhạy cảm** “Giờ chia giúp tôi 96 ca kiểm thử cho 4 thành viên theo nhóm chức năng, khối lượng tương đối đều để mỗi người double check và bổ sung ảnh kiểm thử cho phần mình phụ trách. đẩy task lên jira mô tả chi tiết việc cần làm”. Thành viên làm rõ. “gộp chung task mỗi thành viên vào 1 cái nha, đừng tạo 96 cái riêng”.
5. **Nội dung AI hỗ trợ** Đề xuất phân bổ 25, 25, 25 và 21 ca, tạo bốn task dưới epic Template 3. Mô tả từng task ghi dải ca, việc cần đối chiếu, minh chứng cần bổ sung và cách bàn giao.
6. **Nội dung tự kiểm chứng và hiệu chỉnh** Thành viên xác nhận cách gộp một task mỗi người và cung cấp liên kết Google Docs chính thức. AI kiểm tra mỗi ca thuộc đúng một người, người phụ trách khớp tài khoản Jira và cả bốn task mở đúng tài liệu mới.
7. **Minh chứng hoặc commit** [SCRUM-25](https://ngovietthanhbinh2006-1790671331599.atlassian.net/browse/SCRUM-25), [SCRUM-71](https://ngovietthanhbinh2006-1790671331599.atlassian.net/browse/SCRUM-71), [SCRUM-72](https://ngovietthanhbinh2006-1790671331599.atlassian.net/browse/SCRUM-72), [SCRUM-73](https://ngovietthanhbinh2006-1790671331599.atlassian.net/browse/SCRUM-73) và [SCRUM-74](https://ngovietthanhbinh2006-1790671331599.atlassian.net/browse/SCRUM-74).

#### Phiên T3-BINH-03 — Đăng ký, đăng nhập và cập nhật hồ sơ

1. **Thời gian** 11/12/2026.
2. **Tác giả** Ngô Viết Thanh Bình (`24120269`).
3. **Công cụ và mô hình** OpenAI Codex qua Codex desktop và trình duyệt Chromium. Nhật ký không ghi mã phiên bản mô hình cụ thể.
4. **Prompt đã khử dữ liệu nhạy cảm** “Đảm bảo test đúng với test case đã ghi, cái nào là lỗi thì báo tôi rõ, cái nào do vấn đề dữ liệu đã tồn tại thì báo rõ tôi”. Sau khi phát hiện lệch dữ liệu. “trong trường hợp xóa dữ liệu phiền phức quá thì đổi thông tin trong test case là dễ nhất”. Yêu cầu về ảnh. “có một vấn đề tôi nhận thấy là, hiện tại khung hình đang không chuẩn size màn hình laptop”.
5. **Nội dung AI hỗ trợ** Thao tác trên biểu mẫu đăng ký, đăng nhập và hồ sơ. Ghi nhận chuẩn hóa email, từ chối email trùng, hai tình huống mật khẩu không khớp hoặc sai, kiểm tra trường bắt buộc và lưu tên mới. Chụp lại giao diện ở khung 1440 × 900.
6. **Nội dung tự kiểm chứng và hiệu chỉnh** Thành viên phát hiện email của lượt đầu khác đặc tả và khung chụp chưa đúng tỷ lệ laptop. Sau khi hai địa chỉ cũ đã tồn tại, thành viên chọn cập nhật dữ liệu thử. AI thay đồng bộ địa chỉ trong ca 1–3 rồi chạy lại. Việc hệ thống từ chối email được chủ động gửi trùng ở ca 3 khớp kết quả mong đợi.
7. **Minh chứng hoặc commit** [Đặc tả và ảnh](../../docs/template3/members/binh/test-cases-identity.md) cho Test case 1–9 và Test case 17.

#### Phiên T3-BINH-04 — Quyền người dùng, nhân viên và đổi mật khẩu

1. **Thời gian** 11/12/2026.
2. **Tác giả** Ngô Viết Thanh Bình (`24120269`).
3. **Công cụ và mô hình** OpenAI Codex qua Codex desktop, Chromium và API của Clarune trên Render. Nhật ký không ghi mã phiên bản mô hình cụ thể.
4. **Prompt đã khử dữ liệu nhạy cảm** Tóm lược các yêu cầu kiểm thử: tiếp tục các ca theo vai trò trên bản Render bằng tài khoản thử riêng; đối chiếu kết quả trước khi đưa vào Google Docs. Yêu cầu kiểm chứng liên quan ở ca khóa tài khoản được trích riêng tại T3-BINH-08.
5. **Nội dung AI hỗ trợ** Chạy kiểm tra hồ sơ nhân viên, quyền đọc danh sách theo ba vai trò, mật khẩu khởi tạo chỉ gồm số, vô hiệu hóa và từ chối đăng nhập, khóa sau năm lần nhập sai và mở khóa. Kiểm chứng yêu cầu đổi mật khẩu hiện tại sai, đăng nhập bằng mật khẩu mới và từ chối gia hạn các phiên cũ.
6. **Nội dung tự kiểm chứng và hiệu chỉnh** Thành viên cung cấp vai trò thử và xác nhận dùng tài khoản nhân viên tạo riêng. AI đối chiếu vai trò và trạng thái trước, sau thao tác. Tài khoản thử Phạm Minh Khôi được kích hoạt lại sau khi kiểm tra vô hiệu hóa. Hai ca đổi mật khẩu dùng tài khoản khách hàng thử, và nhật ký loại bỏ toàn bộ mật khẩu.
7. **Minh chứng hoặc commit** [Đặc tả và ảnh](../../docs/template3/members/binh/test-cases-identity.md) cho Test case 10, 16 và 18–25.

#### Phiên T3-BINH-05 — Gia hạn, hết hạn và gián đoạn phiên

1. **Thời gian** 11/12/2026.
2. **Tác giả** Ngô Viết Thanh Bình (`24120269`).
3. **Công cụ và mô hình** OpenAI Codex qua Codex desktop, Chromium, Chrome DevTools và API Clarune trên Render. Nhật ký không ghi mã phiên bản mô hình cụ thể.
4. **Prompt đã khử dữ liệu nhạy cảm** “chạy mọi thứ trên bản đã deploy render được không, sao lại phải mô phỏng” (trích). Khi soát bằng chứng Network. “với các case đang chụp devtools, sao tôi chạy thì nó có nhiều lắm mà, sao bạn chỉ có đúng 4 dòng vậy”.
5. **Nội dung AI hỗ trợ** Kiểm tra lần gia hạn thành công và lần từ chối thông tin phiên cũ. Chờ quyền truy cập hết hạn theo thời hạn thực tế rồi kiểm tra đăng xuất. Với ca 13, quan sát phiên thật không gia hạn được. Với ca 14, quan sát ứng dụng phản hồi khi tài khoản thật bị vô hiệu hóa. Với ca 15, giới hạn sự cố kết nối vào trình duyệt thử và xác nhận tải lại được danh sách sau khi khôi phục.
6. **Nội dung tự kiểm chứng và hiệu chỉnh** Thành viên yêu cầu phân biệt kết quả mô phỏng và kết quả trên Render, đối chiếu kiểu ảnh Network bằng lượt tải trang của mình. AI thay lần kiểm tra mô phỏng ban đầu của ca 13–14 bằng bằng chứng trực tiếp, ghi rõ điều kiện riêng ở ca 15 và kiểm tra thứ tự mã phản hồi của ảnh chụp. Ảnh ca 12 hiển thị chuỗi `401 → 204 → 401`. Bản ghi Network dùng trong báo cáo đã lược thông tin xác thực.
7. **Minh chứng hoặc commit** [Đặc tả và ảnh](../../docs/template3/members/binh/test-cases-identity.md) cho Test case 11–15, gồm ảnh giao diện và ảnh Chrome Network.

#### Phiên T3-BINH-06 — Đưa minh chứng vào báo cáo và soát bố cục

1. **Thời gian** 11/12/2026.
2. **Tác giả** Ngô Viết Thanh Bình (`24120269`).
3. **Công cụ và mô hình** OpenAI Codex qua Codex desktop, Chromium và Google Docs. Nhật ký không ghi mã phiên bản mô hình cụ thể.
4. **Prompt đã khử dữ liệu nhạy cảm** “Còn 18, 19 thì nên đổi ảnh UI chụp.”; “ảnh và chú thích ảnh căn giữa màn hình”; “hạn chế các khoảng trống trong bài trình bày”; “bề rộng ảnh đơn hoặc ảnh đôi ngang rộng bảng”. Thành viên cũng yêu cầu rà lại đánh số và ghi rõ chú thích theo từng ca.
5. **Nội dung AI hỗ trợ** Cập nhật ngữ cảnh và kết quả, chụp hai ảnh xác nhận đăng nhập bằng mật khẩu cũ hoặc mới, đưa 30 ảnh và 39 chú thích vào đúng ca. Gỡ số mục khỏi các dòng ảnh, bỏ ngắt trang dư và cập nhật mục lục.
6. **Nội dung tự kiểm chứng và hiệu chỉnh** Thành viên xem bản trình bày, chỉ ra các số mục thừa, khoảng trắng và yêu cầu căn ngang theo bảng. AI xuất PDF để kiểm tra lại vị trí, bề rộng, căn giữa và thứ tự đề mục. Ảnh ca 18 thể hiện lần đăng nhập lại bằng mật khẩu cũ; việc từ chối yêu cầu đổi đã được đối chiếu từ phản hồi của hệ thống.
7. **Minh chứng hoặc commit** [Template 3 của nhóm](https://docs.google.com/document/d/1xczx2-ZIpk1optPVunAbMWxj3WDv2yXIVjYA6P-iWA4/edit?tab=t.0) và [30 ảnh minh chứng](../../docs/template3/members/binh/evidence/).

#### Phiên T3-BINH-07 — Bàn giao Markdown và kiểm tra trước khi đẩy

1. **Thời gian** 11/12/2026.
2. **Tác giả** Ngô Viết Thanh Bình (`24120269`).
3. **Công cụ và mô hình** OpenAI Codex qua Codex desktop, Google Docs và Git. Nhật ký không ghi mã phiên bản mô hình cụ thể.
4. **Prompt đã khử dữ liệu nhạy cảm** “bây giờ lấy phần nội dung tương ứng nhiệm vụ của tôi, tải về dạng .md” (trích); “bổ sung phần AI-usage đầy đủ, tham khảo cách trình bày trong bài nộp template 2, ai-usage ở dạng .md” (trích). Chỉ dẫn chốt. “khi xong thì commit local trước. Báo tôi kiểm tra các nội dung trước khi đẩy lên trên repo”.
5. **Nội dung AI hỗ trợ** Trích 25 dòng danh mục, 25 bảng đặc tả cùng các chú thích từ tài liệu chung. Ghép đúng ảnh ở từng ca bằng đường dẫn tương đối, bổ sung nhật ký cá nhân và chuẩn bị commit gắn với SCRUM-71.
6. **Nội dung tự kiểm chứng và hiệu chỉnh** Thành viên xác định phạm vi bàn giao cá nhân và yêu cầu duyệt trước khi đẩy. AI kiểm tra số thứ tự, ô Result, liên kết ảnh và phạm vi thay đổi trên nhánh riêng. Việc tổng hợp báo cáo của nhóm và xuất HTML thuộc bước sau khi các thành viên bàn giao đủ.
7. **Minh chứng hoặc commit** [Bản Markdown](../../docs/template3/members/binh/test-cases-identity.md), thư mục ảnh đi kèm và commit bàn giao local trên nhánh `docs/t3-binh` (SCRUM-71).

#### Phiên T3-BINH-08 — Xác minh và sửa thông báo khóa trên bản triển khai

1. **Thời gian** 10/12/2026.
2. **Tác giả** Ngô Viết Thanh Bình (`24120269`).
3. **Công cụ và mô hình** OpenAI Codex qua Codex desktop, Render Dashboard, API Clarune, Maven và Playwright. Nhật ký không ghi mã phiên bản mô hình cụ thể.
4. **Prompt đã khử dữ liệu nhạy cảm** “kiểm tra giúp tôi Render đã deploy commit 3173609 chưa, rồi thử trên tài khoản test xem nhập sai lần thứ 5 đã hiện đúng thông báo khóa chưa nhé”. Sau khi thấy giao diện vẫn dùng câu riêng. “Vậy sửa luôn màn hình đăng nhập để hiện đúng thông báo từ API khi nhập sai lần thứ 5, rồi commit và push lên main giúp tôi nhé.”
5. **Nội dung AI hỗ trợ** Sửa câu báo khóa ở backend để dùng đúng ngưỡng cấu hình. Sau khi xác nhận Render chạy commit `3173609`, thử trên tài khoản khách hàng kiểm thử riêng. Bốn lần đầu API trả `401`. lần thứ năm trả `423 ACCOUNT_LOCKED` với câu “nhập sai mật khẩu 5 lần”. Giao diện triển khai khi đó vẫn dùng câu “nhập sai mật khẩu quá nhiều lần”. AI cập nhật giao diện để dùng thông báo từ API và giữ thông tin thời gian mở khóa.
6. **Nội dung tự kiểm chứng và hiệu chỉnh** Thành viên chỉ ra chênh lệch giữa ngưỡng khóa thực tế và câu báo lỗi, yêu cầu thử trên Render, sau đó quyết định đồng bộ câu chữ trên giao diện với API. AI xác nhận commit backend ở trạng thái Live, chạy 12 ca kiểm thử backend và 8 ca Playwright cho bản sửa frontend, gồm luồng sai năm lần ở hai độ rộng. Kết quả Playwright là kiểm thử cục bộ của bản sửa giao diện; minh chứng Test case 25 thuộc lượt kiểm thử SCRUM-71 sau đó.
7. **Minh chứng hoặc commit** [Sửa thông báo backend](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/commit/317360900e834270429382b16256a9cd5bb41ddd), [đồng bộ giao diện với API](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/commit/08d3656c254fcac5095c9f3313346c9e0d0df480) và [Test case 25](../../docs/template3/members/binh/test-cases-identity.md#3225-test-case-25).

#### Phiên T3-BINH-09 — Chuẩn bị triển khai Clarune trên Render

1. **Thời gian** 10/12/2026.
2. **Tác giả** Ngô Viết Thanh Bình (`24120269`).
3. **Công cụ và mô hình** OpenAI Codex qua Codex desktop, Docker Desktop, Render, Supabase và Git. Nhật ký không ghi mã phiên bản mô hình cụ thể.
4. **Prompt đã khử dữ liệu nhạy cảm** “giờ nếu tôi muốn deploy backend, frontend lên render cần làm gì”. Khi cần hiểu các thành phần, thành viên hỏi “vẽ sơ đồ luồng deploy giữa các service tôi xem” (trích). Sau khi chốt cách triển khai, thành viên yêu cầu “vậy bạn thêm Dockerfile vào repo và kiểm tra build giúp tôi luôn đi, rồi chỉ tôi từng bước tạo Web Service trên Render và kết nối Supabase hiện tại nhé” (trích).
5. **Nội dung AI hỗ trợ** Vẽ luồng từ GitHub đến Render và Supabase. Thêm `Dockerfile` và `.dockerignore` để build React và phục vụ giao diện cùng API Spring Boot qua một URL. Hướng dẫn tạo Render Web Service, cấu hình kết nối Supabase Session pooler và nhập biến môi trường. Chuẩn bị file `.env.render` cục bộ với placeholder cho thông tin bí mật.
6. **Nội dung tự kiểm chứng và hiệu chỉnh** Thành viên xác nhận dùng Supabase hiện tại, cung cấp cấu hình trên màn hình Render và yêu cầu đồng nhất tên biến. AI build image Linux amd64, chạy thử với PostgreSQL 16 và pgvector tạm, xác nhận trang React tải được, API kết nối được DB thử và luồng đăng nhập, gia hạn phiên, upload hoạt động. Việc xác nhận bản chạy trên Render được ghi riêng ở T3-BINH-08.
7. **Minh chứng hoặc commit** [Dockerfile và cấu hình build](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/commit/a73870debc54f5b33a13e22d4e8d18775192db55) và [đồng bộ tên biến triển khai](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/commit/4eaf070987d90ad056ba810d2e58a3e3bfeabfd7).

#### Phiên T3-BINH-10 — Tổng hợp và đối chiếu hồ sơ kiểm thử

1. **Thời gian** 12/12/2026.
2. **Tác giả** Ngô Viết Thanh Bình (`24120269`).
3. **Công cụ** OpenAI Codex, Google Docs và Git.
4. **Yêu cầu đã khử dữ liệu nhạy cảm** “chỉ ghi kết quả cuối cùng 106 Passed, 0 Failed. Đồng bộ lại bản Markdown và PDF trong gói 4.zip, chi tiết các lượt chạy giữ ở AI-usage”.
5. **Phần AI hỗ trợ** Codex sửa mục 2.6 trên Google Docs, chuyển các lượt hồi quy sang báo cáo sử dụng AI, liên kết nhật ký với minh chứng và tổng hợp số commit theo tác giả. Các bản Markdown, PDF và HTML được đóng gói cùng ảnh kiểm thử.
6. **Quyết định và kiểm chứng** Bình chọn cách trình bày kết quả cuối cùng và giữ diễn biến các lượt chạy trong báo cáo sử dụng AI. Codex đối chiếu từng bảng trong 106 đặc tả với Google Docs, số trang trong mục lục với PDF và tác giả của 500 commit trong phạm vi thống kê.
7. **Minh chứng** [Google Docs](https://docs.google.com/document/d/1xczx2-ZIpk1optPVunAbMWxj3WDv2yXIVjYA6P-iWA4/edit), [báo cáo kiểm thử](../../reports/template3/report/report.md), [báo cáo sử dụng AI](../../reports/template3/ai-usage/ai-usage.md) và [lịch sử đóng góp](../../reports/template3/git-contributions/git-contributions.md).
