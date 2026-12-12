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

## Phiên 5 — Sửa lỗi quyền truy cập khi Agent nhận phiếu (SCRUM-53)

- **Thời gian** — 10/12/2026
- **Tác giả** — Phan Gia Phúc
- **Công cụ/Model** — OpenAI Codex (GPT-6)
- **Prompt đã khử dữ liệu nhạy cảm** — Dùng Git và GitHub CLI trên máy để đọc bình luận mới nhất của PR #41, sửa lỗi và mở PR từ nhánh có tiền tố `fix/`.
- **Nội dung AI tạo** — Sửa `claimTicket` để kiểm tra quyền xem phiếu trước khi cập nhật người phụ trách. Bổ sung kiểm thử API cho ca `RPT-CLAIM-05` và chỉnh ca tranh nhận phiếu để hai giao dịch PostgreSQL cùng thấy phiếu ở trạng thái `OPEN` trước khi giao dịch thắng hoàn tất.
- **Nội dung tự kiểm chứng & hiệu chỉnh** — Đối chiếu với `MVP_CONTRACTS.md`. CI chạy `TicketPostgresTest` trên PostgreSQL, 10/10 ca đạt. ID phiếu không tồn tại và phiếu đã giao cho Agent khác đều trả `404 RESOURCE_NOT_FOUND` với cùng thông báo “Không tìm thấy phiếu.”. Khi hai Agent tranh nhận phiếu `OPEN`, một yêu cầu trả `200`, yêu cầu còn lại trả `409 TICKET_VERSION_CONFLICT`. Phiên bản phiếu tăng một lần và lịch sử chỉ có một sự kiện `CLAIMED`.
- **Minh chứng/Commit** — `381f905` (sửa quyền nhận phiếu và kiểm thử PostgreSQL). [Góp ý trên PR #41](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/pull/41#issuecomment-7579781200) · [PR #48](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/pull/48) · [Kết quả kiểm thử backend](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/actions/runs/48506269412/job/149012845414).

### Hiệu chỉnh sau khi thử bằng hai trình duyệt ngày 11/12/2026

Ca PostgreSQL trước đó giữ giao dịch đầu mở cho đến khi giao dịch thứ hai chờ cập nhật. Gia Phúc phát hiện một trường hợp khác trên UI: cả hai Agent đã mở phiếu nhưng Agent thứ hai bấm nhận sau khi yêu cầu đầu hoàn tất. Codex chạy lại bằng hai phiên Edge riêng với API thật trên localhost và PostgreSQL riêng. Trên commit `677dfe5`, hai yêu cầu lần lượt trả `200` và `404`. Sau khi UI gửi lại `claimReceipt` của phiên bản đã xem, cùng ca kiểm thử trả `200` và `409 TICKET_ALREADY_CLAIMED`. Agent thứ hai thấy thông báo và quay về hàng đợi, lịch sử có đúng một sự kiện `CLAIMED`. Minh chứng: `frontend/tests/ticket/real-api.spec.ts` và 11/11 ca trong `TicketPostgresTest` đạt trên máy.

## Phiên 6 — Bổ sung minh chứng kiểm thử phiếu cho Template 3 (SCRUM-72)

- **Thời gian** — 12/12/2026
- **Tác giả** — Phan Gia Phúc
- **Công cụ/Model** — OpenAI Codex (GPT-6)
- **Prompt đã khử dữ liệu nhạy cảm** — Chạy lại các ca kiểm thử phiếu trên localhost. Chụp giao diện và phần General của request tương ứng trong tab Network, rồi cập nhật mục 3.2 của Template 3. Với ca 46, thử tạo ghi chú nội bộ từ phiên Customer trên cùng mã phiếu dù phiếu đã đóng.
- **Nội dung AI tạo** — Thay bảng minh chứng của 15 ca bằng ảnh giao diện và ảnh Network. Chú thích ghi mã phiếu, vai trò, thao tác và mã HTTP. Với thao tác gửi request trực tiếp từ phiên thử, ghi rõ điều kiện chạy trong báo cáo.
- **Nội dung tự kiểm chứng & hiệu chỉnh** — Ở ca 37, hai Agent cùng nhận HD-1000048. A nhận thành công (HTTP 200), B thấy “Yêu cầu đã có nhân viên khác tiếp nhận” (HTTP 409). Phiếu do A phụ trách, phiên bản tăng lên 1 và lịch sử có đúng một sự kiện `CLAIMED`. Cập nhật kết quả trên localhost thành Passed. Ở ca 46, ảnh ban đầu chỉ ghi nhận HTTP 200 khi Customer mở chi tiết HD-1000054. Chạy lại khi phiếu ở trạng thái `CLOSED`, gửi request `POST` tạo ghi chú `INTERNAL` từ phiên Customer và ghi nhận HTTP 403. Bổ sung ảnh General của chính request này vào Hình 46.2.
- **Minh chứng/Commit** — [Template 3, mục 3.2](https://docs.google.com/document/d/1xczx2-ZIpk1optPVunAbMWxj3WDv2yXIVjYA6P-iWA4/edit#heading=h.x6evo75udnfo), ca 37 và Hình 46.2.

## Phiên 7 — Lọc phiếu theo ngày tạo và chọn cách sắp xếp (SCRUM-75)

- **Thời gian** — 12/12/2026
- **Tác giả** — Phan Gia Phúc
- **Công cụ/Model** — OpenAI Codex (GPT-6)
- **Prompt đã khử dữ liệu nhạy cảm** — Đọc `reports/SRS-master.md` và đối chiếu FR-TK-03 với danh sách phiếu hiện tại. Bổ sung phần lọc theo ngày và chọn cách sắp xếp trên cả API và giao diện ở nhánh `feat/ticket-update`.
- **Nội dung AI tạo** — Thêm hai ô **Từ ngày**, **Đến ngày** và bốn lựa chọn sắp xếp theo ngày tạo hoặc lần cập nhật. API áp dụng quyền xem và các bộ lọc trước khi phân trang, dùng thêm ID phiếu để xếp thứ tự khi trùng thời điểm. Nếu không chọn cách sắp xếp, phiếu vừa cập nhật vẫn đứng đầu.
- **Nội dung tự kiểm chứng & hiệu chỉnh** — Chạy Playwright với múi giờ Việt Nam, chọn cả hai ô là ngày 12/12/2026. Đối chiếu request thấy khoảng lọc bắt đầu lúc 17 giờ ngày 11/12 UTC và kết thúc ngay trước 17 giờ ngày 12/12 UTC. Ca PostgreSQL lấy được phiếu tạo đúng đầu ngày và sát cuối ngày, loại phiếu tạo lúc 0 giờ ngày hôm sau. Từ trang 2, đổi cách sắp xếp rồi xóa khoảng ngày, danh sách trở về trang đầu và giữ từ khóa “Bảo hành TV”.
- **Minh chứng/Commit** — `6d058fc` (bộ lọc và sắp xếp), các ca trong `TicketPostgresTest` và `frontend/tests/ticket/customerListRecovery.spec.ts`.

## Phiên 8 — Đính kèm tệp khi tạo phiếu và kiểm tra quyền tải xuống (SCRUM-80)

- **Thời gian** — 12/12/2026
- **Tác giả** — Phan Gia Phúc
- **Công cụ/Model** — OpenAI Codex (GPT-6)
- **Prompt đã khử dữ liệu nhạy cảm** — Kiểm tra bước đính kèm tệp trong UC-05. Bổ sung thao tác chọn tệp khi Customer tạo phiếu và tải lại tệp từ màn chi tiết.
- **Nội dung AI tạo** — Giữ cách gửi JSON khi Customer không chọn tệp. Khi có tệp, giao diện gửi kèm một ảnh PNG, JPEG hoặc tệp PDF tối đa 10 MiB. Backend kiểm tra nội dung tệp và lưu tên cùng dữ liệu tệp vào PostgreSQL trong giao dịch tạo phiếu. Mỗi lần tải xuống, API kiểm tra lại quyền xem phiếu.
- **Nội dung tự kiểm chứng & hiệu chỉnh** — Chạy Playwright với API thật trên localhost. Sau khi chọn nhầm tệp và sửa lại, Customer gửi được phiếu mà không phải nhập lại tiêu đề và mô tả. Tên tiếng Việt và nội dung ảnh tải về trùng với tệp đã gửi. Sau khi Admin phân công lại, Agent mới tải được ảnh, Agent cũ và Customer khác đều nhận HTTP 404. Khi thử riêng bước kiểm tra dung lượng, tệp rỗng bị từ chối, ảnh đúng 10 MiB được nhận và ảnh vượt 1 byte trả lỗi HTTP 413.
- **Minh chứng/Commit** — `f335364` (migration V11, API và giao diện), các ca trong `TicketPostgresTest` và `frontend/tests/ticket/real-api.spec.ts`.

## Phiên 9 — Chỉnh mức ưu tiên và ghi lịch sử xử lý phiếu (SCRUM-81)

- **Thời gian** — 12/12/2026
- **Tác giả** — Phan Gia Phúc
- **Công cụ/Model** — OpenAI Codex (GPT-6)
- **Prompt đã khử dữ liệu nhạy cảm** — Đối chiếu US-15 với cách hệ thống gán mức ưu tiên khi tạo phiếu. Cho nhân viên phụ trách chỉnh lại mức ưu tiên trên màn chi tiết. Ghi quy tắc xử lý vào tài liệu API, giữ nguyên phần FR và UC trong SRS.
- **Nội dung AI tạo** — Bổ sung `PATCH /api/v1/tickets/{id}/priority` và hộp thoại chọn mức Thấp, Bình thường hoặc Cao cho Agent phụ trách và Admin. Hệ thống tự gán mức Khẩn cấp khi tạo phiếu. Nếu phân loại chưa đúng, nhân viên có thể chuyển về một trong ba mức trên. Backend kiểm tra phiên bản phiếu rồi lưu mức mới và sự kiện `PRIORITY_CHANGED` trong cùng giao dịch.
- **Nội dung tự kiểm chứng & hiệu chỉnh** — Trên localhost, Agent nhận phiếu Khẩn cấp, đổi sang mức Cao rồi mở lịch sử để kiểm tra mức cũ, mức mới, người thao tác và thời điểm. Ca PostgreSQL cho Agent và Admin cùng sửa một phiên bản phiếu, chỉ một yêu cầu thành công và lịch sử có đúng một lần đổi ưu tiên. Customer, Agent không còn phụ trách và người gửi lại phiên bản cũ đều không sửa được phiếu.
- **Minh chứng/Commit** — `d3f9391` (đổi ưu tiên và ghi lịch sử), `frontend/tests/ticket/priority.spec.ts` và [quy tắc đổi mức ưu tiên trong MVP_CONTRACTS](../../reports/MVP_CONTRACTS.md#4-ticket-mutation-và-claim).

## Phiên 10 — Bổ sung API thống kê phiếu cho Admin (SCRUM-82)

- **Thời gian** — 12/12/2026
- **Tác giả** — Phan Gia Phúc
- **Công cụ/Model** — OpenAI Codex (GPT-6)
- **Prompt đã khử dữ liệu nhạy cảm** — Kiểm tra UC-17. Chỉ cài đặt API để Admin xem thống kê phiếu theo trạng thái và người phụ trách.
- **Nội dung AI tạo** — Cài đặt `GET /api/v1/admin/analytics/tickets/summary` cho Admin đang hoạt động. API trả thời điểm lấy số liệu, tổng số phiếu, số phiếu theo năm trạng thái và theo người phụ trách. Dùng một truy vấn PostgreSQL để đếm cả hai cách, tách riêng nhóm “Chưa phân công” và giữ các phiếu còn gắn với nhân viên đã bị vô hiệu hóa.
- **Nội dung tự kiểm chứng & hiệu chỉnh** — Khi chưa có phiếu, tổng và cả năm trạng thái đều bằng 0. Với 6 phiếu thử, một Agent phụ trách 3 phiếu, Agent đã bị vô hiệu hóa còn 2 phiếu và 1 phiếu chưa phân công. Cộng theo trạng thái cũng được 6 phiếu. Gọi API khi chưa đăng nhập nhận HTTP 401, Customer và Agent nhận HTTP 403. Chạy lại `TicketPostgresTest` trên máy, 22/22 ca đạt.
- **Minh chứng/Commit** — `30e8e5e` (API thống kê), hai ca `onlyActiveAdminsCanReadTicketAnalytics` và `analyticsCountsEveryStatusAndKeepsDisabledAndUnassignedGroups` trong `TicketPostgresTest`.

### Đối chiếu với Jira sau khi chạy thử

Đối chiếu lần lượt tiêu chí nghiệm thu của SCRUM-75, SCRUM-80, SCRUM-81 và SCRUM-82 với mã nguồn và các ca đã chạy. Riêng SCRUM-82, phần giao diện D03 được tách sang SCRUM-83 và giao cho Quý Phúc. Còn hai trường hợp chưa có ca kiểm thử tự động riêng là chuyển trang khi nhiều phiếu trùng thời điểm và mất kết nối giữa lúc tải tệp lên.

Cả bốn commit trên `feat/ticket-update` ban đầu cùng ghi SCRUM-36. Codex sửa mã Jira trong từng commit rồi dùng Git đối chiếu với bản trước khi sửa, nội dung các tệp giữ nguyên.

### Hiệu chỉnh sau khi đối chiếu với màn D03 (SCRUM-82, SCRUM-83)

Gia Phúc yêu cầu đối chiếu API trong [PR #64](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/pull/64) với [mẫu phản hồi D03](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/87f76f7f7cd2421f6c259ec2716e097f69250e04/reports/04-api-contract.md#L91-L122) trên nhánh `feat/ui-d03-ticket-analytics`. Bản đầu trả `byStatus` dưới dạng đối tượng và thêm một dòng “Chưa phân công” vào `byAssignee`. Trong khi đó, màn D03 tìm từng trạng thái trong một mảng và tự thêm dòng này từ `unassignedCount`. Codex sửa API để trả đủ năm cặp `status`, `count` trong mảng `byStatus` và tách số phiếu chưa phân công ra khỏi danh sách nhân viên.

Chạy lại `TicketPostgresTest` với MockMvc và PostgreSQL trên máy, 22/22 ca đạt. Khi chưa có phiếu, cả năm trạng thái đều có số đếm bằng 0, `byAssignee` rỗng và `unassignedCount` bằng 0. Với 6 phiếu thử, API trả đúng hai nhân viên phụ trách 3 và 2 phiếu, kể cả nhân viên đã bị vô hiệu hóa. Cộng thêm 1 phiếu chưa phân công thì khớp với tổng theo trạng thái. Chưa chạy ghép giao diện D03 với API thật. Minh chứng là commit `049d3f6` và ca `analyticsCountsEveryStatusAndKeepsDisabledAndUnassignedGroups`.
