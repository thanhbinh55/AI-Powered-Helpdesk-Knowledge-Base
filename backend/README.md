# Backend — Java 21 và Spring Boot

Backend đã có ứng dụng Spring Boot và các module Identity, Ticket, Knowledge, AI, Workflow. Knowledge có upload bất đồng bộ, parser PDF/TXT/MD, worker lease, vector search và kiểm tra nguồn trích dẫn. Hợp đồng, lệnh chạy kiểm thử và bằng chứng cục bộ SCRUM-37 ở [hồ sơ bàn giao Knowledge](../docs/testing/2026-12-06-scrum-37-handoff.md).

Stack: Java 21, Spring Boot 3, Maven, PostgreSQL 16/pgvector, Flyway, JUnit và kiểm thử tích hợp PostgreSQL. DEC-06 dùng vector 768 chiều; chọn adapter qua AI_MODE=mock/live. Không trộn vector hai mode trong cùng kho dữ liệu.

Nguồn chuẩn: [SRS](../reports/SRS-master.md), [MVP_CONTRACTS](../reports/MVP_CONTRACTS.md), [kế hoạch](../PLAN_TEMPLATE1_AND_DEVELOPMENT.md).

```text
src/main/java/vn/edu/hcmus/helpdesk/
  identity/       # Bình: auth, principal, users/sessions
  ticket/         # Gia Phúc: tickets/messages/events
  knowledge/      # Lãm: upload/jobs/retrieval; EmbeddingProvider owner
  ai/             # Quý Phúc: provider live, RAG/suggestions/snapshots
  workflow/       # Gia Phúc + Quý Phúc: apply/discard phối hợp qua public ports
  common/         # lỗi HTTP/security/config; không đặt entity nghiệp vụ dùng chéo
    ai/           # interface/fake do Lãm sở hữu; adapter live Quý Phúc
src/main/resources/db/migration/
  V1__init_identity.sql
  V2__init_ticket.sql
  V3__init_knowledge.sql
  V4__init_ai.sql
  V5__add_ticket_message_suggestion_fk.sql
src/test/         # unit + integration/concurrency trên PostgreSQL
```

Schema nền là PR phối hợp 09–10/11: Lãm điều phối, mỗi owner viết phần mình; V5 FK sau V4. CI Quý Phúc làm, Bình review; từng owner cung cấp command/test module. Gia Phúc điều phối E2E; Lãm chạy clean-environment smoke. Không thêm migration thứ tự thấp hoặc sửa checksum baseline đã dùng chung.

### Phân loại và tóm tắt phiếu (V8–V9)

Triển khai migration V7 của Knowledge trước V8 và V9 trên DB dùng chung. V9 cấp mã phiếu mới bằng sequence và lưu phiên bản phiếu khi tạo gợi ý. Các gợi ý cũ chưa có phiên bản vẫn đọc được trong lịch sử; Agent cần tạo lại trước khi gửi. Flyway của dự án kiểm tra thứ tự migration khi khởi động.

Ở `AI_MODE=live`, yêu cầu phân loại gửi tiêu đề và mô tả phiếu tới nhà cung cấp AI. Yêu cầu tóm tắt gửi tiêu đề, trạng thái và nội dung trao đổi PUBLIC. Bộ lọc che email, số điện thoại và các mẫu mã truy cập hoặc thông tin xác thực đã nhận diện. Hệ thống che tên người yêu cầu và người phụ trách đã biết, số định danh, mẫu số thẻ, mã đơn, token và các trường địa chỉ có nhãn. Tên người thứ ba hoặc địa chỉ viết tự do vẫn có thể xuất hiện trong prompt. Dùng dữ liệu giả lập khi demo.

Trên mỗi instance, phân loại và tóm tắt dùng chung tối đa 4 lượt live đồng thời và 5 lượt/phút/người theo cấu hình AI. Khi hết hạn mức, luồng tạo phiếu dùng luật và yêu cầu tóm tắt chưa có cache trả HTTP 429. Cache hợp lệ dùng được cả khi hết hạn mức. Tóm tắt chỉ giữ văn bản thuần. Nhân viên kiểm tra lại nội dung trước khi đăng bài.

Quy tắc ưu tiên tìm các cụm “cháy nổ”, “rò điện”, “mất nguồn” trong tiêu đề và mô tả. Câu phủ định như “máy không bị rò điện” cũng nhận `URGENT`. Chỉ Admin thấy gợi ý định tuyến trên phiếu OPEN chưa gán nếu Agent còn hoạt động. Gợi ý dựa trên số phiếu đang giao cho từng Agent. Nhiều phiếu `OPEN` liên tiếp có thể cùng gợi ý một người trước khi nhân viên nhận việc.

Để điều chỉnh mức ưu tiên theo US-15, mở chi tiết phiếu, chọn **Đổi mức ưu tiên**, chọn **Thấp**, **Bình thường** hoặc **Cao** rồi bấm **Lưu ưu tiên**. Agent được sửa phiếu mình phụ trách khi đang xử lý hoặc chờ khách hàng. Admin còn có thể sửa phiếu mới trước khi phân công. Phiếu đã giải quyết hoặc đã đóng chỉ hiển thị mức hiện tại.

Hệ thống chỉ gắn **Khẩn cấp** khi tạo phiếu. Nếu kết quả phân loại chưa phù hợp, người có quyền có thể chuyển sang một trong ba mức thủ công. Mở **Lịch sử yêu cầu** để xem mức cũ, mức mới, người thực hiện và thời điểm. Nếu có xung đột, chọn **Xem dữ liệu mới** và kiểm tra lại phiếu trước khi sửa. [Hợp đồng API](../reports/MVP_CONTRACTS.md#4-ticket-mutation-và-claim)

Không repository/entity chéo module; workflow cùng DB/transaction qua ports, message và APPLIED nguyên tử. Worker nhận/hoàn tất job transaction ngắn với lease token; provider ngoài transaction. Test giữ nguyên TC IDs trong SRS, không suy chất lượng AI từ fake. Analytics/reset password là backlog P1, chưa cài đặt trong cam kết trước 22/11.

Biến môi trường mẫu ở [`.env.example`](../.env.example). Chạy test từ backend bằng `AI_MODE=mock KNOWLEDGE_POLL_DELAY_MS=3600000 ./mvnw --batch-mode --no-transfer-progress verify` với Java 21 và DB_URL/DB_USERNAME/DB_PASSWORD/JWT_SECRET của DB test PostgreSQL có pgvector. Xem hồ sơ bàn giao cho cách tạo DB tạm, giới hạn upload/parser và expected output. Chưa có bằng chứng CI/review thì không coi kết quả cục bộ là đã được merge hoặc nghiệm thu nhóm.

### Xác minh email và đặt lại mật khẩu

Cấu hình `AUTH_PUBLIC_URL` bằng URL HTTPS của frontend. Chọn một nhà cung cấp qua `AUTH_MAIL_PROVIDER`:

- `resend` (mặc định): dùng `AUTH_MAIL_FROM` và `AUTH_MAIL_API_KEY` của Resend.
- `gmail`: dùng Gmail API qua HTTPS, cấu hình theo phần “Cấp quyền Gmail API” bên dưới.
- `brevo`: dùng `AUTH_BREVO_FROM` (email đơn đã xác minh trong Senders) và `AUTH_BREVO_API_KEY` của Brevo. Tài khoản phải được bật quyền gửi email giao dịch. Thư có tên hiển thị Clarune.

Mỗi lượt gửi chỉ gọi nhà cung cấp đang chọn. Gửi mail chạy sau khi giao dịch hoàn tất. Khi nhà cung cấp lỗi hoặc tiến trình khởi động lại trước khi gửi, người dùng có thể yêu cầu liên kết mới sau thời gian chờ. Đăng nhập của tài khoản hiện có vẫn hoạt động nếu môi trường chưa cấu hình nhà cung cấp mail.

Thiết lập `AUTH_PASSWORD_BLOCKLIST_FILE` với danh sách băm SHA‑1 ngoại tuyến đã kiểm duyệt (mỗi dòng một digest hex) để mở rộng danh sách mật khẩu bị lộ. SHA‑1 chỉ dùng để tra cứu danh sách. Mật khẩu lưu trữ tiếp tục dùng BCrypt. Các mật khẩu đã lưu vẫn đăng nhập được và chính sách mới áp dụng khi thiết lập hoặc thay đổi mật khẩu.

Các instance dùng chung PostgreSQL để đếm hạn mức. Mặc định dùng địa chỉ kết nối TCP. Nếu triển khai sau reverse proxy, chỉ bật `AUTH_FORWARD_HEADERS_STRATEGY=native` khi proxy ghi đè header từ client. Đặt `AUTH_TRUSTED_PROXIES` thành regex của proxy tin cậy. Nếu bỏ qua cấu hình này trong môi trường có proxy, IP trực tiếp có thể là IP chung của proxy.

### Kiểm tra trước và sau deploy Render

1. **Trước khi merge:** đợi Application CI đạt trên PR đã cập nhật từ nhánh đích. CI chạy bộ Maven với PostgreSQL/pgvector, build frontend và chạy Playwright.
2. **Trước khi deploy:** trong Render đặt `AUTH_PUBLIC_URL` là URL HTTPS gốc người dùng mở và cấu hình sender cùng secret tương ứng với `AUTH_MAIL_PROVIDER`. Khi xác minh tên miền riêng, thêm các bản ghi DNS do nhà cung cấp cấp và chờ trạng thái Verified. Đặt `AUTH_MAIL_REQUIRED=true` để backend từ chối khởi động khi thiếu cấu hình. Giá trị này không kiểm tra quyền của khóa hoặc khả năng giao thư.
3. **Kiểm tra nhận traffic:** đặt HTTP Health Check Path của Render thành `/api/v1/health`. Endpoint kiểm tra kết nối PostgreSQL. Sau deploy, kiểm tra cả backend và trang chủ bằng `python3 scripts/deploy/check_clarune.py https://clarune.onrender.com`.
4. **Kiểm tra email thật:** chạy thêm `--test-email dia-chi-thu@example.com` với địa chỉ thử mới do nhóm kiểm soát. Script yêu cầu nhập hai liên kết nhận được trong terminal, xác minh đăng nhập trước và sau reset, kiểm tra liên kết đã dùng cùng mật khẩu và phiên cũ bị từ chối. Bài kiểm tra tạo tài khoản thử, gửi email thật và trả mã thoát khác 0 nếu gặp lỗi. Dùng một địa chỉ thử mới ở mỗi lượt. Không dùng tài khoản khách hàng.

Health check có thể đạt ngay cả khi Resend từ chối sender, khóa hết quyền hoặc thư bị lọc. Xác nhận thư đến hộp thư thử là bước nghiệm thu riêng.

### Demo Resend cục bộ

Cần Docker Desktop đang chạy, Java 21, Node.js/npm, Maven (hoặc Maven Wrapper), OpenSSL và `AUTH_MAIL_API_KEY` trong file `.env` ở thư mục gốc. Chạy từ thư mục gốc:

```sh
python3 scripts/deploy/demo_resend.py
```

Mở `https://localhost:8443` trên chính máy chạy demo. Script dùng chứng chỉ tự ký cho localhost, nên trình duyệt có thể yêu cầu bạn xác nhận chứng chỉ của trang cục bộ. Script tự đặt sender là `onboarding@resend.dev` và dùng PostgreSQL tạm trên loopback. Kết nối DB trong `.env` không được dùng. Bấm Ctrl+C để dừng và xóa cơ sở dữ liệu thử.

Đăng ký bằng chính email của tài khoản Resend, mở thư xác minh để đặt mật khẩu, đăng nhập, sau đó đăng xuất và chọn **Quên mật khẩu?** để thử gửi liên kết đặt lại. Khi thử lại từ đầu, khởi động một phiên demo mới để dùng cơ sở dữ liệu trống.

### Cấp quyền Gmail API

Chọn cách thiết lập OAuth cho hộp thư gửi:

- **Personal mode** phù hợp khi chỉ tài khoản tạo dự án Google Cloud cấp quyền cho hộp thư gửi. Dùng [trang tạo dự án Personal mode](https://console.cloud.google.com/auth/overview/personal) để tạo OAuth client loại **Desktop app**. Chế độ này không áp dụng hạn 7 ngày của External Testing. [Tài liệu Google về Personal mode](https://support.google.com/cloud/answer/15544987#personal-mode)
- **External** cho phép các tài khoản khác cấp quyền OAuth theo cấu hình **Audience**. Với External Testing, thêm hộp thư gửi vào **Audience → Test users**. Tạo OAuth client loại **Desktop app** trong **Clients**.

Bật [Gmail API](https://console.cloud.google.com/apis/library/gmail.googleapis.com) trong dự án chứa OAuth client rồi tải JSON của client về máy.

Chạy từ thư mục gốc, thay đường dẫn và email bằng thông tin của hộp thư gửi:

```sh
python3 scripts/deploy/authorize_gmail.py ~/Downloads/client_secret.json --sender clarune-demo@gmail.com
```

Chọn đúng tài khoản gửi thư khi Google mở trình duyệt. Script yêu cầu scope `gmail.send` và lưu bốn biến `AUTH_GMAIL_FROM`, `AUTH_GMAIL_CLIENT_ID`, `AUTH_GMAIL_CLIENT_SECRET` và `AUTH_GMAIL_REFRESH_TOKEN` trong `.env` đã được git ignore. Giữ file JSON và các token trên máy hoặc trong trình quản lý secret của môi trường triển khai.

Để dùng Gmail, đặt thêm `AUTH_MAIL_PROVIDER=gmail` và `AUTH_PUBLIC_URL` là URL HTTPS của môi trường đang thử. Người nhận thư có thể dùng địa chỉ ngoài tài khoản gửi. Họ không phải cấp quyền Google OAuth cho Clarune. OAuth dùng cho hộp thư gửi của nhóm.

Với Google OAuth External ở trạng thái **Testing**, quyền gửi và refresh token hết hạn sau 7 ngày. Để dùng cho buổi chấm, chuyển dự án OAuth sang **In production** trong **Google Auth Platform → Audience → Publish app**. Nếu Google yêu cầu bổ sung thông tin, hoàn tất các mục được báo trong **Branding**. Việc đổi trạng thái OAuth diễn ra trong Google Cloud Console. [Trạng thái phát hành OAuth](https://support.google.com/cloud/answer/15549945)

Sau khi **Audience** hiển thị **In production**, chạy lại `authorize_gmail.py` với OAuth client **Desktop app** và cùng hộp thư gửi. Cấp quyền lại để lưu refresh token mới vào `.env`. Khi triển khai, cập nhật `AUTH_GMAIL_REFRESH_TOKEN` bằng token mới và đặt `AUTH_PUBLIC_URL` bằng URL HTTPS của ứng dụng. Chủ hộp thư gửi là người cấp quyền OAuth. Bài kiểm tra sau deploy dùng một hộp thư nhận khác và kiểm tra cả xác minh đăng ký lẫn quên mật khẩu. [Các trường hợp token hết hiệu lực](https://developers.google.com/identity/protocols/oauth2#expiration)


### Kiểm tra hộp thư khi đăng ký

Đặt `ABSTRACT_EMAIL_API_KEY` ở backend để bật Abstract Email Intelligence API. Khi gửi biểu mẫu đăng ký, backend chỉ gửi địa chỉ email tới Abstract và chỉ dùng trường khả năng nhận thư. Phản hồi `undeliverable / invalid_mailbox` hiện lỗi hộp thư tại ô email. Phản hồi `undeliverable / dns_record_not_found` hướng dẫn người dùng kiểm tra tên miền hoặc thử lại. Khi Abstract vượt giới hạn theo giây, Clarune yêu cầu thử lại trước khi gửi thư. Các kết quả chưa xác định, hết lượt tháng hoặc lỗi kết nối vẫn tiếp tục qua luồng xác minh bằng thư. Gửi lại thư xác minh và đặt lại mật khẩu dùng cấu hình gửi thư hiện có.

Giữ khóa trong `.env` hoặc biến môi trường bí mật trên Render. Xóa biến và khởi động lại để tắt kiểm tra. Mỗi tiến trình backend dùng tối đa một yêu cầu Abstract mỗi giây, với tổng thời gian chờ tối đa mười giây. Nếu quá bốn giây chưa kết nối được, backend thử kết nối lại một lần trong thời gian còn lại. Không tự gọi lại khi chờ đọc phản hồi quá hạn hoặc gặp HTTP 429.
