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

## Phiên tích hợp — Kiểm tra luồng phiếu giữa PR #36, #38 và #41 (SCRUM-36, SCRUM-70)

- **Thời gian** — 09/12/2026
- **Tác giả** — Phan Gia Phúc
- **Công cụ/Model** — OpenAI Codex (GPT-6)
- **Prompt đã khử dữ liệu nhạy cảm** — Đối chiếu các góp ý với mã hiện tại, sửa những mục còn thiếu và ghép giao diện PR #36 vào nhánh PR #41. Giữ hộp thoại gửi câu hỏi cho khách, quyền đóng phiếu của Admin và lịch sử trạng thái phía Customer.
- **Nội dung AI tạo** — Giới hạn lượt gọi AI và độ dài dữ liệu gửi đi, khôi phục cache tóm tắt bị lỗi và kiểm tra lại quyền trước khi lưu kết quả. Chỉ Admin thấy gợi ý phân công trên phiếu `OPEN` chưa gán khi Agent còn hoạt động. Khi Agent gửi phản hồi từ bản nháp, backend đối chiếu phiên bản phiếu và kiểm tra các nguồn còn công bố. Migration bổ sung sequence cấp mã phiếu và cột lưu phiên bản phiếu lúc tạo gợi ý. Khi ghép giao diện, bổ sung kiểm tra độ dài câu hỏi và xử lý riêng các mốc trạng thái của Customer vì dữ liệu này không có `actorId`.
- **Nội dung tự kiểm chứng & hiệu chỉnh** — CI chạy PostgreSQL trên commit `46c4e01`, đạt 182/182 test backend. Bản ghép #36 vào #41 build thành công bằng TypeScript và Vite. Khi chạy Playwright, phép kiểm tra đóng hộp thoại ban đầu đếm cả hộp thoại khác trên màn hình. Sau khi chọn đúng hộp thoại “Yêu cầu thêm thông tin” theo tên, ca kiểm thử trên Edge với API giả lập đã đạt: request `REQUEST_INFO` có câu hỏi đã bỏ khoảng trắng thừa và đúng phiên bản, còn Admin gửi được `CLOSE` cho phiếu đã giải quyết.
- **Minh chứng/Commit** — `46c4e01` (quyền, hạn mức AI và kiểm tra khi gửi), `7d948dc` (kiểm thử hồi quy), `6a7be96` (câu hỏi và kiểu sự kiện), `6a85b4d` (ghép giao diện), `1340c20` (lưu câu hỏi và đổi trạng thái trong cùng giao dịch). [Kết quả kiểm thử backend](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/actions/runs/48332652892/job/148405054386) · [PR #41](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/pull/41).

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

