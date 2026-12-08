# Kết quả kiểm thử Knowledge · SCRUM-47

Ngày thực hiện: **07/12/2026 (UTC+7)**. Phụ trách: **Nguyễn Đức Lãm**. Nhánh: `test/knowledge-scrum47`; baseline chạy kiểm thử: **`80fa094`**, sau Phase 5. Báo cáo này bổ sung bằng chứng cho [hồ sơ SCRUM-37](2026-12-06-scrum-37-handoff.md), giữ nguyên mã TC theo [SRS mục 14.2](../../reports/SRS-master.md).

## Kết quả và môi trường

| Kiểm tra trong Phase 6 | Actual cục bộ |
| --- | --- |
| Backend Maven verify và đóng gói Spring Boot JAR | **BUILD SUCCESS**, **136 PASS**, 22 suite, 0 failure/error/skip |
| Knowledge upload/parser/worker/publication | **37 PASS**, nằm trong 136 test trên |
| Embedding adapter/configuration | **17 PASS**, nằm trong 136 test trên; live adapter dùng HTTP stub |
| UI K05 nhận lỗi MIME 415, giữ form/chống click trùng | **1 PASS**, Playwright Chromium với API fixture |
| GitHub Actions của thay đổi này | **NOT RUN trong phiên**, chưa có URL kết quả |

Java Temurin 21.0.13.1, Maven 3.10.1 (cùng version wrapper), PostgreSQL 16.16/pgvector 0.8.7, Node 24.14.1/npm 11.11.0. DB test riêng `clarune_test` trong container `clarune-s47-db`, cổng loopback 32769; không dùng DB nhóm. Flyway xác nhận V1–V5 hợp lệ, schema V5 không cần migration mới. DB được tạo sạch ở Phase 1 và migrate khi chạy Phase 2; Phase 6 kiểm thử lại schema V5 hiện có, không thực hiện upgrade giữa hai phiên bản schema khác nhau.

**Mode/dataset:** `AI_MODE=mock`, 768 chiều. Adapter mock dùng model `mock-gemini-embedding-2-768d`; các ca SQL/top-k dùng vector kiểm soát được và model fixture `test-768`, LLM stub. Dữ liệu test được tạo trong từng ca: PDF chữ ở trang 2, PDF ảnh/không chữ, TXT/MD chính sách TV, file giả/UTF-8 sai, byte array đúng/vượt 10 MiB. Đây không phải lần đánh giá toàn bộ corpus điện tử hoặc chất lượng semantic của Gemini. Live adapter được kiểm tra qua MockRestServiceServer, không gọi Gemini thật hoặc dùng quota.

Worker poll đặt một giờ để test điều khiển trực tiếp; lease/nextRunAt được đưa về quá khứ hoặc tương lai bằng SQL fixture. Các ca cạnh tranh dùng thread/transaction riêng trong cùng JVM, latch/future có timeout; không phải thử nghiệm nhiều máy.

## Truy vết TC-KB-01..07

Lệnh backend chung **C1** là Maven `verify` với env test nêu bên dưới. Mỗi dòng có actual PASS trong lần chạy này; không lấy số liệu 128 test lịch sử SCRUM-37 để thay thế. Bảy TC của SRS không đồng nghĩa chỉ có bảy phương thức JUnit.

Tên suite rút gọn trong bảng:

- **H:** [KnowledgeHttpPostgresTest](../../backend/src/test/java/vn/edu/hcmus/helpdesk/knowledge/KnowledgeHttpPostgresTest.java), HTTP thật trên cổng ngẫu nhiên và DB thật.
- **W:** [KnowledgeWorkerPostgresTest](../../backend/src/test/java/vn/edu/hcmus/helpdesk/knowledge/infrastructure/KnowledgeWorkerPostgresTest.java), worker/transaction PostgreSQL thật.
- **P:** [KnowledgePublicationPostgresTest](../../backend/src/test/java/vn/edu/hcmus/helpdesk/knowledge/KnowledgePublicationPostgresTest.java), retriever/service AI thật, MockMvc/JWT và DB thật, LLM stub.
- **U:** [KnowledgeUploadTest](../../backend/src/test/java/vn/edu/hcmus/helpdesk/knowledge/KnowledgeUploadTest.java), unit/file storage.
- **F:** [KnowledgeUploadPostgresTest](../../backend/src/test/java/vn/edu/hcmus/helpdesk/knowledge/KnowledgeUploadPostgresTest.java), upload MockMvc/JWT và DB thật.

| TC / FR | Precondition và fixture/input | C1: test làm bằng chứng | Expected | Actual |
| --- | --- | --- | --- | --- |
| TC-KB-01 / FR-KB-01..04 | Admin enabled; PDF hợp lệ có text ở trang 2; worker được gọi sau request | H.`pdfTxtAndMarkdownReachReadyThroughHttpAndWorkerWithoutPublishing`; W.`completesOnceAndEmbedsOutsideTheTransaction` | Upload 202/PENDING, không embed trong HTTP; worker READY/unpublished, COMPLETED và chunk 768 chiều, giữ số trang | **PASS** — attempts=0 khi upload, maxAttempts=3; PDF page=2; worker embed ngoài transaction và poll tiếp không nhân đôi chunk |
| TC-KB-02 / FR-KB-02 | File EXE giả PDF, PDF sai cấu trúc, extension sai, UTF-8/binary sai; file 10 MiB và 10 MiB+1 byte; tên Unix/Windows/control | H.`actualMultipartRejectsSpoofedAndOversizedFilesAndAcceptsTheExactLimit`; U.`detectsContentAndRejectsSpoofedOrOversizedFiles`; U.`sanitizesUnixWindowsAndUnicodeControlCharactersInOriginalNames`; F.`sanitizedFilenamesUseDistinctServerKeysAndPreserveSourceBytes` | Sai định dạng 415/UNSUPPORTED_FILE_TYPE; quá 10.485.760 byte 413/FILE_TOO_LARGE; đúng biên 202. Tên được sanitize; request reject không tạo file/document/job | **PASS** — xác nhận HTTP/envelope/DB/file; basename policy.md, bỏ control kể cả U+0085/U+009F, key UUID riêng và byte gốc nguyên vẹn |
| TC-KB-03 / FR-KB-03,05,06 | PDF hợp lệ chỉ chứa ảnh, không có lớp chữ | H.`imageOnlyPdfIsAcceptedThenFailsWithAnExplicitCodeWithoutEmbedding`; W.`scanFailsPermanentlyWithoutCallingEmbedding` | Upload 202; worker FAILED/UNSUPPORTED_SCANNED_PDF, không embed/chunk/publish | **PASS** — job từ PENDING/attempts=0 sang FAILED/attempts=1, lease được xóa; poll tiếp không tự retry, publish 409 |
| TC-KB-04 / FR-KB-05 | Provider lỗi tạm thời, lỗi quota rồi phục hồi, job FAILED được manual retry; nextRunAt điều khiển bằng SQL | W.`transientFailureRetriesThreeTimesAndKeepsNoPartialChunks`; W.`transientQuotaFailureThenSuccessReusesTheJobAndStoresChunksOnlyOnce`; P.`retriesSameJobOnlyOnceAndPreservesItsBudget` | Backoff trước retry; tổng attempts ≤3, không reset/manual retry trùng hoặc partial chunks; hết lượt bị 409 | **PASS** — backoff 5/10 giây; chưa đến hạn không claim; lần 3 FAILED, không lần 4; lỗi quota phục hồi ở attempt 2/cùng job/index 0,1; hai retry đồng thời một 200/một 409, hết budget INGESTION_ATTEMPTS_EXHAUSTED |
| TC-KB-05 / FR-KB-06..08 | READY/unpublished rồi publish/archive; nguồn không hợp lệ similarity 1 cạnh tranh nguồn hợp lệ 0.8 với limit=1; suggestion trích PDF trang 2 | P.`httpPublicationDetailAndArchivePreserveSectionsAndMetadata`; P.`searchFiltersBeforeTopKAndEmbedsEachQueryOnlyOnce`; P.`sourceCheckValidatesAllUniqueIdsAndRequiresTheSaveTransaction`; P.`aiSaveKeepsCitationSnapshotAfterArchive`; P.`archiveBeforeAiSavePreventsNewCitation`; P.`archiveWaitsForSourceGuardUntilTheSaveTransactionCommits` | Lọc quyền/READY/published trước top-k; archive đặt ARCHIVED/published=false/archivedAt, loại khỏi search và guard, giữ chunk/snapshot; không lưu citation mới từ nguồn mất hiệu lực | **PASS** — cả Admin/Agent chỉ tìm nguồn hợp lệ; snapshot row/chunk và toàn bộ CitationDto giữ nguyên ID/title/excerpt/page/order/score sau archive; shared lock giữ đến commit; archive trước AI-save lưu FAILED/AI_SOURCE_UNAVAILABLE, không citation mới |
| TC-KB-06 / FR-KB-05 | W1 hết lease; W2 nhận cùng job bằng token khác và ghi kết quả khác W1; hai worker tranh một job; crash ở attempt 3 | W.`staleCompletionAndFailureAfterNewWorkerCommitPreserveTheWinningData`; W.`expiredLeaseCannotCompleteOrFailBeforeAnotherWorkerReclaimsIt`; W.`concurrentWorkersClaimOneJobOnlyOnce`; W.`expiredLeaseRejectsOldCompletionAndRecoversFinalCrash`; W.`skipLockedDoesNotBlockOrAcquireTheSameJob` | Token cũ/hết hạn không complete hoặc fail; phục hồi không kẹt, không nhân đôi và không vượt budget; SKIP LOCKED không chờ job khóa | **PASS** — sau W2 commit, stale completion/failure và completion lặp không đổi chunk ID/content/page/vector hoặc job/document snapshot; claim cạnh tranh chỉ một token/attempt; crash cuối FAILED, xóa lease, không claim lần 4 |
| TC-KB-07 / FR-KB-01..05,07,09 | TXT/MD UTF-8; private source; path traversal/symlink/key trùng; stream/DB commit lỗi; retry đồng thời | H.`pdfTxtAndMarkdownReachReadyThroughHttpAndWorkerWithoutPublishing`; H.`privateSourcesHaveNoPublicOrBinaryDownloadRoute`; U.`storageRejectsPathsAndCleansOnlyOldUnreferencedFiles`; U.`storageRemovesInterruptedWritesAndNeverOverwritesExistingSources`; U.`uploadRecordsPendingJobAndRemovesFileAfterCommitFailure`; F.`foreignKeyFailureRollsBackDocumentAndRemovesSource`; test retry ở TC-KB-04 | Đúng parser, page=null; không có route binary/public; không overwrite/đọc symlink, không file mồ côi khi lỗi; không nhân đôi jobs/chunks | **PASS** — TXT/MD READY/unpublished, giữ heading/text; route download/public 404, Agent upload 403; file tồn tại không bị ghi đè, partial/orphan được dọn đúng phạm vi; retry giữ một job |

Truy vết use case/user story: **UC-11..13, US-18..21**. PDF scan hợp lệ khác lỗi định dạng lúc upload: **202 → worker FAILED**, không phải 415. Thiếu/rỗng/tên tệp không hợp lệ vẫn **400 VALIDATION_FAILED**, được kiểm tra bằng U.`missingEmptyOrInvalidlyNamedFilesRemainValidationErrors`.

## Thay đổi và lỗi đã hiệu chỉnh

| Nội dung | Bằng chứng và kết quả |
| --- | --- |
| Chuẩn hóa mã upload theo quyết định người phụ trách | `fbb6d90`: định dạng sai chuyển 400 → 415, giữ 413 dung lượng; contract/catalog/test đã đồng bộ |
| Sanitize Unicode control còn thiếu | Phase 2 có test FAIL với U+0085/U+009F; `3767481` đổi regex Cntrl sang Unicode category Cc. Unit và metadata DB PASS sau sửa |
| Bổ sung độ sâu kiểm thử | `5f4bc63`: stale lease/crash; `60b7ca6`: retry/backoff/scan; `80fa094`: publish/archive/guard/snapshot. Phase 3–5 không cần sửa code nghiệp vụ |
| Lượt verify offline đầu Phase 6 | Dừng trước test do thiếu maven-jar-plugin 3.4.2 trong cache. Chạy lại có mạng để tải dependency; không sửa pom hoặc bỏ qua test |

Không thêm migration, thay chữ ký port/DTO hoặc sửa pipeline trong SCRUM-47. Không thay actor/authorization contract; các assertion quyền kiểm tra JWT/principal thật tại HTTP/MockMvc. Không thêm endpoint download nguồn gốc.

## Lệnh thực tế và bằng chứng cục bộ

Từ thư mục gốc repo, phiên này dùng cấu hình tạm Phase 1 khi DB test còn chạy:

```bash
source /tmp/clarune-s47-tools/phase1-test.env
cd backend
"$SCRUM47_MAVEN" --batch-mode --no-transfer-progress \
  -Dmaven.repo.local="$SCRUM47_MAVEN_REPOSITORY" verify
cd ../frontend
npm run test:knowledge -- --grep 'server MIME errors'
```

File env có quyền 600, nằm ngoài repo; không chứa khóa Gemini. `/tmp` và cổng 32769 chỉ thuộc phiên cục bộ, không phải cấu hình bắt buộc của dự án. Sau kiểm thử đã dừng `clarune-s47-db` (container có `--rm`, tự xóa cùng volume ẩn danh) và dọn 12 thư mục storage test rỗng thuộc phiên. Giữ log/JUnit/cache công cụ; muốn chạy lại phải tạo DB mới theo hướng dẫn bên dưới, không dùng nguyên cổng DB cũ sau cleanup.

| Artifact | Vị trí |
| --- | --- |
| Backend final verify log | `/tmp/clarune-s47-tools/phase6-verify.log` |
| Lượt offline không đủ cache | `/tmp/clarune-s47-tools/phase6-verify-offline.log` |
| JUnit XML/text, 22 suite | `backend/target/surefire-reports/` |
| UI 415 log | `/tmp/clarune-s47-tools/phase6-ui.log` |
| Playwright fixture results | `frontend/test-results/fixtures/` |
| Kế hoạch và bằng chứng theo phase | [Kế hoạch SCRUM-47](../plans/2026-12-07-scrum-47-knowledge-tests.md) |
| AI usage | [Nhật ký cá nhân](../../ai-usage/mvp-template3/lam.md) |

Build/test artifact và `/tmp` không được commit, có thể bị dọn; báo cáo ghi kết quả đã quan sát và source/lệnh để tái tạo, không cung cấp URL CI giả. UI fixture nằm trong [knowledge.spec.ts](../../frontend/tests/knowledge/knowledge.spec.ts), ca `K05 preserves the form on server MIME errors and blocks duplicate upload clicks`: server fixture trả 415, form giữ tiêu đề/file, khi đang upload không gửi request trùng.

## Tái tạo với DB test sạch

Yêu cầu Java 21, Docker, Node 22+ và dependency frontend đã cài. Ví dụ dưới dùng tài khoản/mật khẩu **chỉ cho DB test loopback**. Chọn cổng khác nếu 55447 đang bận; đợi pg_isready thành công trước khi chạy Maven.

```bash
export SCRUM47_DB_PASSWORD='scrum47-local-test-only'
docker run --rm -d --name clarune-s47-recheck \
  -e POSTGRES_DB=clarune_test -e POSTGRES_USER=clarune_test \
  -e POSTGRES_PASSWORD="$SCRUM47_DB_PASSWORD" \
  -p 127.0.0.1:55447:5432 pgvector/pgvector:pg16
docker exec clarune-s47-recheck pg_isready -U clarune_test -d clarune_test

export DB_URL=jdbc:postgresql://127.0.0.1:55447/clarune_test
export DB_USERNAME=clarune_test DB_PASSWORD="$SCRUM47_DB_PASSWORD"
export JWT_SECRET=scrum47-local-test-only-signing-key-at-least-32-characters
export AI_MODE=mock KNOWLEDGE_POLL_DELAY_MS=3600000
cd backend
./mvnw --batch-mode --no-transfer-progress verify
cd ../frontend
npm ci
npx playwright install chromium
npm run test:knowledge -- --grep 'server MIME errors'

# Sau khi kiểm tra xong:
docker stop clarune-s47-recheck
```

Các suite Knowledge tạo private storage trong thư mục tạm riêng, không dùng nguồn demo. Nếu thiếu `DB_URL`, integration test PostgreSQL có thể bị skip: phải kiểm tra summary và không coi build đó là nghiệm thu. Chỉ dùng `--offline` khi cache có đủ plugin/dependency cho cả lifecycle verify.

## Phạm vi bàn giao và phần chưa chạy

- **PASS cục bộ:** toàn bộ backend và ca UI hồi quy 415 nêu trên. Task/PR vẫn cần reviewer xác nhận thực tế.
- **NOT RUN trong Phase 6:** frontend build/full UI suite, browser với backend/JAR thật, Gemini live, đo coverage phần trăm, bộ ≥30 câu SCRUM-54, seed/demo/release SCRUM-49/64. Không có thay đổi frontend trong các phase kiểm thử; không dùng kết quả UI 1 ca để suy full UI PASS. Hồ sơ SCRUM-37 giữ các kết quả browser/build lịch sử riêng.
- CI hiện có ở [Application CI](../../.github/workflows/ci.yml) chạy Maven verify với PostgreSQL/pgvector, mock embedding và poll một giờ; frontend build cùng Knowledge UI tests. Chưa có xác nhận GitHub Actions cho commit/PR mới trong phiên này.
- Reviewer mặc định: **Bình review Lãm**; owner phía nhận contract AI: **Quý Phúc**. Cần đối chiếu `search` gọi ngoài transaction và `areChunksStillPublishable` trong transaction lưu gợi ý, cùng dữ liệu snapshot. Chưa xác nhận thay reviewer hoặc gửi thông báo tự động.
- Người phụ trách commit/push/mở PR; merge bởi người có quyền khác tác giả sau review/checks. Không tự tick Done SCRUM-47, đóng task liên quan hoặc xác nhận branch protection đã bật.

## Rà soát trước push

Ngày 07/12/2026, sau commit báo cáo **b13eb6e**, fetch phát hiện `origin/main` đã lên **537ffb5**, thêm 5 commit từ base ff45eee (Identity tests, E2E/seed và báo cáo nhóm). Không có file được sửa đồng thời ở hai phía; `git merge-tree --write-tree b13eb6e 537ffb5` kết hợp thành công, tạo cây **f9f4af23317d29751b6f5efc83c6e1b802834ccc**. Nhánh làm việc chưa merge/rebase; thay đổi lịch sử và source của nhánh vẫn giữ nguyên.

Xuất cây kết hợp sang thư mục tạm riêng, tạo DB PostgreSQL/pgvector sạch và chạy Maven verify với Java 21/Maven 3.10.1/cache offline, mock embedding, poll một giờ: **BUILD SUCCESS, 149/149 test PASS, 25 suite, 0 failure/error/skip**, bao gồm các test Identity/E2E mới trên main. Đây là kiểm thử bản kết hợp dự kiến, khác lần 136 test ở baseline Phase 6; không thay số liệu lịch sử hoặc coi là kết quả GitHub Actions. Không chạy lại frontend trong lượt rà này.

Log: `/tmp/clarune-s47-tools/prepush-merged-verify.log`. Đường dẫn snapshot/JUnit XML được lưu trong `/tmp/clarune-s47-tools/review-root.txt`; artifact nằm ngoài repo. Kết quả kiểm tra link, whitespace và đối chiếu số liệu nhật ký/báo cáo đạt. Không thấy file env/private key được track hoặc mẫu khóa Google/GitHub/private key trong file thay đổi; đây là kiểm tra mẫu có giới hạn. Hai tệp Word và kế hoạch SCRUM-37 cá nhân vẫn untracked, ngoài commit task.

Đã dừng/xóa container DB riêng `clarune-s47-review-db` cùng volume ẩn danh, dọn private storage của bản test và 4 thư mục storage test rỗng mới. Giữ snapshot/log/JUnit để đối chiếu, không thay đổi DB hoặc storage nhóm.

**Điểm cần xử lý khi bàn giao:** đồng bộ nhánh với main mới theo cách nhóm sử dụng, commit phần ghi chú rà soát, rồi push/PR và chờ CI/reviewer. Báo cáo tổng hợp của nhóm trên main còn dùng số Knowledge lịch sử; đối chiếu báo cáo SCRUM-47 này khi tổng hợp kết quả sau tích hợp, không tự cộng kết quả từ hai baseline khác nhau.

**Giới hạn test cần lưu ý:** `archiveWaitsForSourceGuardUntilTheSaveTransactionCommits` dùng latch và chờ 150 ms để xác nhận archive chưa hoàn tất. Latch được báo trước khi gọi service, nên một thread bị trì hoãn có thể thỏa timeout mà chưa thực sự chờ khóa DB. Code khóa nguồn đã được đọc và ca này PASS; tăng cường quan sát lock wait trong PostgreSQL sẽ làm bằng chứng cạnh tranh chắc chắn hơn. Chưa sửa test này trong lượt rà trước push.
