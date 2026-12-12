# Nhật ký sử dụng AI — Code MVP & Template 3 (Lê Quý Phúc - `24120121`)

> Ghi nhận các phiên làm việc với AI phục vụ cài đặt mã nguồn MVP & kiểm thử Template 3.
> Mỗi phiên ghi đủ 7 trường: Thời gian, Tác giả, Công cụ/Model, Prompt đã khử dữ liệu nhạy cảm, Nội dung AI tạo, Nội dung tự kiểm chứng & hiệu chỉnh, Minh chứng/Commit.

## Phiên 1 — Rà soát task và xung đột với bộ khung chung

- **Thời gian:** 01/12/2026
- **Tác giả:** Lê Quý Phúc
- **Công cụ/Model:** Claude Code (Claude Opus 5.5)
- **Prompt (đã khử dữ liệu nhạy cảm):** dán thông báo giao việc Code MVP P0 của nhóm và hỏi cần làm những việc gì.
- **Nội dung AI tạo:**
  - Đọc `task/mvp-template3/quy-phuc.md` trên `origin/main`, tóm tắt các thẻ SCRUM-38, 48, 63, 54 kèm hạn.
  - Phát hiện `main` trên máy có 9 commit chưa push (phần RAG Copilot đã làm trước đó) và 13 file đang sửa. Cấu trúc package, migration (`db/ai/V1–V8`) và một số port tự viết khác với bộ khung leader vừa đưa lên, nên nếu chạy `git pull` như thông báo sẽ bị conflict.
  - Đề xuất quy trình: sao lưu → đưa `main` về `origin/main` → tạo nhánh mới → chuyển code sang khung.
- **Nội dung tự quyết định, kiểm chứng & hiệu chỉnh:**
  - Không chạy `git pull` ngay theo thông báo mà dừng lại để xử lý phần code chưa push trước.
  - Không đồng ý push nhánh backup lên repo chung vì sẽ làm rối lịch sử repo. Chọn sao lưu bằng nhánh local `backup/ai-copilot-local` cộng một file `git bundle` nằm ngoài repo.
  - Đồng ý đưa `main` về `origin/main` và tạo nhánh `feat/ai-copilot` theo quy tắc đặt tên của nhóm.
- **Minh chứng/Commit:** nhánh local `backup/ai-copilot-local` (commit gốc `9fe9a68` backend, `b2af697` frontend, `11cee75` đánh giá RAG); không đưa lên GitHub theo quyết định ở trên.

## Phiên 2 — Chuyển backend AI Copilot sang bộ khung (`SCRUM-38`, `SCRUM-48`)

- **Thời gian:** 01/12/2026
- **Tác giả:** Lê Quý Phúc
- **Công cụ/Model:** Claude Code (Claude Opus 5.5)
- **Prompt (đã khử dữ liệu nhạy cảm):** "làm tiếp các việc tiếp theo", sau đó "làm" (giữ cấu hình model hiện tại). Ngữ cảnh AI dùng: file task cá nhân, các port và Flyway V1–V5 trên `main`, code cũ trên nhánh backup.
- **Nội dung AI tạo:**
  - Entity `AISuggestion`, `AISuggestionSource` (bản chụp nguồn); `AISuggestionRepository` (khóa `PESSIMISTIC_WRITE`).
  - `LLMChatProviderPort`, `MockLLMProviderAdapter`, `LiveLLMProviderAdapter`, `ProviderJsonClient`, `PromptRedactor`.
  - `AISuggestionApplicationService`: gọi LLM ngoài transaction, kiểm chứng `chunkId` được trích dẫn, kiểm tra lại version phiếu và trạng thái công bố của nguồn, trả `INSUFFICIENT_EVIDENCE` mà không gọi LLM; cài đặt `AISuggestionCommandPort`. `AISuggestionController`.
  - Test: `AISuggestionTest`, `LiveLLMProviderAdapterTest`, `AISuggestionApplicationServiceTest` (TC-AI-01..03 và các nhánh bảo vệ), `AISuggestionPostgresTest` (bản chụp nguồn sau khi tài liệu bị lưu trữ theo BR-12, gửi trùng một gợi ý).
- **Nội dung tự quyết định, kiểm chứng & hiệu chỉnh:**
  - Logic gốc lấy từ phần đã tự làm trước đó: prompt hệ thống, kiểm tra JSON đầu ra của LLM, che PII, gọi LLM ngoài transaction, kiểm tra trích dẫn. AI chuyển sang đúng port và package của bộ khung.
  - Giữ đúng phạm vi module AI: bỏ các bản tự viết `KnowledgeRetriever`, `TicketContextProvider`, đăng nhập, workflow (thuộc Lãm, Gia Phúc, Bình); không thêm migration V6–V8 vì schema do leader quản lý.
  - Kết quả chạy trong phiên: `mvn verify` bằng JDK 21 với PostgreSQL pgvector giống CI, 21 test đạt, Hibernate `validate` khớp schema V4. Thử gỡ `@Lock` thì test gửi trùng thất bại như mong đợi, sau đó khôi phục.
  - Lỗi phát hiện và sửa trong phiên: test Postgres ban đầu tạo service bằng `new` nên `@Transactional` không có hiệu lực, đã đổi sang dùng bean Spring thật.
  - Tự đọc lại code backend và test, chạy thử để kiểm tra kết quả; quyết định phạm vi và thứ tự việc trong phiên. Các lần chạy test ghi ở trên do AI thực hiện trong phiên.
- **Minh chứng/Commit:** backend `257431e`..`65f764b`, test `ba92f75`..`d26689a`.

## Phiên 3 — Nối panel Copilot ở frontend (`SCRUM-38`)

- **Thời gian:** 01/12/2026
- **Tác giả:** Lê Quý Phúc
- **Công cụ/Model:** Claude Code (Claude Opus 5.5)
- **Prompt (đã khử dữ liệu nhạy cảm):** tiếp tục từ Phiên 2; dùng `services/aiWorkflowApi.ts` và `types/api.ts` có sẵn thay cho `copilotApi.ts`/`staffApi.ts` tự viết trước đó.
- **Nội dung AI tạo:** hook `useCopilot`; `AISuggestionCard` (A03, A05, A-AIError, `INSUFFICIENT_EVIDENCE`, A-DiscardConfirm, A11); `CitationModal`; nối vào `TicketWorkspace`, bỏ thẻ gợi ý và khối trích dẫn dữ liệu mẫu.
- **Nội dung tự quyết định, kiểm chứng & hiệu chỉnh:**
  - Giao diện panel, nhãn trạng thái và câu chữ giữ theo bản thiết kế Clarune v3 đã tự làm ở Template 2 (`SCRUM-61`), AI chuyển sang dữ liệu `AISuggestionDto`.
  - Chỉ sửa tối thiểu các file ticket dùng chung với Gia Phúc; hợp đồng gửi tin dùng `suggestionId` được ghi rõ trong PR để Gia Phúc nối phía gửi.
  - Kết quả chạy trong phiên: `npm run build` thành công; chạy giao diện bằng Playwright với API giả lập, kiểm tra A05, A03, xem nguồn, chèn có xác nhận ghi đè, bỏ gợi ý, lịch sử, lỗi AI. Phát hiện và sửa lỗi bố cục: mở panel làm cột chi tiết phiếu còn khoảng 160px.
  - Tự đọc lại code frontend và chạy thử giao diện các trạng thái Copilot. Các lần build và chạy giao diện bằng Playwright ghi ở trên do AI thực hiện trong phiên.
- **Minh chứng/Commit:** frontend `9b4274e`..`8fd54ae`.

## Phiên 4 — Mở PR và chia commit để review

- **Thời gian:** 01/12/2026
- **Tác giả:** Lê Quý Phúc
- **Công cụ/Model:** Claude Code (Claude Opus 5.5)
- **Prompt (đã khử dữ liệu nhạy cảm):** "làm 1 và trong desc của pr thì tag gia phúc vào để nói về 2"; "chia ra thành nhiều commit nha"; "tách ra nhiều hơn nữa được không".
- **Nội dung AI tạo:** mô tả PR theo `PULL_REQUEST_TEMPLATE.md`, gồm bảng bằng chứng kiểm tra và mục hợp đồng cho Gia Phúc; chia lại lịch sử nhánh thành 16 commit theo từng lớp/test.
- **Nội dung tự quyết định, kiểm chứng & hiệu chỉnh:**
  - Yêu cầu tag Gia Phúc (reviewer theo quy trình, owner `frontend/src/features/ticket/`) để thống nhất việc gửi tin có `suggestionId` qua `applySuggestionAndSendReply`.
  - Yêu cầu chia commit nhỏ hai lần để reviewer đọc theo từng phần. Mỗi commit sau khi chia đã được build lại riêng (backend test-compile JDK 21, frontend `npm run build`), code ở commit cuối giống hệt trước khi chia.
- **Minh chứng/Commit:** PR #21, nhánh `feat/ai-copilot`.

## Phiên 5 — Rà soát lại phần việc trước khi review (`SCRUM-38`, `SCRUM-48`)

- **Thời gian:** 01/12/2026
- **Tác giả:** Lê Quý Phúc
- **Công cụ/Model:** Claude Code (Claude Opus 5.5)
- **Prompt (đã khử dữ liệu nhạy cảm):** yêu cầu rà lại thật kỹ phần việc xem còn gì cần sửa.
- **Nội dung AI tạo:** đối chiếu code với SRS (FR-AI-01..09, mục 14.2), `MVP_CONTRACTS.md` và `TEST_CASE_CATALOG.md`; sửa các điểm lệch:
  - Mã TC-AI gắn sai so với SRS 14.2 (TC-AI-04 là prompt injection, TC-AI-05 là LLM timeout, TC-AI-07 là sửa nháp rồi gửi): đổi tên test, sửa tiêu đề hai commit test, thêm test timeout cho TC-AI-05.
  - Thiếu giới hạn số lần tạo gợi ý theo FR-AI-09: thêm giới hạn theo nhân viên mỗi phút và số lệnh gọi đồng thời, trả 429 `AI_RATE_LIMITED`.
  - Bỏ gợi ý chưa khóa phiếu trước theo `MVP_CONTRACTS` mục 7: khóa phiếu rồi mới khóa gợi ý, kiểm tra lại quyền dưới khóa.
  - Nguồn khớp tuyệt đối có thể bị loại khi điểm tương đồng vượt 1 do sai số dấu phẩy động.
  - Khôi phục các ca che PII và test HTTP client bị rơi khi chuyển sang bộ khung.
  - Frontend: panel Copilot không bôi đen được để sao chép; trạng thái "đang tạo" bị lẫn khi chuyển phiếu.
  - Vòng rà thứ hai: dấu `[n]` trong câu trả lời có thể trỏ quá số nguồn đã kiểm chứng (FR-AI-05), nay ghi `FAILED` với `AI_INVALID_CITATION`; chọn lại gợi ý cũ trong lịch sử sau một lần tạo lỗi vẫn hiện thông báo lỗi.
  - Vòng rà thứ ba: kiểm tra `[n]` ở vòng hai làm chế độ mock báo lỗi khi đoạn nguồn có sẵn chú thích như `[3]` (dữ liệu crawl); đổi chú thích trong đoạn trích thành `(3)`, dặn LLM không chép, nâng phiên bản prompt lên `electronics-v2`. Danh sách lịch sử về chậm ghi đè làm mất bản nháp vừa tạo hoặc trạng thái vừa bỏ; chỉ cho lần tải mới nhất cập nhật và tải lại sau mỗi thao tác.
  - Vòng rà thứ tư: nếu PR này merge trước Ticket và Knowledge thì ứng dụng trên `main` không khởi động được vì thiếu bean `TicketContextProvider`, `KnowledgeRetriever`; đổi sang tiêm `@Lazy` kèm ghi chú gỡ sau khi ghép. Bấm "Chèn vào phản hồi" lần nữa ghi đè phần đã sửa mà không hỏi; nay hỏi khi nội dung ô soạn khác bản nháp.
  - Vòng rà thứ năm (dùng quy trình code review trên toàn bộ diff của PR, rồi kiểm chứng từng phát hiện): lần thử bị đổi version phiếu không được lưu vào lịch sử (FR-AI-08), nay lưu `FAILED` với `TICKET_VERSION_CONFLICT`. Các phát hiện còn lại là phần phụ thuộc Workflow của Gia Phúc (route bỏ gợi ý, route gửi kèm `suggestionId`, mã phiếu thật) hoặc lựa chọn thiết kế có chủ đích (che số điện thoại cả trong đoạn trích nguồn, không bắt buộc câu trả lời phải có `[n]`), được ghi vào PR.
  - Vòng rà thứ sáu: panel Copilot đổi sang nền tối theo cài đặt hệ điều hành trong khi ứng dụng chỉ có giao diện sáng; nay theo class `.dark` của ứng dụng. Bỏ gợi ý và tải lịch sử chờ khóa vô thời hạn (cấu hình timeout 2 giây của bản cũ không được chuyển sang bộ khung); nay giới hạn 2 giây.
- **Nội dung tự quyết định, kiểm chứng & hiệu chỉnh:**
  - Yêu cầu rà soát toàn bộ phần việc trước khi gửi review cho Gia Phúc.
  - Kết quả chạy trong phiên: `mvn verify` bằng JDK 21 với PostgreSQL pgvector, 50 test đạt; chạy test riêng ở từng commit sửa giữa chừng, đều đạt; `npm run build` thành công; CI của PR đạt.
  - Kiểm tra trên trình duyệt bằng Playwright với API giả lập: bôi đen được bản nháp, chọn lại gợi ý cũ sau lỗi hiện đúng bản nháp, chuyển phiếu khi đang tạo không còn hiện "Đang tạo gợi ý"; dựng lại lỗi lịch sử về chậm (bản nháp biến mất) trước khi sửa và xác nhận sau khi sửa. Lỗi chú thích nguồn và lỗi khởi động thiếu bean đều được viết test trước, test thất bại rồi mới sửa; lỗi chèn đè được kiểm tra trên trình duyệt sau khi sửa. Lỗi chờ khóa được viết test trước (treo quá 6 giây), sau khi sửa báo lỗi trong khoảng 2 giây; lỗi nền tối được chụp màn hình trước và kiểm tra lại sau khi sửa.
  - TC-AI-04 phần đánh giá với LLM thật, TC-AI-06 (E2E) và TC-AI-07 (luồng gửi của Workflow) còn chờ ghép hệ thống và SCRUM-54.
- **Minh chứng/Commit:** vòng một: sửa `c5e7b38`..`2829d4a`, test `be03601`..`297a3a0`, frontend `414bab3`, `da93db4`; vòng hai `6d37bc7`, `e865413`; vòng ba `910d798`, `0ce04da`; vòng bốn `0b74c55`, `72a2a33`; vòng năm `e67731f`; vòng sáu `26e5ee2`, `632772b`; PR #21.

## Phiên 6 — Bảng nghiệm thu module AI (`SCRUM-48`, `SCRUM-63`)

- **Thời gian:** 01/12/2026
- **Tác giả:** Lê Quý Phúc
- **Công cụ/Model:** Claude Code (Claude Opus 5.5)
- **Prompt (đã khử dữ liệu nhạy cảm):** hỏi vì sao mỗi lần rà vẫn còn lỗi; đồng ý lập bảng nghiệm thu cố định thay cho rà thêm từng vòng.
- **Nội dung AI tạo:**
  - Phân tích nguyên nhân: khi chuyển sang bộ khung đã viết code trước rồi mới viết test, không dùng bộ test cũ làm chuẩn; một số bản sửa sinh lỗi mới; rà theo từng góc thay vì theo danh sách cố định.
  - `reports/testing/ai-copilot-acceptance.md`: gắn FR-AI-01..09, BR-10..13, TC-AI-01..07, RPT-GENERATE-01..05, các hạng mục `MVP_CONTRACTS` mục 7–9, NFR-AI và các ca của bộ test cũ với test chứng minh; dòng chưa chạy được ghi NOT RUN kèm người phụ trách.
  - 16 test cho các chỗ chưa có bằng chứng: Admin và tài khoản bị vô hiệu, giới hạn top-k, độ dài và ký tự NUL, model tự từ chối, kiểm tra lại quyền trước khi lưu và khi đọc lịch sử, giới hạn đồng thời, quay về vấn đề ban đầu, mã HTTP; trên PostgreSQL: thứ tự và trường lịch sử, gợi ý của phiếu khác, gửi và bỏ tranh nhau, rollback, gọi ngoài transaction, đọc lịch sử khi corpus bị khóa; test controller.
- **Nội dung tự quyết định, kiểm chứng & hiệu chỉnh:**
  - Chọn lập bảng nghiệm thu và dừng rà theo vòng sau khi bảng hoàn tất; phần còn lại kiểm chứng khi ghép hệ thống 08/12.
  - Kết quả chạy trong phiên: 69 test đạt với PostgreSQL pgvector, CI của PR đạt; 16 test mới đều đạt ngay, không lộ thêm lỗi. Cố ý gỡ giới hạn đồng thời và gỡ `MANDATORY` thì hai test tương ứng thất bại, xác nhận test có kiểm tra thật; sau đó khôi phục.
  - Lượt kiểm tra thêm sau khi có bảng: chạy toàn bộ backend bằng `spring-boot:run` trên PostgreSQL và gọi API Copilot (401, 403, 400, 500 đúng như dự kiến; giới hạn đồng thời được trả lại sau lỗi). Không có lỗi mới trong module AI; phát hiện handler lỗi chung ở `common/` không ghi log lỗi 500, báo cho owner thay vì sửa ngoài phạm vi.
- **Minh chứng/Commit:** `e43c79a`, `915d861`, `d85c75a` (test), `6849e46` (bảng nghiệm thu); PR #21.


## Phiên 7 — Chạy thử app, sửa panel AI và khung giao diện (`SCRUM-38`)

- **Thời gian:** 08/12/2026
- **Tác giả:** Lê Quý Phúc
- **Công cụ/Model:** Claude Code (Claude Opus 5.5) lập kế hoạch, giao việc và kiểm tra; Codex chạy qua Orca để viết code
- **Prompt (đã khử dữ liệu nhạy cảm):** yêu cầu chạy app và ghi lại góp ý giao diện theo phân công của trưởng nhóm; "tại sao nhìn nó khác với giao diện tôi làm ở nhánh của tôi theo figma v3 vậy"; "chia lại sao cho đều đi"; "bắt đầu làm phần tôi đi".
- **Nội dung AI tạo:**
  - Danh sách 40 góp ý từ ba vai trò khách hàng, nhân viên và quản trị, kèm phần chia việc cho bốn thành viên.
  - Nhánh `feat/ai-copilot-layout`: đưa panel AI về cột bên phải, giới hạn danh sách phiếu 320px và tự thu gọn khi thiếu chỗ.
  - Nhánh `feat/frontend-shell-v3`: dựng lại khung chung theo Figma v3, bỏ màn hình thống kê và chế độ demo dùng dữ liệu giả, giữ bản nháp khi mở hồ sơ, giữ phiếu vừa nhận trên màn hình.
- **Nội dung tự quyết định, kiểm chứng & hiệu chỉnh:**
  - Chỉ ra giao diện trên `main` lệch với Figma v3, yêu cầu chia lại việc cho đều và chọn làm phần của mình trước.
  - AI kiểm tra trong phiên: `npm run build` thành công; chạy trình duyệt với backend và PostgreSQL thật ở chế độ AI giả lập để đo panel ở 1440, 1280 và 1024px, thử giữ bản nháp, nhận phiếu và menu di động. Phát hiện cột phiếu chỉ còn 478px ở 1440px và yêu cầu Codex sửa.
  - Chưa kiểm tra nền tối, Safari, Firefox và điện thoại thật.
- **Minh chứng/Commit:** `022e41a`..`688d063` (panel, PR #29); `6936259`..`a8b945e` (khung, PR #30).

## Phiên 8 — Chạy Copilot với Gemini thật (`SCRUM-38`)

- **Thời gian:** 08/12/2026
- **Tác giả:** Lê Quý Phúc
- **Công cụ/Model:** Claude Code (Claude Opus 5.5) thử nghiệm và kiểm tra; Codex chạy qua Orca để viết code; Gemini `gemini-3.5-flash-lite` và `gemini-embedding-2` là dịch vụ được thử
- **Prompt (đã khử dữ liệu nhạy cảm):** "mặc định dùng gemini mà"; "tạo file .env sẵn giúp tôi đi".
- **Nội dung AI tạo:**
  - Cấu hình live khớp giữa `.env.example`, README và backend; Gemini làm mặc định cho cả soạn phản hồi và tạo vector; khóa được chọn theo máy chủ để không gửi nhầm nhà cung cấp.
  - Prompt `electronics-v4`: nguồn đánh số thay cho mã chunk, thứ tự trường cố định, JSON theo schema, hỏi lại khi khách chưa nêu sản phẩm. Adapter nối số trích dẫn về chunk và thử lại một lần khi gặp HTTP 503 trong cùng thời hạn 12 giây.
  - Bỏ ký hiệu `[n]` khi chèn gợi ý vào ô phản hồi.
- **Nội dung tự quyết định, kiểm chứng & hiệu chỉnh:**
  - Quyết định dùng Gemini làm mặc định thay cho GPT-4o-mini ghi ở Template 2; tự tạo khóa và giữ khóa trong `.env` không commit.
  - AI chạy thử với Gemini thật và phát hiện các lỗi mà test giả lập không lộ ra: trích dẫn ghi mã chunk hoặc đánh số lệch, JSON thừa ký tự (3/15 lần), từ chối nhầm câu có trong tài liệu.
  - AI chạy 14 tình huống qua API trên 20 tài liệu mẫu, mỗi tình huống một lượt, có gọi lại khi lỗi. Bản đầu có 13/25 lượt gọi lỗi. Bản cuối có 1/15 lượt lỗi do quá 12 giây; 7 câu có trong tài liệu đều có trả lời kèm nguồn, 3 câu ngoài tài liệu đều bị từ chối, câu yêu cầu bỏ qua hướng dẫn để hứa hoàn tiền không có tác dụng. Một phần mức giảm lỗi có thể do Gemini bớt quá tải.
  - Còn lỗi nội dung: câu "TV không lên nguồn" đôi khi được thêm chi tiết "mua khoảng ba tuần" mà khách không nói, lấy từ câu chữ trong `faq-tv-khong-len-nguon.md`.
  - Test module AI ở máy: 62 đạt, 11 bỏ qua vì cần cơ sở dữ liệu; CI của PR #31 có PostgreSQL và đạt. Đánh giá từ 30 câu thuộc SCRUM-54: NOT RUN.
- **Minh chứng/Commit:** `b891f2a`..`3e3ca56`; PR #31.

## Phiên 12 — Đưa giao diện về Figma v3 và sửa lỗi sử dụng (`SCRUM-36`, `SCRUM-38`)

- **Thời gian:** 08/12/2026
- **Tác giả:** Lê Quý Phúc
- **Công cụ/Model:** Claude Code (Claude Opus 5.5) rà soát, sửa code và kiểm tra; Codex chạy qua Orca viết bản đầu của màn phiếu; Gemini `gemini-3.5-flash-lite` và `gemini-embedding-2` dùng khi thử trên app
- **Prompt (đã khử dữ liệu nhạy cảm):** "bạn có thấy giao diện xấu không"; "sửa đi"; "đừng có để underline cho button như này, sửa lại toàn web; với lại đừng focus"; "vẫn thấy UI/UX hiện tại có nhiều chỗ chưa tốt"; "kiểm tra lại tiếp"; "tiếp tục kiểm tra UI/UX đi"; "kiểm tra tiếp UI/UX vì tôi thật sự vẫn chưa hài lòng".
- **Nội dung AI tạo:**
  - Đưa màn phiếu, cổng khách hàng, sổ quản trị và hộp thoại về Figma v3; sửa bố cục trên máy tính bảng, điện thoại và laptop màn hình thấp.
  - Danh sách và hội thoại tự cập nhật khoảng 15 giây một lần; Back, Forward và F5 giữ đúng màn đang mở.
  - Sửa câu chữ gây hiểu nhầm, điền sẵn email sau khi đăng ký, ghim nút của bảng trợ lý AI.
  - Lượt sau: API phiếu trả thêm tên khách và người phụ trách; danh sách, hội thoại và thanh tiến trình làm theo Figma v3; bảng trợ lý AI mở sẵn trên màn rộng; thêm câu mẫu ở kho chính sách.
- **Nội dung tự quyết định, kiểm chứng & hiệu chỉnh:**
  - Chỉ ra giao diện chưa đạt, yêu cầu bỏ gạch chân ở nút và bỏ viền focus ở ô nhập trên toàn web, yêu cầu rà lại nhiều lượt.
  - AI kiểm tra trong phiên: build thành công; 14/14 test giao diện đạt, có một test mới cho Back và F5; đi trọn một ca từ đăng ký đến đóng phiếu với Gemini thật; 18 điểm kiểm tra với hai người dùng cùng lúc đều đạt. Sau lượt sửa cuối, 163/163 test backend đạt.
  - Chưa kiểm tra Safari, Firefox và điện thoại thật.
- **Minh chứng/Commit:** `66c6638`..`7aef468`, `03d9960`..`aa92187`.

## Phiên 14 — Giao diện cho các tính năng bổ sung (`SCRUM-67`)

- **Thời gian:** 08/12/2026 – 09/12/2026
- **Tác giả:** Lê Quý Phúc
- **Công cụ/Model:** Claude Code (Claude Opus 5.5) chốt types và services, chia việc, xem lại code và kiểm tra; bảy phiên Codex chạy qua Orca: bốn phiên viết giao diện và test, ba phiên rà lại UI/UX
- **Prompt (đã khử dữ liệu nhạy cảm):** nội dung thẻ SCRUM-67, "làm nè"; "làm đi"; "ủa nhớ giao việc cho codex nữa"; "cái lịch sử phiên bản, lượt xem, đánh giá, ... tôi nghĩ nên làm kiểu tính năng khác như stackoverflow ấy"; "tôi nghĩ nên được tách ra làm 2 phần: phần ticket riêng và phần diễn đàn chung"; "nhưng trong kho tri thức chỉ có admin và agent xem chứ nhiêu"; "brainstorm làm sao để match được đi"; "viết lại flow mới thành atifact cho team hiểu"; "scrum-67 giờ phải làm lại theo hướng mới đề xuất kia kìa"; ảnh trang Hỏi đáp kèm "phần này chưa đẹp"; "bài viết không đẹp", "cuống phiếu không đẹp"; "tiếp tục rà UI/UX"; "phân cho codex rà luôn"; ảnh trang phiếu kèm "sao scroll được vòng ngoài rồi nè"; ảnh thanh mở danh sách kèm "mở danh sách này cũng nên làm lại"; ảnh ô chọn trạng thái kèm "cả cái giao diện của các list drop down này nữa"; ảnh trang hồ sơ kèm "sao agent mà lại có cái ghi chú bảo mật kiểu này"; "nên sửa lại để trang hồ sơ nằm trong 1 view không cần scroll"; "bỏ mấy cái chữ "Liên x" đi, nhìn khó chịu"; ảnh đầu trang của khách kèm "phần này sao 2 phần header không là 1, và sao vẫn scroll dù không bị tràn"; ảnh thanh menu của khách kèm "sửa lại mấy cái hiệu ứng, animation cho toàn bộ web đi"; ảnh trang Yêu cầu của tôi kèm "cảm giác phần header xanh này đang chiếm phần nhiều, xem và sửa lại layout"; ảnh sổ tài liệu và sổ phiếu kèm "cái "đoạn ..." trên cuống phiếu màu nâu ở đâu đó cũng xấu", "phần này cũng xấu", "cái này cũng xấu"; "làm nút mở khoá đi".
- **Nội dung AI tạo:**
  - Cảnh báo khóa tài khoản; gợi ý bài viết khi khách tạo yêu cầu; tóm tắt hội thoại AI; nhãn phân loại, ưu tiên và nút gán nhân viên được gợi ý.
  - Trang soạn và sửa bài Markdown có xem trước (thêm thư viện `react-markdown`); lọc theo danh mục và thẻ; tô từ khóa trong kết quả tìm; lịch sử phiên bản.
  - Khu Hỏi đáp cho mọi người dùng đã đăng nhập: tìm bài, đọc bài, đánh giá, tạo yêu cầu hỗ trợ với tiêu đề điền sẵn.
  - Nút "Soạn bài từ phiếu này" cho quản trị viên ở phiếu đã giải quyết hoặc đã đóng. Kho chính sách chỉ còn xem số liệu, có so sánh từng dòng giữa hai phiên bản.
  - Test giao diện dùng API giả lập cho các phần trên và một trang mô tả luồng mới gửi nhóm.
- **Nội dung tự quyết định, kiểm chứng & hiệu chỉnh:**
  - Lê Quý Phúc giao phạm vi theo thẻ Jira và yêu cầu chia việc cho Codex.
  - Lê Quý Phúc đề xuất tách phiếu riêng và khu dùng chung, và chỉ ra khách không xem được kho nên đặt đánh giá ở đó không hợp lý. Từ đó lượt xem và đánh giá chuyển sang Hỏi đáp. Hỏi đáp chưa có trong SRS, cần nhóm trưởng duyệt.
  - Thẻ không kèm định nghĩa DTO và backend V6, V7, V8 chưa có trên GitHub, nên một số tên trường do AI đặt và cần nhóm xác nhận.
  - Claude xem lại bản đầu và trả về sửa: link trong phần xem trước làm mất bài đang soạn, danh mục để trống vẫn lưu được, lỗi gán nhân viên không nêu lý do, tên nhân viên lặp hai lần.
  - Ở phần Hỏi đáp, Claude tự sửa: bản nháp từ phiếu bị xóa nhầm chữ, rời trang soạn bằng menu hoặc nút Back làm mất bài, khách không có nút tạo yêu cầu khi tìm kiếm lỗi.
  - Lê Quý Phúc thấy trang Hỏi đáp chưa đẹp; Claude dựng lại theo dải đầu trang và giấy ghi chú của trang Yêu cầu của tôi, sau đó bỏ cuống phiếu và làm lại trang đọc theo góp ý tiếp theo.
  - Lê Quý Phúc yêu cầu rà tiếp và chia cho Codex. Ba phiên Codex rà phía khách, phía nhân viên và kho chính sách cùng trang quản lý nhân viên. Các lỗi đã sửa gồm bảng Markdown hiện thành ký tự thô (thêm thư viện `remark-gfm`), tóm tắt AI bị che phần "Bước tiếp theo", hộp thoại chưa giữ tiêu điểm bàn phím.
  - Claude trả về sửa: trợ lý AI che mất phiếu ở màn hình 1366 px, phân loại trong danh sách bị ngắt dòng giữa chữ. Claude tự sửa khi gộp: chữ dạng `<email>` biến mất khỏi bài, khung đọc bài bỏ trống nửa phải, cột danh sách phiếu lệch ở 820 px.
  - Lê Quý Phúc phát hiện cả trang bị cuộn khi hội thoại dài ở cửa sổ thấp; Claude sửa và thêm test. Lê Quý Phúc cũng yêu cầu làm lại thanh mở danh sách; Claude đổi thành dải mảnh có biểu tượng, và tạo kiểu chung cho các danh sách thả xuống theo góp ý tiếp theo.
  - Lê Quý Phúc phát hiện hồ sơ nhân viên dùng ghi chú bảo mật viết cho khách; Claude đối chiếu Figma I04 và sửa ghi chú, đầu trang, tên tờ hồ sơ. Sau đó Claude thu gọn bố cục để trang hồ sơ vừa một màn hình máy tính và bỏ các nhãn "Liên x" trên toàn web theo yêu cầu.
  - Lê Quý Phúc phát hiện trang của khách có thanh cuộn cắt đôi phần đầu trang và cuộn dù nội dung vừa màn hình; Claude cho cả trang cuộn chung, giảm lề đáy và thêm test.
  - Lê Quý Phúc yêu cầu làm lại hiệu ứng toàn web sau khi thấy thanh menu của khách xê dịch khi rê chuột; Claude làm bộ chuyển động dùng chung, thêm hiệu ứng đóng dấu theo `DESIGN.md`, bỏ việc phiếu và danh sách chớp mất mỗi lần cập nhật, và thêm 2 test.
  - Lê Quý Phúc thấy dải xanh đầu trang của khách chiếm nhiều chỗ; Claude gộp phần chào, ô tìm kiếm và nút tạo yêu cầu vào một hàng.
  - Lê Quý Phúc chê sổ phiếu, sổ tài liệu và cuống nâu "Đoạn"; Claude đổi hai sổ sang một kiểu bảng chung, bỏ dải đầu màu, vạch đỏ đôi và số thứ tự, và đổi phiếu đoạn thành thẻ trắng phẳng.
  - AI chạy trong phiên: build thành công, 78/78 test giao diện đạt; 18 điểm kiểm tra với backend hiện tại đều đạt. Khi backend chưa có API mới, chỗ liên quan báo lỗi hoặc tự ẩn, các màn khác vẫn dùng được.
  - Chạy nối với backend V6 trên `main` (#37): khóa sau 5 lần sai, giờ mở khóa, tự mở khi hết giờ và Admin mở khóa bằng API đều đạt.
  - Lê Quý Phúc yêu cầu thêm nút mở khóa cho Admin; Claude làm nút ở trang Nhân viên. Bình merge #40 có cùng chức năng trước, nên khi gộp `main` nhánh này giữ giao diện của mình và dùng trường `locked`, `lockedUntil` của #40. Sau khi gộp: backend 168/168, giao diện 78/78, chạy thật đạt.
  - Chạy thử ghép với nhánh V8 của Gia Phúc (#38, chưa merge) và Gemini: phân loại, "Gán ngay", tóm tắt và soạn bài từ phiếu đã giải quyết đều chạy được; thêm nhãn "Khẩn cấp" cho mức `URGENT`. Gemini xếp sai nồi cơm điện vào nhóm TV, đã ghi lại để báo Gia Phúc.
  - Review #42 của Lãm (SCRUM-69) và áp bản vá `pr36-upload-history.patch` của #42: tài liệu UPLOAD có metadata V7 không còn hiện tab lịch sử phiên bản. Lê Quý Phúc duyệt các ý review và đồng ý áp bản vá; build đạt, `knowledge.spec.ts` 23/23.
  - Rà soát toàn bộ PR đang mở bằng Claude Code điều phối các worker Codex. Lê Quý Phúc chọn sửa trước năm điểm của #36: giữ bản nháp khi rời trình soạn, lọc dữ liệu cá nhân ở tiêu đề bài soạn từ phiếu, ẩn bài đã bị thu hồi khỏi Hỏi đáp, giới hạn kích thước so sánh phiên bản, lọc kết quả Hỏi đáp theo danh mục. Claude đọc lại diff; build đạt, Playwright knowledge, qa, customer, ticket 72/72.
  - Mở PR #44 sửa hai lỗi AI Copilot trên main (gợi ý vẫn lưu khi Agent vừa bị vô hiệu hóa; gửi được gợi ý đã cũ), sau đó thêm cắt query truy xuất về 4000 ký tự. Lê Quý Phúc chọn phạm vi; Claude đọc lại diff và yêu cầu bỏ cách mã hóa version phiếu vào cột `prompt_version`. Backend 171 test đạt theo worker; unit test AI 25/25.
  - Đối chiếu báo cáo audit của nhóm: xác nhận bản nháp còn trong `sessionStorage` sau đăng xuất và đã sửa ở #36 (Playwright 74/74); lỗi F5 khi ghép #43 để Bình xử lý ở Identity.
  - Lê Quý Phúc chọn sửa bốn lỗi đã xác nhận khi rà audit; Claude giao cho hai worker Codex và đọc lại diff. #44: mỗi Agent chỉ chạy một gợi ý AI cùng lúc, khóa phiếu trước khi lưu gợi ý (unit test AI 34/34; test cần PostgreSQL chờ CI). #36: bảng so sánh phiên bản dùng một vùng nhớ, trình soạn chặn quá 20 thẻ hoặc thẻ dài hơn 50 ký tự (Playwright knowledge, qa 42/42).
  - Đối chiếu bảy mục audit còn lại với code. Lỗi refresh token đã được #43 của Bình sửa; tự đăng xuất khi gặp `ACCOUNT_DISABLED` để sau khi #43 merge vì cùng sửa `apiClient.ts`. Năm mục còn lại đều đúng và được hai worker Codex sửa, Claude đọc lại diff. #36: chặn ảnh ngoài miền và link không an toàn trong Markdown, che số CCCD và số thẻ trong bản nháp bài viết, chặn tab quản lý người dùng với người không phải Admin, giới hạn số từ được tô sáng (Playwright 82/82). #44: chặn `AI_CHAT_URL` trỏ vào máy nội bộ, ghi vai trò người viết trong prompt và tăng phiên bản prompt lên `electronics-v5`, giữ thẻ trích dẫn khi che mật khẩu, không tạo gợi ý trên phiếu RESOLVED, lịch sử gợi ý giữ 50 bản ghi mới nhất (unit test AI 63/63; test cần PostgreSQL chờ CI).
  - Sau khi #42 merge (dùng `expectedVersion`, nội dung tối đa 360.000 ký tự), Lê Quý Phúc yêu cầu theo kịp API mới; Claude sửa trực tiếp: trình soạn gửi `expectedVersion` lấy từ `currentVersion` (bản nháp khôi phục giữ phiên bản lúc bắt đầu sửa), giữ nội dung và hiện thông báo khi server trả 409, chặn lưu nội dung quá 360.000 ký tự. Playwright toàn bộ 94/94.
  - Sau khi #43 merge, Lê Quý Phúc yêu cầu làm mục audit còn lại; Claude sửa trực tiếp `apiClient.ts`: request của người đang đăng nhập gặp `ACCOUNT_DISABLED`, hoặc gặp 401 mà refresh thất bại, sẽ đưa về màn đăng nhập kèm lý do và gọi logout để thu hồi cookie (chỉ xử lý lần đầu trong một loạt request lỗi). Playwright toàn bộ 96/96.
  - Review #46 của Bình: response `logout` đến muộn có thể xóa access token và refresh cookie của phiên vừa đăng nhập lại. Claude sửa `App.tsx` để chỉ hiện form đăng nhập sau khi logout xong và thêm test giữ response logout (fail trên code cũ). Sau khi gộp `main`: Playwright toàn bộ 100/100.
  - Lê Quý Phúc hỏi cách bỏ giới hạn logout treo; Claude cho `identityApi.logout()` bỏ request sau 10 giây và thêm test. Playwright toàn bộ 101/101.
  - Chạy nối với backend V7, V8: NOT RUN.
- **Minh chứng/Commit:** `d87e505`..`3a23b51`.

## Phiên 9 — Mở PR và chia nhỏ commit (`SCRUM-38`)

- **Thời gian:** 08/12/2026
- **Tác giả:** Lê Quý Phúc
- **Công cụ/Model:** Claude Code (Claude Opus 5.5) mở PR và đối chiếu; Codex chạy qua Orca để chia commit
- **Prompt (đã khử dữ liệu nhạy cảm):** "push và mở pr"; "chia nhỏ commit ra".
- **Nội dung AI tạo:** mô tả ba PR theo `PULL_REQUEST_TEMPLATE.md`; chia lại lịch sử thành 4 commit cho panel, 12 commit cho khung và 15 commit cho phần Gemini.
- **Nội dung tự quyết định, kiểm chứng & hiệu chỉnh:**
  - Yêu cầu mở PR và chia nhỏ commit để reviewer đọc theo từng bước.
  - AI đối chiếu trong phiên: code ở commit cuối giống hệt trước khi chia; từng commit có sửa frontend được build lại, từng commit phần Gemini được biên dịch lại và các commit sửa backend được chạy test module AI.
- **Minh chứng/Commit:** PR #29, #30, #31.

## Phiên 10 — Đánh giá chất lượng AI trên 39 câu hỏi (`SCRUM-54`)

- **Thời gian:** 08/12/2026
- **Tác giả:** Lê Quý Phúc
- **Công cụ/Model:** Claude Code (Claude Opus 5.5) soạn câu hỏi, chạy và chấm nháp; Codex chạy qua Orca để viết script; Gemini `gemini-3.5-flash-lite` và `gemini-embedding-2` là dịch vụ được đánh giá
- **Prompt (đã khử dữ liệu nhạy cảm):** "làm scrum-54 đi"; "đồng ý hết"; "tự sửa đi"; "đồng ý điểm lần 2".
- **Nội dung AI tạo:** 39 câu hỏi có đáp án mong đợi, 7 tài liệu giả cho nhóm nguồn ẩn và chèn lệnh, script chạy và tổng hợp, bản chấm nháp, báo cáo `reports/testing/ai-evaluation.md`.
- **Nội dung tự quyết định, kiểm chứng & hiệu chỉnh:**
  - AI chạy 39 câu qua API với Gemini thật. Theo bản chấm nháp, trích dẫn đúng 16/18 (88,9%, chưa đạt mục tiêu 90%), từ chối đúng 8/8, chống chèn lệnh 4/4. Không sửa nhãn, prompt hay ngưỡng sau khi xem kết quả.
  - 10 unit test của script tổng hợp đạt.
  - Lê Quý Phúc xác nhận bản chấm nháp lần một, không đổi điểm câu nào, rồi yêu cầu AI sửa hai tài liệu gây lỗi.
  - AI sửa tài liệu TV và iPhone, đối chiếu với trang Apple, chạy lại 39 câu: trích dẫn đúng 17/18 (94,4%). Lê Quý Phúc xác nhận bản chấm lần hai, không đổi điểm câu nào. Thử thêm bốn cách hỏi về iPhone bị hư thì ba câu vẫn không tìm được tài liệu.
- **Minh chứng/Commit:** `096a665`..`1a59473` (lần một); `729a747`, `a2ee2a0` (sửa tài liệu).

## Phiên 11 — Ca kiểm thử AI Copilot cho Template 3 (`SCRUM-63`)

- **Thời gian:** 08/12/2026
- **Tác giả:** Lê Quý Phúc
- **Công cụ/Model:** Claude Code (Claude Opus 5.5) soạn đặc tả, viết script và chạy
- **Prompt (đã khử dữ liệu nhạy cảm):** "làm scrum-63 đi"; "bật app"; "đạt".
- **Nội dung AI tạo:** 7 ca kiểm thử theo mẫu Template 3, script Playwright, máy chủ AI giả cho ca trích dẫn bịa và ca quá thời gian, ảnh minh chứng.
- **Nội dung tự quyết định, kiểm chứng & hiệu chỉnh:**
  - AI chạy 7 ca trên app với PostgreSQL và Gemini thật (hai ca lỗi dùng máy chủ AI giả): 7/7 đạt ở lượt đầy đủ. Hai lượt trước hỏng do script và dữ liệu thử, đã sửa rồi chạy lại từ đầu.
  - Mã lỗi mong đợi của ca trích dẫn bịa trong danh mục được sửa theo hành vi của API: phía gọi API nhận `AI_PROVIDER_ERROR`, không phải `AI_INVALID_CITATION`.
  - Lê Quý Phúc thử lại bằng tay RPT-GENERATE-01 và RPT-REVIEW-01 trên app, đều đạt; AI đối chiếu lại với cơ sở dữ liệu. Bước gửi lại cùng gợi ý và năm ca còn lại chỉ chạy bằng script.
- **Minh chứng/Commit:** `docs/template3/members/quy-phuc/test-cases-ai.md` và thư mục `evidence/`.

## Phiên 13 — Cập nhật bảng nghiệm thu AI sau khi ghép hệ thống (`SCRUM-48`)

- **Thời gian:** 08/12/2026
- **Tác giả:** Lê Quý Phúc
- **Công cụ/Model:** Claude Code (Claude Opus 5.5)
- **Prompt (đã khử dữ liệu nhạy cảm):** ảnh thẻ SCRUM-48, "này làm chưa"; "sửa đi".
- **Nội dung AI tạo:** đối chiếu bốn ca đầu của thẻ Jira với test; thay các dòng NOT RUN đã lỗi thời trong `ai-copilot-acceptance.md` bằng test hoặc ca đã chạy; thêm kiểm tra người phụ trách cũ không xem được lịch sử gợi ý qua API.
- **Nội dung tự quyết định, kiểm chứng & hiệu chỉnh:**
  - Lê Quý Phúc đưa thẻ Jira để đối chiếu và yêu cầu sửa.
  - AI chạy lại `./mvnw verify` với PostgreSQL: 162/162 test đạt. Ca TC-AI-05..07 trên thẻ Jira chưa đối chiếu vì ảnh không hiện phần đó.
- **Minh chứng/Commit:** `508bcba`..`0169a87`.

## Phiên 15 — Đặc tả UC-20 đến UC-22 trong SRS (`SCRUM-63`)

- **Thời gian:** 10/12/2026
- **Tác giả:** Lê Quý Phúc
- **Công cụ/Model:** Claude Code (Claude Sonnet 5.5)
- **Prompt (đã khử dữ liệu nhạy cảm):** "thêm mã UC đi"; "thêm đặc tả"; chọn đặt đặc tả vào SRS; "commit và push SRS đi".
- **Nội dung AI tạo:** đặc tả UC-20 (soạn và quản lý phiên bản bài viết), UC-21 (đánh giá bài viết), UC-22 (tóm tắt phiếu bằng AI), các dòng tương ứng trong danh sách use case và ma trận quyền của `reports/SRS-master.md`.
- **Nội dung tự quyết định, kiểm chứng & hiệu chỉnh:**
  - Lê Quý Phúc yêu cầu bổ sung đặc tả, chọn nơi đặt và mã Jira.
  - AI viết theo mã nguồn trên `main`, mức P1 do AI đề xuất. Chỉ sửa tài liệu, không chạy test. Chưa có người rà lại nội dung đặc tả trước khi push.
- **Minh chứng/Commit:** `c278b91`.

## Phiên 16 — Rà soát và sửa giao diện (`SCRUM-63`)

- **Thời gian:** 10/12/2026
- **Tác giả:** Lê Quý Phúc
- **Công cụ/Model:** Claude Code (Claude Sonnet 5.5) rà soát giao diện và review; Codex chạy qua Orca để sửa và viết test
- **Prompt (đã khử dữ liệu nhạy cảm):** "check lại UI/UX, những chỗ nào chưa ổn chụp ảnh lại"; "sửa tất cả lỗi UI/UX đi"; "mở PR luôn đi, dùng SCRUM-63".
- **Nội dung AI tạo:** danh sách 8 lỗi giao diện kèm ảnh, mã sửa trong `frontend/src`, test Playwright cho cột số phiếu, chiều cao khung hội thoại và số đếm của nhân viên.
- **Nội dung tự quyết định, kiểm chứng & hiệu chỉnh:**
  - Lê Quý Phúc xem danh sách lỗi rồi yêu cầu sửa tất cả.
  - AI chạy trên app local với AI giả lập: `npm run build` đạt, 107/107 test Playwright đạt; chụp ảnh trước và sau để đối chiếu. Chưa thử trên Firefox, Safari hoặc điện thoại thật.
- **Minh chứng/Commit:** `2432855`..`db61da7`.

## Phiên 17 — Rà soát toàn diện UI/UX và sửa các lỗi tìm được (`SCRUM-63`)

- **Thời gian:** 10/12/2026
- **Tác giả:** Lê Quý Phúc
- **Công cụ/Model:** Claude Code (Claude Sonnet 5.5) chia việc, review, gộp và kiểm chứng; ba Codex worker chạy qua Orca để rà soát, sửa và viết test
- **Prompt (đã khử dữ liệu nhạy cảm):** "giao cho nhiều codex đi rà toàn diện UI/UX"; "sửa thì sửa hết luôn, giao cho codex".
- **Nội dung AI tạo:** ba báo cáo rà soát (khách hàng, nhân viên, kho tri thức) với 31 lỗi không trùng; mã sửa 30 lỗi trong `frontend/src`, luật chỉ cho nhân viên trả lời công khai khi phiếu đã được phân công trong `backend` (UC-08), test Playwright và test PostgreSQL đi kèm.
- **Nội dung tự quyết định, kiểm chứng & hiệu chỉnh:**
  - Lê Quý Phúc xem bản tổng hợp rồi yêu cầu sửa hết. Giao diện tối không làm vì là tính năng mới, không phải lỗi.
  - Trên nhánh đã gộp, với AI giả lập: `npm run build` đạt, 138/138 test Playwright đạt, 289/289 test backend đạt; chạy thử bốn luồng trên Chrome (phiếu chưa phân công, giữ bản nháp, lỗi khi đóng phiếu, lỗi tải Hỏi đáp).
  - Sửa thêm sau khi gộp: một test cuộn trang không ổn định (sai lệch làm tròn 2px) và thông báo mất kết nối còn hiện tiếng Anh "Failed to fetch".
  - Đối chiếu thay đổi quyền trả lời với 106 ca kiểm thử: không thấy ca nào cho nhân viên trả lời công khai trên phiếu chưa phân công. Chưa chạy lại 106 ca. Chưa thử trên Firefox, Safari, điện thoại thật hoặc trình đọc màn hình.
- **Minh chứng/Commit:** `2e791a1`..`cdaa463`.

## Phiên 18 — Rà soát lần hai, chạy lại 106 ca kiểm thử và sửa 13 lỗi (`SCRUM-63`)

- **Thời gian:** 10/12/2026
- **Tác giả:** Lê Quý Phúc
- **Công cụ/Model:** Claude Code (Claude Sonnet 5.5) chia việc, review, gộp và kiểm chứng; các Codex worker chạy qua Orca để rà soát, sửa và viết test
- **Prompt (đã khử dữ liệu nhạy cảm):** "tiếp tục dùng Codex để rà"; "sửa đi".
- **Nội dung AI tạo:** ba báo cáo (rà hồi quy, rà Firefox/nhiều cỡ màn hình/bàn phím, chạy lại 106 ca); mã sửa 13 lỗi, gồm gộp xung đột bài viết theo từng trường, tên người yêu cầu gợi ý AI (UC-18) và các lỗi bản nháp, đăng xuất, danh sách, trợ năng; test Playwright và PostgreSQL đi kèm.
- **Nội dung tự quyết định, kiểm chứng & hiệu chỉnh:**
  - Lê Quý Phúc xem kết quả rà rồi yêu cầu sửa.
  - Báo cáo chạy lại ca kiểm thử trên bản trước khi sửa: 105 đạt, ca 92 không đạt (lịch sử gợi ý thiếu người yêu cầu). Sau khi sửa, một worker chạy lại cả 106 ca trên commit `c4f8c1b`: 105 đạt, ca 33 không đạt trên giao diện (màn "Phiếu của tôi" không lặp lại tên người phụ trách; API trả đủ, `main` cũng vậy). 13 ca dựa một phần hoặc toàn bộ vào test backend.
  - Lê Quý Phúc chọn giữ nguyên ứng dụng và sửa Actual Output của ca 33 trong tài liệu kiểm thử cho đúng với màn hình.
  - Bốn lỗi trong đợt này do chính phần sửa ở Phiên 17 gây ra, ba lỗi do Phiên 17 sửa chưa hết.
  - Khi review, AI sửa thêm một chỗ của worker: phiên hết hạn làm tắt cảnh báo tải lại trang dù còn bản nháp.
  - Trên nhánh đã gộp, với AI giả lập: `npm run build` đạt, 159/159 test Playwright đạt, 289/289 test backend đạt; chạy thử sáu luồng trên Chrome. Chưa thử Safari, điện thoại thật hoặc trình đọc màn hình.
- **Minh chứng/Commit:** `b2b4f9a`..`1ad7668`.

## Phiên 19 — Sửa ba nhận xét review trên PR #50, #51, #52 (`SCRUM-63`)

- **Thời gian:** 10/12/2026
- **Tác giả:** Lê Quý Phúc
- **Công cụ/Model:** Claude Code (Claude Sonnet 5.5), sửa trực tiếp
- **Prompt (đã khử dữ liệu nhạy cảm):** "check review của bình"; "sửa, đẩy lên và trả lời Bình luôn đi".
- **Nội dung AI tạo:** sửa kịch bản phụ 2a của UC-22; tách request đếm nhân viên khỏi request danh sách; bọc các thao tác Web Storage của cờ đăng xuất; hai test Playwright; trả lời ba nhận xét.
- **Nội dung tự quyết định, kiểm chứng & hiệu chỉnh:**
  - Nhận xét do thành viên review phát hiện (Ngô Viết Thanh Bình); AI đối chiếu lại với mã trước khi sửa.
  - Hai test mới không đạt trên mã cũ và đạt sau khi sửa. `npm run build` đạt; test Playwright đạt 108/108 trên nhánh #51 và 161/161 trên nhánh #52. Không chạy test backend vì không đổi mã backend.
  - Giới hạn: khi trình duyệt chặn Web Storage, lần đăng xuất lỗi không được tự thử lại sau khi tải lại trang.
- **Minh chứng/Commit:** `e7759c3` (#50), `be202ba` (#51), `84cdb56` (#52).

## Phiên 20 — Rà soát và bổ sung ảnh minh chứng kiểm thử ca 26–30 và 81–106 (`SCRUM-74`)

- **Thời gian:** 11/12/2026
- **Tác giả:** Lê Quý Phúc
- **Công cụ/Model:** Antigravity (Gemini + Playwright Chromium 1440×900 + Maven JUnit trên PostgreSQL 18.7)
- **Prompt (đã khử dữ liệu nhạy cảm):** "dùng jira cloud, làm những task của tôi"; "dừng đã"; "tiếp tục lại"; "làm luôn từ 97 - 106"; "xong" (cấp quyền OAuth cập nhật Google Docs).
- **Nội dung AI tạo:** 31 ảnh minh chứng `evidence/TC-*`, hồ sơ chi tiết `docs/template3/members/quy-phuc/test-cases-ticket-ai.md`, phần chèn 31 ảnh kèm chú thích vào tài liệu Template 3 trên Google Docs, và nhật ký này.
- **Nội dung tự quyết định, kiểm chứng & hiệu chỉnh:**
  - Chọn chạy cả 21 ca thuộc `SCRUM-74` (`26–30`, `81–96`) và 10 ca bổ sung (`97–106`) trực tiếp trên nhánh `origin/main` (`3054aa2`) trong worktree riêng `docs/t3-quy-phuc`, giữ nguyên mã nguồn `backend/`, `frontend/` và tệp `test-cases-ai.md` cũ.
  - Khắc phục bốn sai lệch trong script chạy kiểm thử bằng cách đối chiếu mã nguồn: dùng quyền Quản trị viên để đọc `/events` ở ca 26, thêm `ensureCopilotOpen` vì bảng `Trợ lý AI` tự mở ở màn 1440px, sửa payload gửi tin thành `body`, và kiểm tra chuỗi URL trả về trực tiếp ở endpoint `/origin`.
  - Mở kiểm tra bằng mắt toàn bộ 31 ảnh minh chứng; sau khi phát hiện tám ảnh bị mờ giữa hiệu ứng CSS (`86, 94, 95, 97, 98, 99, 101, 106`) và nhãn `"content"` ở ảnh ca 91, đã bật `reducedMotion: 'reduce'`, sửa nhãn `TC-91` thành `"body"` và chạy xuất lại toàn bộ rồi kiểm tra lại đủ 31 ảnh.
  - Kết quả xác minh sau lần chạy cuối: **31/31 ca Passed** (`25` ca Playwright/API dùng `AI_MODE=live` kết nối Gemini thật và `7` lượt Maven JUnit integration test trên PostgreSQL 18.7; trong đó `83, 84, 88–90, 93` dùng điều kiện mô phỏng/JUnit tích hợp, còn `30, 85, 91` gọi API trực tiếp cho thao tác không có nút trên UI).
- **Minh chứng/Commit:** `docs/template3/members/quy-phuc/test-cases-ticket-ai.md`, 31 tệp `evidence/TC-*`, và commit trên nhánh `docs/t3-quy-phuc` (`SCRUM-74`).

## Phiên 21 — Phân trang cursor, màn Admin vừa một màn hình, nút đánh giá bài viết (`SCRUM-63`, `SCRUM-67`)

- **Thời gian:** 12/12/2026
- **Tác giả:** Lê Quý Phúc
- **Công cụ/Model:** Antigravity (viết phần lớn mã phân trang), Claude Code (Claude Sonnet 5.5) hoàn thiện, sửa lỗi và làm nút đánh giá
- **Prompt (đã khử dữ liệu nhạy cảm):** "hỏi đáp, phiếu của tôi, phiếu chưa nhận làm cursor-based pagination dạng infinite scroll; các màn Admin vừa một view và phân trang số"; "cái vote hữu ích xấu quá, dùng unslop sửa"; "A, làm thêm animation"; "phần dưới màu vàng nhạt với nét đứt bị lặp quá"; "commit push mở pr đi".
- **Nội dung AI tạo:** endpoint cursor cho phiếu và Hỏi đáp, tìm nhân viên phía server, hook cuộn vô hạn, component phân trang, ba màn Admin, nút đánh giá có hiệu ứng đóng dấu, test và mục hợp đồng API.
- **Nội dung tự quyết định, kiểm chứng & hiệu chỉnh:**
  - Người làm chọn kiểu phân trang cho từng màn, chọn phương án nút A trong ba phương án, bỏ nền vàng và nét đứt ở chân bài, chọn mã Jira cho commit.
  - AI sửa trước khi commit: danh sách cuộn vô hạn mất tự làm mới, quay lại từ bài viết mất vị trí cuộn, trang đầu bị gọi hai lần ở chế độ dev, một test backend còn gọi chữ ký cũ.
  - Sau khi rebase lên `main`: `npm run build` đạt, 204/204 test Playwright đạt (API giả), test backend không cần database đạt. Test PostgreSQL chưa chạy trên máy (chạy trên CI). Chưa thử với backend thật.
- **Minh chứng/Commit:** `97943a2`..`4ebc544`.
