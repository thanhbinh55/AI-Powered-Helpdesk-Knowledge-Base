# Nhật ký sử dụng AI — Code MVP & Template 3 (Phan Gia Phúc - `24120503`)

> Ghi nhận các phiên làm việc với AI phục vụ cài đặt mã nguồn MVP & kiểm thử Template 3.
> Mỗi phiên ghi đủ 7 trường: Thời gian, Tác giả, Công cụ/Model, Prompt đã khử dữ liệu nhạy cảm, Nội dung AI tạo, Nội dung tự kiểm chứng & hiệu chỉnh, Minh chứng/Commit.

## Phiên V8 — Phân loại, gợi ý nhân viên và tóm tắt phiếu

- **Thời gian** — 09/12/2026
- **Tác giả** — Phan Gia Phúc
- **Công cụ/Model** — OpenAI Codex (GPT-6)
- **Prompt đã khử dữ liệu nhạy cảm** — Khi Customer tạo phiếu, phân loại theo bảy danh mục và gợi ý Agent ít tải nhất qua cổng Identity của PR #37. Giữ phiếu ở trạng thái `OPEN`. Bổ sung API tóm tắt cho Agent và Admin theo kiểu dữ liệu của PR #36, lưu cache theo phiên bản phiếu và viết kiểm thử PostgreSQL.
- **Nội dung AI tạo** — Viết migration V8 và cập nhật luồng tạo phiếu. Lệnh gọi LLM để phân loại có thời hạn 3 giây, dùng quy tắc dự phòng khi hết hạn. Các từ khóa cháy nổ, rò điện và mất nguồn cho mức `URGENT`. Endpoint `POST /api/v1/tickets/{id}/ai-summary` tóm tắt trao đổi PUBLIC, trả về `summary`, `keyPoints` và `nextAction`, rồi lưu kết quả theo `ticket.version`.
- **Nội dung tự kiểm chứng & hiệu chỉnh** — Đối chiếu ba trường tóm tắt với `frontend/src/types/api.ts` của PR #36 và bổ sung `URGENT` vào ràng buộc PostgreSQL cùng kiểu ưu tiên TypeScript. CI chạy PostgreSQL 16 với `AI_MODE=mock`, đạt 178/178 test backend. Các ca mới kiểm tra phiếu vẫn chưa được giao sau khi có gợi ý, cache được dùng lại ở cùng phiên bản và được tạo lại sau khi thêm tin nhắn. Kiểm tra quyền đọc cả khi đã có cache và xác nhận ghi chú INTERNAL không xuất hiện trong tóm tắt. Chưa chạy với nhà cung cấp AI thật.
- **Minh chứng/Commit** — `921096c` (phân loại và gợi ý nhân viên), `578001e` (API tóm tắt và cache), `1a8b713` (kiểm thử). [PR #38](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/pull/38) · [Kết quả kiểm thử backend](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/actions/runs/48214812941/job/147999824885).

### Hiệu chỉnh theo review của Shinkiisme

- Tách bước phân loại khỏi giao dịch ghi phiếu. Chỉ Agent và Admin được thấy ID và tên nhân viên gợi ý. Hai yêu cầu tóm tắt đồng thời trên cùng máy chủ dùng chung kết quả cho phiên bản phiếu hiện tại.
- Bổ sung ca PostgreSQL với pool chỉ có một kết nối để kiểm tra truy vấn khác vẫn chạy khi provider đang chờ. Kiểm tra hai lượt gọi tóm tắt đồng thời và quyền đọc gợi ý qua API. Minh chứng: `4141073`.

### Bổ sung sau đối chiếu với các PR tích hợp

Đã siết quyền xem gợi ý định tuyến, giới hạn lượt gọi và kích thước dữ liệu gửi AI, xử lý cache lỗi và kiểm tra lại quyền trước khi ghi. Khi Agent gửi gợi ý, giao dịch đối chiếu phiên bản phiếu, nguồn còn công bố và tài khoản đang hoạt động. V9 thêm sequence cấp mã phiếu và cột phiên bản của bản nháp. Minh chứng: `46c4e01`, các ca PostgreSQL trong `TicketAiConcurrencyPostgresTest` và `SuggestionWorkflowPostgresTest`.

## Phiên 1 — Cài đặt và kiểm thử vòng đời ticket (SCRUM-36)

- **Thời gian** — 03/12/2026
- **Tác giả** — Phan Gia Phúc
- **Công cụ/Model** — OpenAI Codex (GPT-6)
- **Prompt đã khử dữ liệu nhạy cảm** — Đọc task cá nhân và Template 2, triển khai UC-05 đến UC-10 cho Customer, Agent và Admin. Kiểm tra xung đột phiên bản và giới hạn quyền đọc ghi chú nội bộ.
- **Nội dung AI tạo** — Cài đặt thực thể, truy vấn, dịch vụ Ticket và các màn tạo, nhận, phân công, trao đổi, chuyển trạng thái phiếu. Khi tạo phiếu, dịch vụ lưu ticket ở trạng thái `OPEN`, tin PUBLIC đầu tiên và sự kiện `TICKET_CREATED` trong cùng giao dịch.
- **Nội dung tự kiểm chứng & hiệu chỉnh** — Đối chiếu phạm vi P0 và giữ mức ưu tiên mặc định `NORMAL`. Dùng kiểm thử PostgreSQL để kiểm tra các cập nhật cạnh tranh và việc lọc tin PUBLIC khi lấy ngữ cảnh cho AI. Bổ sung kiểm thử mã HTTP 409 và sửa phiếu phân công để hiển thị người yêu cầu cùng trạng thái sau khi phân công.
- **Minh chứng/Commit** — `dd417f9` (nghiệp vụ), `14514dc` (kiểm thử PostgreSQL), `1fa8af1` (giao diện), `82859e2` (kiểm thử HTTP), `021d56e` (phiếu phân công).

## Phiên 2 — Điều phối giao dịch áp dụng và bỏ gợi ý (SCRUM-56)

- **Thời gian** — 04/12/2026
- **Tác giả** — Phan Gia Phúc
- **Công cụ/Model** — OpenAI Codex (GPT-6)
- **Prompt đã khử dữ liệu nhạy cảm** — Cài đặt hai route gửi tin và bỏ gợi ý trong `WorkflowController`. Khi gửi phản hồi từ gợi ý, khóa ticket trước, khóa gợi ý sau, lưu tin PUBLIC và chuyển gợi ý sang `APPLIED` trong cùng giao dịch.
- **Nội dung AI tạo** — Cài đặt `ApplySuggestionWorkflowService` với thứ tự `lockTicket → lockGenerated → appendSuggestionReply → markApplied`. Nối thao tác bỏ gợi ý qua cổng AI và bổ sung kiểm thử giao dịch giữa hai module.
- **Nội dung tự kiểm chứng & hiệu chỉnh** — Chạy bộ kiểm thử backend, 82/82 test đạt. Các ca PostgreSQL kiểm tra quyền phụ trách, rollback khi giao dịch lỗi và kết quả khi hai thao tác cùng tranh một gợi ý.
- **Minh chứng/Commit** — `0641927` (workflow), `2b719f5` (kiểm thử giao dịch và cạnh tranh). Các ca kiểm thử nằm trong `SuggestionWorkflowPostgresTest`.

## Phiên 3 — Nối Copilot vào App.tsx theo phản hồi của reviewer (SCRUM-56)

- **Thời gian** — 04/12/2026
- **Tác giả** — Phan Gia Phúc
- **Công cụ/Model** — OpenAI Codex (GPT-6)
- **Prompt đã khử dữ liệu nhạy cảm** — Kiểm tra việc dùng dữ liệu mock trong `App.tsx` và sửa theo yêu cầu của reviewer. Workspace phải dùng UUID của phiếu từ API và truyền `suggestionId` đến handler khi nhân viên gửi phản hồi từ gợi ý.
- **Nội dung AI tạo** — Nối danh sách, phiếu đang chọn và số đếm với `ticketApi`. Handler trong `App.tsx` gọi `aiWorkflowApi.applySuggestionAndSendReply` cho phản hồi PUBLIC có gợi ý. Sau **Bỏ gợi ý → Tiếp tục soạn thủ công**, giao diện giữ phần văn bản đã sửa và gỡ liên kết đến gợi ý.
- **Nội dung tự kiểm chứng & hiệu chỉnh** — Build frontend và chạy trình duyệt với backend, PostgreSQL cùng gợi ý `GENERATED` được tạo sẵn. Giả lập lỗi gửi rồi thử lại, đối chiếu DB thấy đúng một tin PUBLIC có `sourceSuggestionId` và gợi ý ở trạng thái `APPLIED`. Kiểm tra thao tác bỏ gợi ý chuyển sang `DISCARDED`, giữ nội dung để gửi thủ công. Ghi chú INTERNAL gửi riêng và không xuất hiện trong hội thoại của Customer.
- **Minh chứng/Commit** — `8df4dfb` (bản nháp và thao tác Copilot), `617c3cb` (handler trong App và UUID từ API).

## Phiên 4 — Sửa màn chi tiết phiếu sau khi chạy thử (SCRUM-36)

- **Thời gian** — 09/12/2026
- **Tác giả** — Phan Gia Phúc
- **Công cụ/Model** — OpenAI Codex (GPT-6)
- **Prompt đã khử dữ liệu nhạy cảm** — Đối chiếu góp ý trên bản `1890108` với `origin/main` và mở ứng dụng trên localhost để kiểm tra phần còn thiếu. Tạo nhánh `fix/ticket-detail-giaphuc` và tách commit theo từng thay đổi.
- **Nội dung AI tạo** — Bổ sung quyền xác nhận đóng phiếu `RESOLVED` cho Admin. Khi nhân viên yêu cầu thêm thông tin, giao diện mở ô nhập câu hỏi. Backend lưu câu hỏi PUBLIC và chuyển phiếu sang `WAITING_CUSTOMER` trong cùng giao dịch. Hội thoại của Customer dùng lại cách hiển thị mốc thời gian của màn nhân viên. API chỉ trả các lần đổi trạng thái trên phiếu của chính khách.
- **Nội dung tự kiểm chứng & hiệu chỉnh** — Gia Phúc thử trên cổng khách và xác nhận thanh tiến trình tự cập nhật. Đối chiếu với hội thoại thấy còn thiếu thời điểm đổi trạng thái, nên giữ thanh tiến trình và bổ sung mốc ngay giữa các tin nhắn. Codex chạy `TicketPostgresTest` trên PostgreSQL, 7/7 ca đạt, gồm từ chối câu hỏi trống, giới hạn quyền đóng phiếu và quyền đọc lịch sử. Build frontend thành công. Chạy thêm 3 ca trên Edge với API giả lập cho thao tác Admin đóng phiếu, nhân viên gửi câu hỏi và khách xem mốc trạng thái, cả 3 ca đạt.
- **Minh chứng/Commit** — `f441db5` (Admin đóng phiếu), `b9cf819` (gửi câu hỏi và chuyển trạng thái), `aecca18` (mốc trạng thái trong hội thoại khách).

### Đối chiếu góp ý trên localhost trước khi sửa

Gia Phúc và Codex đối chiếu bản được góp ý (`1890108`) với `origin/main` tại `098d5d9` và chọn mốc sau để tách nhánh vì đã có giao diện phiếu v3. Ở màn Admin, phiếu đã giải quyết thiếu nút **Xác nhận đóng** (#6). Trên phiếu đang xử lý, nút **Yêu cầu thêm thông tin** vẫn bật khi ô phản hồi trống và gọi chuyển trạng thái ngay (#17). Ở màn Customer, Gia Phúc thử và thấy thanh tiến trình tự cập nhật (#13), nhưng hội thoại của một phiếu đã giải quyết chỉ hiện tin mở đầu. Vì vậy, phần sửa #23 bổ sung thời điểm đổi trạng thái giữa các tin nhắn. Minh chứng đối chiếu: [Góp ý giao diện Clarune](https://claude.ai/artifact/F243uLRC3wygqrEUiiCvZz).

### Bổ sung sau khi ghép PR #36

Đã ghép giao diện #36 vào #41, giữ câu hỏi công khai khi yêu cầu bổ sung thông tin, quyền đóng phiếu của Admin và lịch sử trạng thái của Customer. Build TypeScript/Vite trên máy thành công. Ca Playwright mới kiểm tra nội dung request và phiên bản gửi từ hai hộp thoại. Minh chứng: `6a7be96`, `6a85b4d`.

Sau khi ghép, bổ sung `@Transactional` cho phương thức nhận câu hỏi để tin PUBLIC và trạng thái `WAITING_CUSTOMER` được lưu cùng nhau. Trong ca Playwright, chọn đúng hộp thoại **Yêu cầu thêm thông tin** theo tên trước khi kiểm tra nút **Gửi câu hỏi** và nội dung gửi đi. Minh chứng: `a8c8b99`.
