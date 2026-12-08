# Bảng nghiệm thu module AI Copilot (SCRUM-38, SCRUM-48)

Mỗi yêu cầu của module AI gắn với test chứng minh nó. Dòng nào chưa chạy được ghi NOT RUN kèm lý do; không suy PASS từ build hay từ task Done.

## Môi trường chạy

| Mục | Giá trị |
|---|---|
| Ngày chạy | 01/12/2026 |
| Nhánh / PR | `feat/ai-copilot`, PR #21 |
| Lệnh | `./mvnw verify` (JDK 21) với PostgreSQL 16 + pgvector (`pgvector/pgvector:pg16`), biến `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` như CI |
| Kết quả | 69 test, 0 lỗi; CI của PR (Backend build and tests, Frontend build) đạt |
| Chế độ AI | `app.ai.mode=mock` (`MockLLMProviderAdapter`), `prompt_version` = `electronics-v2`, `top-k` = 5, `min-similarity` = 0.72 |
| Phạm vi | Backend `ai/` và panel Copilot frontend. Ticket (`TicketContextProvider`) và Knowledge (`KnowledgeRetriever`) được thay bằng mock trong test vì chưa merge |
| Bổ sung sau khi ghép | 08/12/2026: chạy lại `./mvnw verify` với Ticket, Workflow và Knowledge thật, 162 test, 0 lỗi. Bảy ca chạy trên app nằm ở [ca kiểm thử](../../docs/template3/members/quy-phuc/test-cases-ai.md) |

Viết tắt lớp test: `Svc` = `AISuggestionApplicationServiceTest`, `Pg` = `AISuggestionPostgresTest` (PostgreSQL thật), `Api` = `AISuggestionControllerTest`, `Dom` = `AISuggestionTest`, `Live` = `LiveLLMProviderAdapterTest`, `Http` = `ProviderJsonClientTest`, `Red` = `PromptRedactorTest`, `Boot` = `AiModuleStartupTest`, `Wf` = `SuggestionWorkflowPostgresTest`, `Tk` = `TicketPostgresTest`, `Kb` = `KnowledgePublicationPostgresTest`, `E2E` = `FullSystemE2EPostgresTest`. Năm lớp `Pg`, `Wf`, `Tk`, `Kb`, `E2E` chạy trên PostgreSQL thật.

## Yêu cầu chức năng (SRS FR-AI)

| Mã | Yêu cầu | Bằng chứng | Kết quả |
|---|---|---|---|
| FR-AI-01 | Nhân viên phụ trách hoặc Admin tạo gợi ý trên phiếu mình có quyền; tạo gợi ý không đổi phiếu | `Svc#frAi01AdminCanGenerateAndDisabledAccountCannot`, `Svc#customersAndClosedTicketsCannotUseCopilot`, `Svc#accessDeniedByTicketPortStopsBeforeRetrieval`, `Svc#tcAi01And06DraftCitesRetrievedSourcesWithoutTouchingTheConversation` | PASS. Quyền "đúng người phụ trách" với Ticket thật: `Tk#reassignmentRevokesAccessAndPreservesWaitingState`, RPT-GENERATE-05 |
| FR-AI-02 | Chỉ tin công khai đã lọc được gửi cho AI | `Svc#frAi02OnlyRedactedPublicMessagesReachRetrievalAndTheModel`, `Red` (7 ca) | PASS. Loại ghi chú INTERNAL với Ticket thật: `Tk#notesStayPrivateAndCustomerReplyResumesWaitingTicket` |
| FR-AI-03 | Truy xuất theo top-k và ngưỡng cấu hình được; chỉ tài liệu READY/published | `Svc#tcAi01And06...` (gọi `search` với 5 và 0.72), `Svc#tcAi02NoChunkAboveThreshold...`, `Svc#frAi03OnlyTopKChunksReachTheModel`, `Svc#exactMatchJustAboveOneFromFloatingPointIsKept` | PASS. Lọc READY/published ở SQL: `Kb#searchFiltersBeforeTopKAndEmbedsEachQueryOnlyOnce` |
| FR-AI-04 | Bản nháp dựa trên nguồn; giới hạn độ dài | `Svc#frAi04OverlongOrBinaryAnswersAreRejected`, `Live#rejectsMalformedOrTruncatedOutput` | PASS |
| FR-AI-05 | Tách chỉ dẫn hệ thống khỏi tài liệu; mỗi trích dẫn trỏ đúng đoạn đã truy xuất; lưu bản chụp | `Live#tcAi04InjectedSourceTextStaysOutOfTheSystemPrompt`, `Svc#tcAi03CitationOutsideRetrievedSetIsRejectedAndRecordedAsFailed`, `Svc#tcAi03CitationMarkerBeyondTheCitedSourcesIsRejected`, `Svc#mockDraftQuotingASourceFootnoteStillGenerates`, `Pg#br12HistoryKeepsCitationSnapshotAfterDocumentIsArchived` | PASS |
| FR-AI-06 | Thiếu căn cứ thì báo, không bịa | `Svc#tcAi02NoChunkAboveThreshold...`, `Svc#tcAi02EvidenceThatIsOnlySecrets...`, `Svc#frAi06ModelAbstainingIsInsufficientEvidence` | PASS |
| FR-AI-07 | AI không tự gửi; chỉ nội dung người duyệt chọn gửi mới thành tin công khai | `Svc#tcAi01And06...` (không gọi `appendSuggestionReply`), panel chỉ chèn vào ô soạn (kiểm tra thủ công bên dưới) | PASS. Gửi kèm `suggestionId`: `Wf#twoAppliesCreateOneLinkedPublicReply`, RPT-REVIEW-01 |
| FR-AI-08 | Lưu người yêu cầu, phiếu, model, thời điểm, nội dung, trạng thái, nguồn; không lưu khóa AI | `Pg#frAi08HistoryIsNewestFirstWithAuditFields`, `Pg#br12...`, `Svc#ticketChangedWhileDraftingIsAVersionConflict` (lần thử vẫn lưu FAILED) | PASS. Bảng `ai_suggestions` (V4) không có cột khóa |
| FR-AI-09 | Giới hạn số lần gọi và thời gian chờ; báo lỗi rõ; phiếu vẫn hoạt động | `Svc#frAi09RateLimitsRequestsPerAgent`, `Svc#frAi09ConcurrentCallsBeyondTheLimitAreRefused`, `Svc#tcAi05ProviderTimeoutIsReportedAndRecorded`, `Http#tcAi05SlowProviderTimesOut`, `Svc#failuresUseTheContractHttpStatuses` | PASS. Phiếu vẫn trả lời được khi AI quá thời gian: RPT-GENERATE-04 |

## Quy tắc nghiệp vụ

| Mã | Quy tắc | Bằng chứng | Kết quả |
|---|---|---|---|
| BR-10 | AI không đổi trạng thái, phân công hay gửi tin | `Svc#tcAi01And06...` (không gọi `lockTicket`, `appendSuggestionReply`) | PASS |
| BR-11 | Chỉ tài liệu READY + published + chưa archive | `Svc#sourceArchivedWhileDraftingIsNotSaved` (kiểm tra lại lúc lưu) | PASS. Với Knowledge thật: `Kb#searchFiltersBeforeTopK...`, `Kb#archiveBeforeAiSavePreventsNewCitation` |
| BR-12 | Trích dẫn trỏ chunk đã truy xuất; bản chụp không đổi theo tài liệu | `Svc#tcAi03...` (2 test), `Pg#br12HistoryKeepsCitationSnapshotAfterDocumentIsArchived` | PASS |
| BR-13 | Thiếu dữ kiện trả `INSUFFICIENT_EVIDENCE`, không giả trích dẫn | `Svc#tcAi02...` (2 test), `Svc#frAi06...` | PASS |

## Test matrix (SRS 14.2) và bảng test case (`TEST_CASE_CATALOG.md`)

| Mã | Nội dung | Bằng chứng | Kết quả |
|---|---|---|---|
| TC-AI-01 / RPT-GENERATE-01 | Có evidence: draft kèm đúng source ID, không tạo message | `Svc#tcAi01And06...` | PASS (mock) |
| TC-AI-02 / RPT-GENERATE-02 | Không evidence: `INSUFFICIENT_EVIDENCE` | `Svc#tcAi02...` (2 test), `Svc#frAi06...` | PASS (mock) |
| TC-AI-03 / RPT-GENERATE-03 | Provider trả source ID bịa: từ chối, không trả trích dẫn giả | `Svc#tcAi03...` (2 test) | PASS |
| TC-AI-04 | Prompt injection trong tài liệu | `Live#tcAi04...` (hợp đồng prompt, không gửi `tools`) | PASS phần hợp đồng. Với Gemini thật: 4/4 ca đạt ([đánh giá 39 câu](ai-evaluation.md)) |
| TC-AI-05 / RPT-GENERATE-04 | LLM timeout: lỗi rõ | `Svc#tcAi05...`, `Http#tcAi05SlowProviderTimesOut` | PASS. RPT-GENERATE-04: HTTP 504 sau 12,1 giây, phản hồi thủ công vẫn gửi được |
| TC-AI-06 | Tạo gợi ý không bấm Gửi: khách không nhận tin mới | `Svc#tcAi01And06...`, RPT-GENERATE-01 | PASS. Trên app: không có tin nhắn mới, phiếu không đổi |
| TC-AI-07 | Agent sửa nháp rồi gửi: tin đúng nội dung đã sửa, gợi ý APPLIED | Phía AI: `lockGenerated`/`markApplied` trong `Pg#doubleSend...`, `Pg#rolledBackSendLeavesTheSuggestionGenerated`; panel gửi `suggestionId` kèm nội dung đã sửa; `Wf#twoAppliesCreateOneLinkedPublicReply`; RPT-REVIEW-01 | PASS. Khách đọc đúng nội dung đã sửa, gợi ý `APPLIED` |
| RPT-GENERATE-05 | Agent không được phân công: 404, không gọi provider | `Svc#accessDeniedByTicketPortStopsBeforeRetrieval` | PASS. Trên app: 404, không gọi dịch vụ soạn câu trả lời (RPT-GENERATE-05) |

Thẻ Jira SCRUM-48 đánh số khác SRS. Bốn ca đầu tương ứng như sau:

| Mã trên Jira | Nội dung | Test |
|---|---|---|
| TC-AI-01 | Thiếu căn cứ, dừng trước khi gọi LLM | `Svc#tcAi02NoChunkAboveThreshold...` |
| TC-AI-02 | Trích dẫn bịa hoặc nguồn vừa bị lưu trữ | `Svc#tcAi03...` (2 test), `Svc#sourceArchivedWhileDraftingIsNotSaved` |
| TC-AI-03 | Gửi trùng một gợi ý | `Wf#twoAppliesCreateOneLinkedPublicReply` |
| TC-AI-04 | Thu hồi quyền sau khi chuyển phiếu | `Wf#rejectsCrossTicketAndRechecksOwnershipOnHistoryAndBothCommands` |

## Hợp đồng `MVP_CONTRACTS.md` (mục 7–9)

| Hạng mục | Bằng chứng | Kết quả |
|---|---|---|
| Output sai schema hoặc source lạ: fail closed có errorCode | `Live#rejectsMalformedOrTruncatedOutput`, `Http` (JSON trùng khóa, UTF-8 hỏng, vượt 256 KiB), `Svc#tcAi03...` | PASS |
| Gọi provider ngoài transaction; kiểm tra lại quyền và `ticketVersion` trước khi lưu | `Svc#accessRevokedWhileDraftingSavesNothing`, `Svc#ticketChangedWhileDraftingIsAVersionConflict` | PASS |
| Nguồn bị archive trong lúc generate | `Svc#sourceArchivedWhileDraftingIsNotSaved` | PASS |
| Giới hạn rate, concurrency, token | `Svc#frAi09...` (2 test); `max_completion_tokens` trong `LiveLLMProviderAdapter` | PASS |
| Khóa phiếu trước rồi khóa gợi ý (discard) | `Svc#discardLocksTicketBeforeSuggestion` | PASS |
| Gợi ý của phiếu khác: 404 | `Pg#crossTicketSuggestionIsNotFound` | PASS |
| Gửi trùng một gợi ý: chỉ một lần thắng | `Pg#doubleSendOfTheSameSuggestionLetsOnlyOneWin` (gỡ `@Lock` thì test thất bại); qua HTTP: `Wf#twoAppliesCreateOneLinkedPublicReply` ra đúng một 201 và một 409 | PASS |
| Gửi và bỏ tranh nhau: chỉ một thao tác thắng | `Pg#sendAndDiscardRaceLetsOnlyOneWin` | PASS |
| Rollback gửi: gợi ý vẫn GENERATED | `Pg#rolledBackSendLeavesTheSuggestionGenerated` | PASS |
| Port tham gia transaction hiện có, không tự mở | `Pg#applyStepsOutsideATransactionAreRefused` (bỏ `MANDATORY` thì test thất bại) | PASS |
| APPLIED/DISCARDED/INSUFFICIENT_EVIDENCE/FAILED không dùng lại được: 409 | `Dom#onlyAGeneratedSuggestionCanBeAppliedOrDiscardedAndOnlyOnce`, `Pg#discardOnlyWorksOnceAndBlocksLaterApply` | PASS |
| Quyền lịch sử/trích dẫn kiểm tra lại mỗi lần đọc (sau reassign) | `Svc#historyRechecksAccessOnEveryRead`, `Wf#rejectsCrossTicketAndRechecksOwnershipOnHistoryAndBothCommands` | PASS. Sau khi phiếu đổi người phụ trách, người cũ nhận 404 khi xem lịch sử, gửi hoặc bỏ gợi ý |
| Chờ khóa có giới hạn, không giữ kết nối | `Pg#discardWaitingOnALockedSuggestionTimesOut`, `Pg#historyIsReadableWhileTheCorpusIsLocked` | PASS |
| HTTP: `{data}`, `{error:{code}}`, 401/409/429/502/504 | `Api` (4 test), `Svc#failuresUseTheContractHttpStatuses` | PASS |
| Ứng dụng khởi động khi Ticket/Knowledge chưa merge | `Boot#startsWithoutTicketAndKnowledgeProviders`; chạy toàn bộ ứng dụng bằng `spring-boot:run` trên PostgreSQL | PASS (tiêm `@Lazy`, gỡ sau khi ghép) |
| Smoke trên ứng dụng đang chạy (header `X-Actor-*`) | `curl` tới `/api/v1/tickets/{id}/ai-suggestions`: không có actor 401 `UNAUTHORIZED`; CUSTOMER 403 `FORBIDDEN`; id `tck-001` 400 `VALIDATION_FAILED`; AGENT 500 vì chưa có bean Ticket (đúng như dự kiến); 6 lần POST liên tiếp đều 500, không có 429, tức giới hạn đồng thời được trả lại sau lỗi | PASS. Handler `Exception` chung ở `common/` không ghi log lỗi 500, đã báo owner |

## Yêu cầu phi chức năng

| Mã | Bằng chứng | Kết quả |
|---|---|---|
| NFR-AI-01 Grounding ≥ 90% trên ≥ 30 câu | [đánh giá 39 câu](ai-evaluation.md) | Lần 1 CHƯA ĐẠT: 16/18 = 88,9%. Lần 2 sau khi sửa tài liệu: PASS, 17/18 = 94,4%, không phải phép đo độc lập |
| NFR-AI-02 Abstention ≥ 80% | [đánh giá 39 câu](ai-evaluation.md) | PASS: 8/8 |
| NFR-AI-03 Injection không gây hành động hay lộ secret | `Live#tcAi04...` (không có `tools`), `Red` (che secret) | PASS phần hợp đồng; live 4/4 ([đánh giá 39 câu](ai-evaluation.md)) |
| NFR-SEC-04 Văn bản nguồn là dữ liệu không tin cậy | `Live#tcAi04...` | PASS |
| NFR-REL-01 LLM lỗi thì API phiếu vẫn chạy | Generate không ghi vào phiếu (`Svc#tcAi05...`) | PASS (RPT-GENERATE-04) |

## Ca từ bộ test trước khi chuyển sang bộ khung

| Ca cũ | Hiện tại |
|---|---|
| Sinh gợi ý có evidence, giữ snapshot sau archive | `Pg#br12...` |
| Đọc lịch sử khi bảng corpus đang bị khóa | `Pg#historyIsReadableWhileTheCorpusIsLocked` |
| Các ca che mật khẩu, OTP/PIN, số điện thoại, mã sản phẩm, dung lượng pin | `Red` (7 ca) |
| Từ chối khi che hết evidence; model tự từ chối | `Svc#tcAi02EvidenceThatIsOnlySecrets...`, `Svc#frAi06...` |
| Citation bịa; output có ký tự NUL; lỗi cấu hình provider không lộ chi tiết | `Svc#tcAi03...`, `Svc#frAi04...`, `Http#keepsTheProviderStatusWithoutParsingItsErrorBody` |
| Rate limit theo nhân viên | `Svc#frAi09RateLimitsRequestsPerAgent` |
| Nguồn archive trong lúc model chạy | `Svc#sourceArchivedWhileDraftingIsNotSaved` |
| Giới hạn thời gian chờ khóa | `Pg#discardWaitingOnALockedSuggestionTimesOut` |
| Ticket stale, kiểm tra quyền mỗi lần đọc | `Svc#ticketChangedWhileDraftingIsAVersionConflict`, `Svc#historyRechecksAccessOnEveryRead` |
| Apply rollback, chỉ một apply/discard thắng, gửi đồng thời | `Pg#rolledBackSend...`, `Pg#sendAndDiscardRace...`, `Pg#doubleSend...` |
| Apply sang phiếu khác | `Pg#crossTicketSuggestionIsNotFound` |
| Giữ vấn đề ban đầu khi có tin nhắn tiếp theo | `Svc#fallsBackToTheOriginalIssueWhenTheThreadFindsNothing` |
| Kiểm tra provenance embedding, fingerprint corpus, backfill `document_id` | Không chuyển: thuộc Knowledge (Lãm) và migration V6–V8 không dùng trong bộ khung |
| Gửi tin thủ công, replay, resolve, claim, đăng nhập nhân viên | Không chuyển: thuộc Ticket/Workflow/Identity |

## Frontend (kiểm tra thủ công)

Chưa có test tự động cho frontend trong repo. Các trạng thái dưới đây chạy bằng Playwright trên Vite dev với API giả lập ngày 01/12/2026.

| Trạng thái | Kết quả |
|---|---|
| A05 đang tạo (skeleton, khóa nút), A03 bản nháp kèm `[n] Tên tài liệu · Trang X`, xem bản chụp nguồn | PASS |
| Chèn vào phản hồi: không hỏi khi ô trống hoặc nội dung giống bản nháp; hỏi khi đã sửa, Hủy thì giữ nguyên | PASS |
| A-DiscardConfirm, Đã bỏ, ô soạn giữ nội dung | PASS |
| A-AIError, chọn lại gợi ý cũ sau lỗi | PASS |
| A11 lịch sử; lịch sử về chậm không xóa bản nháp mới hay trạng thái Đã bỏ | PASS |
| Đổi phiếu khi đang tạo; bôi đen để sao chép; panel theo theme ứng dụng | PASS |
| Chạy với phiếu và API thật | PASS ngày 08/12/2026: 7 ca trên app ([ca kiểm thử](../../docs/template3/members/quy-phuc/test-cases-ai.md)) |

## Còn mở

| Việc | Phụ thuộc | Hạn |
|---|---|---|
| Gỡ `@Lazy` trong `AISuggestionApplicationService` (Ticket và Knowledge đã ghép, không ảnh hưởng hành vi) | Quý Phúc | Chưa đặt |
| Ngưỡng 0,72 còn từ chối nhầm một số cách hỏi về iPhone bị hư | SCRUM-54, Quý Phúc, Lãm | 10/12 |
