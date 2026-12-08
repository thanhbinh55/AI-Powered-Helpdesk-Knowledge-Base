# Kế hoạch triển khai kiểm thử Knowledge · SCRUM-47

**Mục tiêu** — Kiểm chứng upload/file security, lease, retry, publish/archive và bảo toàn snapshot; hoàn thiện bằng chứng TC-KB-01..07 trên PostgreSQL/pgvector thật.

**Phụ trách** — Nguyễn Đức Lãm. Hạn task: 07/12/2026. Reviewer theo quy trình nhóm: Bình; owner nhận contract nguồn AI: Quý Phúc.

**Kiến trúc** — Tái sử dụng implementation và test SCRUM-37. Dùng unit test cho validator/parser, HTTP thật cho multipart/JWT, integration PostgreSQL cho lock/lease/vector/snapshot. Chỉ sửa implementation khi phát hiện lỗi hoặc có thay đổi contract đã được người phụ trách chốt. Không thêm migration/API mới chỉ để phục vụ test.

**Công nghệ** — Java 21, Spring Boot, JUnit/Mockito, PDFBox, PostgreSQL 16/pgvector, Flyway, Playwright; AI_MODE=mock, vector 768 chiều. Không cần quota/network AI để nghiệm thu task này.

## Quy ước đã chốt

- Mã TC theo [SRS 14.2](../../reports/SRS-master.md), không đánh số lại theo thứ tự mô tả Jira.
- Sai extension/MIME thực tế/magic bytes/nội dung: **415 UNSUPPORTED_FILE_TYPE**.
- Vượt 10 MiB (10.485.760 byte): **413 FILE_TOO_LARGE**.
- Thiếu/rỗng/tên tệp không hợp lệ: **400 VALIDATION_FAILED**.
- PDF có cấu trúc hợp lệ nhưng không có lớp chữ: upload 202, worker FAILED/UNSUPPORTED_SCANNED_PDF.
- Template 2 Word đã chốt là nguồn thiết kế; không tự đổi quy ước archive. CSDL ARCHIVED/published=false/archivedAt; UI Sẵn sàng / ĐÃ LƯU TRỮ.
- Không đổi main/commit/push/PR tự động. Nhánh mới từ code SCRUM-37 có phụ thuộc SCRUM-37; nếu chưa merge, cần chọn base PR hoặc đồng bộ lại sau merge để PR SCRUM-47 không chứa lại toàn bộ thay đổi SCRUM-37.

| Mã SRS | Nội dung chính thức | Nhóm trong mô tả task mới |
| --- | --- | --- |
| TC-KB-01 | PDF có chữ → READY, chưa công bố | Upload thành công |
| TC-KB-02 | File giả định dạng/quá dung lượng bị từ chối | File Upload Validation |
| TC-KB-03 | PDF không có text → FAILED có failureCode | PDF Scan rỗng |
| TC-KB-04 | Retry giới hạn, không nhân đôi chunk | Retry ≤3 lần |
| TC-KB-05 | Archive loại tài liệu khỏi vector search | READY/published/publish/archive/snapshot |
| TC-KB-06 | Crash, lease cũ và phục hồi job | Worker Lease Token/Stale Worker |
| TC-KB-07 | TXT/MD, file private, retry trùng | Parser, file security, tính duy nhất job/chunk |

## Phần đã có và bằng chứng hiện tại

- [x] SCRUM-37 đã có entity, storage, parser/chunker, worker, API/retriever, UI và test tích hợp.
- [x] Đổi mã định dạng từ 400 sang 415 theo xác nhận ngày 07/12/2026; giữ 413.
- [x] Hai suite KnowledgeUploadTest/KnowledgeHttpPostgresTest chạy lại: **8/8 PASS**, 0 failure/error/skip.
- [x] Một ca UI nhận MIME error 415, giữ form/chống gửi trùng: **1/1 PASS**.
- [x] Contract/case catalog/hồ sơ bàn giao/AI usage đã cập nhật cho thay đổi mã lỗi.
- [x] Tác giả đã commit thay đổi 415/413 tại `fbb6d90` trên `test/knowledge-scrum47`.
- [x] Hoàn tất các phase kiểm tra và bằng chứng bên dưới; review/CI sau PR vẫn chờ xác nhận.

Kết quả 128 test trong [hồ sơ SCRUM-37](../testing/2026-12-06-scrum-37-handoff.md) là lịch sử trước cập nhật 415; chưa coi đó là lần verify đầy đủ của SCRUM-47. Không dự kiến trước số test cuối cùng khi chưa chạy.

## Phase 1 · Chốt baseline, nhánh và checklist

**Hoàn tất ngày 07/12/2026** — Đã xác nhận nhánh `test/knowledge-scrum47`, HEAD `fbb6d90` (fix 415/413). `main` và ref `origin/main` đang lưu cục bộ cùng ở `ff45eee`, merge PR #25 của SCRUM-37. `origin/main` là tổ tiên của HEAD; chênh lệch `origin/main...HEAD` là 0 commit chỉ ở main / 1 commit chỉ ở nhánh task. Không cần rebase hoặc mang lại các commit SCRUM-37 vào PR. Đây là trạng thái ref cục bộ sau lần pull của tác giả, không phải xác nhận một lượt fetch mới trong Phase 1.

Working tree trước khi cập nhật tài liệu không có tracked changes/staged changes, chỉ có file Word cá nhân và `docs/plans/` untracked. Không thêm các tệp này vào index, không commit/push hoặc đổi nhánh trong Phase 1.

**Môi trường đã chuẩn bị và kiểm tra**:

- Java Temurin 21.0.13.1 và Maven 3.10.1 chạy được; Maven trùng version wrapper của repo.
- Container riêng `clarune-s47-db`, image `pgvector/pgvector:pg16`; DB/user `clarune_test` tại `127.0.0.1:32769`.
- `pg_isready` đạt; truy vấn DB xác nhận đúng DB/user test và extension vector 0.8.7 sẵn có. Public schema hiện có 0 bảng ứng dụng; Flyway sẽ chạy khi Phase 2 khởi động test, Phase 1 chưa migrate hoặc chạy worker.
- Private storage riêng `/tmp/clarune-s47-tools/phase1-storage`; cấu hình tạm `/tmp/clarune-s47-tools/phase1-test.env`, quyền 600, không nằm trong repo. AI_MODE=mock, poll=3600000 ms, không dùng DB nhóm hoặc quota AI.
- Container được giữ chạy cho phase tiếp theo. Nếu đã dừng hoặc `/tmp` đã được dọn, phải kiểm tra/tạo lại môi trường; cổng 32769 là kết quả phiên này, không phải cấu hình cố định của dự án.

Kiểm tra lại môi trường cục bộ trước Phase 2:

```bash
source /tmp/clarune-s47-tools/phase1-test.env
"$JAVA_HOME/bin/java" -version
"$SCRUM47_MAVEN" --version
docker exec clarune-s47-db pg_isready -U clarune_test -d clarune_test
```

Trong phiên này dùng `"$SCRUM47_MAVEN" -Dmaven.repo.local="$SCRUM47_MAVEN_REPOSITORY" ...` thay `./mvnw ...` nếu chạy lại các command bên dưới với bộ công cụ tạm. Không commit file env; khi không còn cần container, dừng bằng `docker stop clarune-s47-db`.

**Checklist assertion sau đối chiếu source** — Các ô đã có source test không tự động đồng nghĩa đã chạy lại tại baseline mới trong Phase 1.

| TC | Bằng chứng đã có trong source | Việc còn phải xác nhận/bổ sung |
| --- | --- | --- |
| TC-KB-01 | HTTP PDF text → 202/PENDING → READY/unpublished, vector 768/trang 2 | Chạy lại cùng nhóm upload ở Phase 2 |
| TC-KB-02 | 415 cho nội dung/extension sai, 413 quá biên, đúng 10 MiB được tiếp nhận; sanitize tên Unix | Thêm trường hợp tên Windows/ký tự điều khiển nếu chưa có; xác nhận HTTP không tạo job/file khi reject |
| TC-KB-03 | PDF chỉ ảnh qua HTTP → FAILED/UNSUPPORTED_SCANNED_PDF, không embed/publish | Chạy lại và ghi actual ở Phase 4 |
| TC-KB-04 | 3 attempts, không partial chunks; manual retry giữ budget | Bổ sung assertion nextRunAt/backoff và không claim trước hạn; xác nhận không có lượt thứ tư |
| TC-KB-05 | Lọc trước top-k, publish/archive, guard và lịch sử excerpt sau archive | Đối chiếu snapshot title/page/source identity trước/sau, thêm assertion còn thiếu ở Phase 5 |
| TC-KB-06 | Thu hồi lease, stale completion/failure trước completion mới, duplicate completion, SKIP LOCKED | Kiểm tra stale completion/failure sau khi W2 đã commit với dữ liệu W1/W2 khác nhau; lease hết hạn chưa reclaim; claim cạnh tranh một job |
| TC-KB-07 | TXT/MD page=null, nguồn private, path/symlink bị từ chối; retry cùng job một winner | Chạy lại tích hợp và ghi rõ source text qua detail, không có binary download route |

Kết quả Phase 1 là baseline/checklist/môi trường sẵn sàng; chưa chạy lại toàn bộ suite hoặc xác nhận nghiệm thu các phase 2–6. Kết quả 8 test backend + 1 UI ở commit sửa mã lỗi vẫn được giữ là bằng chứng lịch sử của phiên trước.

**Tệp đọc:** [SRS](../../reports/SRS-master.md), [API contract](../../reports/04-api-contract.md), [MVP contracts](../../reports/MVP_CONTRACTS.md), [hồ sơ SCRUM-37](../testing/2026-12-06-scrum-37-handoff.md), các test trong `backend/src/test/java/vn/edu/hcmus/helpdesk/knowledge/`.

1. Kiểm tra `git status --short --branch` và `git log -3 --oneline`; xác định commit baseline SCRUM-37 và vị trí thay đổi 415/413.
2. Tạo nhánh `test/knowledge-scrum47` từ code có SCRUM-37 nếu chưa có nhánh riêng. Giữ tệp Word cá nhân và kế hoạch SCRUM-37 untracked ngoài commit task này.
3. Dùng bảng ánh xạ SRS ở trên; lập checklist từng assertion cần chứng minh, phân biệt test đã có với lỗ hổng cần bổ sung.
4. Chuẩn bị DB test riêng, private storage tạm, Java 21 và AI_MODE=mock. Đặt poll worker một giờ trong test để điều khiển worker trực tiếp.

**Điều kiện qua phase:** Biết baseline/nhánh, TC và contract không còn mâu thuẫn; DB test không phải DB nhóm.

## Phase 2 · Upload, sanitize và file private

**Hoàn tất ngày 07/12/2026** — Ba suite KnowledgeUploadTest (6), KnowledgeHttpPostgresTest (4), KnowledgeUploadPostgresTest (5) đạt **15/15**, 0 failure/error/skip, trên DB PostgreSQL/pgvector riêng của Phase 1. Đã bổ sung 3 test và tăng cường assertion có sẵn; không thêm endpoint, migration hoặc thay mã TC.

**Lỗi tìm thấy và sửa** — Ca sanitize tên Unicode C1 ban đầu FAIL: `po\u0085li\u009fcy.md` vẫn giữ ký tự điều khiển thay vì thành `policy.md`. Đổi nhóm regex từ `\\p{Cntrl}` sang `\\p{Cc}` để loại control Unicode, giữ xử lý basename Unix/Windows. Ca hồi quy unit và lưu metadata DB đều PASS sau sửa; nội dung file gốc vẫn được giữ nguyên.

**Bằng chứng theo checklist**:

- [x] HTTP PDF/TXT/MD trả 202; đúng một job PENDING/attempts=0/maxAttempts=3, chưa gọi embed; worker READY/unpublished, vector 768, PDF giữ trang và TXT/MD page=null.
- [x] PDF giả, UTF-8 sai và extension không hỗ trợ bị 415; vượt 10 MiB bị 413; đúng 10 MiB được tiếp nhận, không tự gọi embedding trong HTTP request.
- [x] Tên Unix/Windows, CR/LF/tab/NUL và Unicode C1 được sanitize. Ba lần upload cùng tên sau sanitize có storageKey UUID khác nhau, metadata không lộ key và byte gốc được bảo toàn.
- [x] Key traversal/absolute/null/rỗng/control bị từ chối; symlink không được đọc/ghi đè; không overwrite source đã tồn tại; lỗi đọc giữa chừng xóa file đang ghi dở.
- [x] Không có route public/binary download cho cả Agent/Admin; Agent/Customer/Actor header giả bị từ chối đúng quyền. Request bị từ chối không thêm job/document/file.
- [x] Lỗi transaction DB/commit dọn file, không để document mồ côi; cleanup orphan giữ file được tham chiếu và file mới.

Lệnh thực tế dùng Maven 3.10.1 cùng version wrapper, Java 21, AI_MODE=mock, poll một giờ và env test tại `/tmp/clarune-s47-tools/phase1-test.env`; thêm `--offline -Dmaven.repo.local="$SCRUM47_MAVEN_REPOSITORY"` để dùng cache. Log `/tmp/clarune-s47-tools/phase2-unit.log` giữ lần FAIL trước sửa; `/tmp/clarune-s47-tools/phase2-tests.log` là lần chạy cuối PASS. Không suy kết quả 15 test này thành full verify hoặc hoàn thành Phase 3–6. Container Phase 1 vẫn được giữ cho phase tiếp theo.

**Tệp test:**

- `backend/src/test/java/vn/edu/hcmus/helpdesk/knowledge/KnowledgeUploadTest.java`.
- `backend/src/test/java/vn/edu/hcmus/helpdesk/knowledge/KnowledgeHttpPostgresTest.java`.
- `backend/src/test/java/vn/edu/hcmus/helpdesk/knowledge/KnowledgeUploadPostgresTest.java`.

**Implementation chỉ sửa khi cần:** `knowledge/infrastructure/KnowledgeFileValidator.java`, `LocalPrivateFileStorageAdapter.java`, `knowledge/application/KnowledgeApplicationService.java`, `application.yml`.

1. Giữ các assertion đã đạt cho 415/413, đúng biên 10 MiB và metadata validation 400.
2. Kiểm tra PDF có chữ được tiếp nhận 202/PENDING, attempts=0; không embed trong request; xử lý xong READY/unpublished.
3. Kiểm tra MIME do client khai báo không thay thế nội dung thật; PDF giả, PDF hỏng, văn bản nhị phân/sai UTF-8 và extension không hỗ trợ trả 415.
4. Kiểm tra sanitize tên Unix/Windows và ký tự điều khiển: tên lưu metadata không còn phần đường dẫn/ký tự điều khiển; storageKey do server sinh, không dùng tên gốc làm đường dẫn. Bổ sung trường hợp chưa có, không lặp lại test cùng assertion.
5. Kiểm tra path traversal/symlink bị từ chối, nguồn không nằm dưới public web root; thiếu quyền không tạo file/job. Không thêm endpoint download ngoài contract; ghi rõ route binary không tồn tại, nội dung đọc theo quyền qua detail.
6. Kiểm tra upload bị từ chối hoặc transaction DB lỗi không để lại file/document/job mồ côi; tệp hợp lệ đang được tham chiếu không bị dọn nhầm.

```bash
cd backend
AI_MODE=mock KNOWLEDGE_POLL_DELAY_MS=3600000 ./mvnw --batch-mode --no-transfer-progress \
  -Dtest=KnowledgeUploadTest,KnowledgeHttpPostgresTest,KnowledgeUploadPostgresTest test
```

**Điều kiện qua phase:** TC-KB-01/02 và phần file security TC-KB-07 có actual HTTP/DB/file assertions đạt. Phần thay đổi mã lỗi đã có bằng chứng 8 test; checklist rộng hơn phải được chạy lại khi triển khai phase.

## Phase 3 · Lease, crash và stale worker

**Hoàn tất ngày 07/12/2026** — Bổ sung 3 ca và tăng cường ca crash ở lượt cuối trong KnowledgeWorkerPostgresTest. Suite worker đạt **10/10**, 0 failure/error/skip, trên PostgreSQL/pgvector thật; dùng hai instance worker trong cùng JVM với transaction template riêng và hai thread cho ca cạnh tranh. Không thay đổi implementation worker, schema hoặc API.

**Bằng chứng TC-KB-06**:

- [x] `staleCompletionAndFailureAfterNewWorkerCommitPreserveTheWinningData`: W1 hết lease, W2 nhận cùng job với token mới/attempts=2 rồi commit kết quả riêng. W1 completion/failure sau đó và duplicate completion của W2 không đổi job/document snapshot (kể cả updatedAt), không nhân đôi chunk. Chunk ID cũ của W2 còn tồn tại, nội dung W2/trang 2/vector W2 được giữ nguyên, khác kết quả W1.
- [x] `expiredLeaseCannotCompleteOrFailBeforeAnotherWorkerReclaimsIt`: lease hết hạn nhưng chưa reclaim vẫn không được complete/fail; job/token/metadata giữ nguyên, document PROCESSING và không có chunk.
- [x] `concurrentWorkersClaimOneJobOnlyOnce`: hai thread/instance được giải phóng cùng latch, mỗi claim dùng transaction riêng; chỉ một claim/token hợp lệ, attempts=1, một job RUNNING và chưa có chunk.
- [x] Giữ các ca SKIP LOCKED khi job khác đang khóa, stale token trước completion mới và rollback; tăng cường final-crash để assert FAILED/attempts=3/INGESTION_ATTEMPTS_EXHAUSTED, xóa lease, không chunk và không claim lượt thứ tư.

Ca mới dùng SQL đưa lease về quá khứ cùng latch/future có timeout, không chờ lease thật hoặc giả lập khóa DB bằng Mockito. Log lần chạy `/tmp/clarune-s47-tools/phase3-tests.log`, command `-Dtest=KnowledgeWorkerPostgresTest test` bằng Java 21/Maven 3.10.1/cache offline/env test Phase 1, AI_MODE=mock/poll một giờ. Đây là suite worker của Phase 3, chưa phải full verify SCRUM-47. Container test được giữ cho Phase 4.

**Tệp test:** `backend/src/test/java/vn/edu/hcmus/helpdesk/knowledge/infrastructure/KnowledgeWorkerPostgresTest.java`.

1. Tái sử dụng `expiredLeaseRejectsOldCompletionAndRecoversFinalCrash` và `skipLockedDoesNotBlockOrAcquireTheSameJob`.
2. Bổ sung hoặc tăng cường ca worker 1 nhận job/token A, lease hết hạn, worker 2 nhận token B khác A và hoàn tất.
3. Cho worker 1 gửi completion **sau khi worker 2 đã commit**. Dùng nội dung/vector phân biệt W1/W2; assert dữ liệu cuối là W2, không chỉ đếm số chunk.
4. Gọi stale failure của worker 1 sau đó; assert job vẫn COMPLETED, tài liệu vẫn READY, kết quả W2 không bị thay đổi.
5. Kiểm tra lease đã hết nhưng chưa được worker khác nhận lại cũng không được complete.
6. Kiểm tra claim cạnh tranh trên một job: chỉ một token hợp lệ/attempt được cấp. Dùng transaction riêng, latch/barrier và timeout; không dựa vào sleep dài hoặc chỉ gọi worker tuần tự.
7. Giữ bằng chứng phục hồi RUNNING hết lease, crash ở lượt thứ ba chuyển FAILED, duplicate completion không nhân đôi dữ liệu và SKIP LOCKED không chờ job đang bị khóa.

```bash
AI_MODE=mock KNOWLEDGE_POLL_DELAY_MS=3600000 ./mvnw --batch-mode --no-transfer-progress \
  -Dtest=KnowledgeWorkerPostgresTest test
```

**Điều kiện qua phase:** TC-KB-06 đạt; token cũ không ghi đè hoặc làm FAILED kết quả của token mới. Nếu test mới phát hiện lỗi, ghi actual FAIL trước khi sửa worker và chạy lại chính ca hồi quy.

## Phase 4 · Retry, backoff và PDF scan

**Hoàn tất ngày 07/12/2026** — Ba suite KnowledgeWorkerPostgresTest (11), KnowledgeHttpPostgresTest (4), KnowledgePublicationPostgresTest (9) đạt **24/24**, 0 failure/error/skip, trên PostgreSQL 16/pgvector riêng. Thêm một ca phục hồi sau lỗi quota và tăng cường ba ca có sẵn. Không phát hiện lỗi cần sửa implementation; giữ nguyên API/schema.

**Bằng chứng TC-KB-03/04 và phần retry TC-KB-07**:

- [x] Upload tạo attempts=0; claim tăng lần lượt 1/2/3. Sau lỗi tạm thời, hai lượt đầu PENDING/document PROCESSING, xóa lease và không lưu chunk dở dang. Chênh lệch nextRunAt/updatedAt thực tế đúng 5 giây rồi 10 giây.
- [x] Đưa nextRunAt tới tương lai bằng SQL để kiểm tra claim không nhận job hoặc đổi metadata; đưa về quá khứ để chạy lượt kế, không chờ backoff thật. Lượt thứ ba FAILED; poll tiếp không gọi embedding hoặc tăng attempts. Manual retry trả 409/INGESTION_ATTEMPTS_EXHAUSTED.
- [x] Lỗi AI_RATE_LIMITED ở lượt đầu rồi thành công ở lượt hai: dùng lại cùng job, tài liệu READY/unpublished, xóa failureCode/lastErrorCode/lease; chỉ có hai chunk với index 0/1 và poll lại không embed thêm.
- [x] Hai request retry qua MockMvc/JWT, chạy đồng thời bằng latch/thread riêng: đúng một 200 và một 409/DOCUMENT_NOT_READY. Một job PENDING, giữ attempts=1, xóa lỗi cũ, document PROCESSING; retry khi attempts=3 bị từ chối và giữ FAILED.
- [x] PDF chỉ ảnh qua HTTP thật: 202/PENDING/attempts=0, sau worker FAILED/UNSUPPORTED_SCANNED_PDF/attempts=1, xóa lease, không chunk hoặc embedding. Poll lại dù nextRunAt đã tới không tự retry lỗi vĩnh viễn; publish bị từ chối. PDF hỏng vẫn thuộc validation 415 ở Phase 2.

Chạy command bên dưới bằng Java 21/Maven 3.10.1, thêm `--offline -Dmaven.repo.local="$SCRUM47_MAVEN_REPOSITORY"` với env test Phase 1, AI_MODE=mock/poll một giờ. Log `/tmp/clarune-s47-tools/phase4-tests.log`; JUnit XML ở `backend/target/surefire-reports/`. Đây là kết quả ba suite liên quan, chưa phải full verify hoặc CI SCRUM-47. Giữ container test cho Phase 5.

**Tệp test:** `KnowledgeWorkerPostgresTest.java`, `KnowledgeHttpPostgresTest.java`, `KnowledgePublicationPostgresTest.java` trong các thư mục đã nêu.

1. Kiểm tra attempts tăng khi claim, không tăng khi upload và không reset khi manual retry.
2. Gây lỗi provider tạm thời; sau mỗi lượt assert job PENDING khi còn lượt, nextRunAt nằm trong tương lai và không có chunk dở dang.
3. Trước nextRunAt, claim không được nhận job. Đưa nextRunAt về quá khứ bằng SQL fixture để chạy lượt kế; tránh chờ thời gian backoff thật.
4. Lượt thứ ba lỗi → job/document FAILED, không có lượt thứ tư; manual retry trả 409 INGESTION_ATTEMPTS_EXHAUSTED.
5. Hai request retry đồng thời dùng lại một job: chỉ một request xếp lại thành công, không thêm job mới và không nhân đôi chunk.
6. PDF có ảnh nhưng không có text: HTTP 202, worker FAILED/UNSUPPORTED_SCANNED_PDF, không gọi embedding và publish bị từ chối. Giữ tách biệt lỗi này với PDF sai cấu trúc bị 415 ngay lúc upload.

```bash
AI_MODE=mock KNOWLEDGE_POLL_DELAY_MS=3600000 ./mvnw --batch-mode --no-transfer-progress \
  -Dtest=KnowledgeWorkerPostgresTest,KnowledgeHttpPostgresTest,KnowledgePublicationPostgresTest test
```

**Điều kiện qua phase:** TC-KB-03/04 và phần retry trùng TC-KB-07 đạt; backoff/budget được kiểm tra bằng dữ liệu job thực.

## Phase 5 · READY/published, archive và snapshot AI

**Hoàn tất ngày 07/12/2026** — Tăng cường năm test hiện có trong KnowledgePublicationPostgresTest, giữ tổng số 9 ca. Suite đạt **9/9**, 0 failure/error/skip, trên PostgreSQL 16/pgvector riêng. Không sửa implementation, schema, contract hoặc UI.

**Bằng chứng TC-KB-05 và contract nguồn AI**:

- [x] Cả Admin/Agent tìm kiếm rỗng khi tài liệu READY/unpublished; Admin vẫn xem được hai trường trạng thái riêng, Agent không xem được detail. Sau publish cả hai tìm đúng document/chunk; sau archive tìm kiếm rỗng, Agent detail 404, republish 409. Agent publish/archive bị 403; publish lặp giữ publishedAt.
- [x] Với limit=1, nguồn hợp lệ similarity 0.8 vẫn được trả dù nguồn chưa công bố, PROCESSING/published=true, FAILED/published=true hoặc archived có vector giống query (similarity 1). Hai trạng thái published nhưng chưa READY được tạo trực tiếp bằng SQL để kiểm tra độc lập điều kiện status; không phải luồng publish hợp lệ. Customer và Agent disabled bị từ chối trước khi embed; query hợp lệ chỉ embed một lần.
- [x] Guard kiểm tra toàn bộ tập nguồn: trộn nguồn hợp lệ với READY/unpublished, PROCESSING/FAILED dù published=true, nguồn đã archive hoặc ID không tồn tại đều false. Hai nguồn READY/published cùng hợp lệ và ID lặp vẫn đúng; guard yêu cầu transaction caller. Chạy lại ca shared lock: archive chờ transaction guard kết thúc rồi mới hoàn tất.
- [x] Tạo PDF thật có chữ ở trang 2, upload/parse/embed rồi tạo suggestion qua AISuggestionApplicationService thật với LLM stub. Sau archive: ARCHIVED/unpublished/archivedAt, archive lặp giữ thời điểm, search rỗng và guard false. So sánh toàn bộ row ai_suggestion_sources cùng chunk trước/sau; giữ source ID/chunk ID, title/excerpt/page=2, citation order/score, vector và metadata chunk. Lịch sử vẫn GENERATED với cùng nội dung gợi ý và toàn bộ CitationDto bằng nhau.
- [x] Archive trong lúc LLM đang tạo draft, trước transaction lưu: service trả 409/CONFLICT, lịch sử giữ FAILED/errorCode=AI_SOURCE_UNAVAILABLE, không có suggestedText/citation mới; chunk nguồn vẫn còn.

Chạy command bên dưới bằng Java 21/Maven 3.10.1, thêm `--offline -Dmaven.repo.local="$SCRUM47_MAVEN_REPOSITORY"` với env test Phase 1. AI_MODE=mock, vector test 768 chiều được kiểm soát, LLM stub, poll một giờ. Log `/tmp/clarune-s47-tools/phase5-tests.log`, JUnit XML ở `backend/target/surefire-reports/`. Kết quả chỉ cho suite publication, chưa phải full verify/CI hoặc đánh giá chất lượng semantic live. Giữ container test cho Phase 6.

**Tệp test:** `backend/src/test/java/vn/edu/hcmus/helpdesk/knowledge/KnowledgePublicationPostgresTest.java`; dùng lại `frontend/tests/knowledge/real-api.spec.ts` khi cần đối soát browser.

1. Chuẩn bị query/vector kiểm soát được để test không phụ thuộc chất lượng semantic của mock hash.
2. READY/unpublished không được search; publish chỉ hợp lệ ở READY, sau công bố query tìm được đúng chunk/document.
3. Đặt một nguồn không hợp lệ có similarity cao hơn nguồn hợp lệ, dùng limit=1 để chứng minh lọc quyền/READY/published trước top-k.
4. Tạo suggestion và snapshot qua service AI thật với LLM stub; lưu ID, nội dung excerpt, tiêu đề và số trang snapshot trước archive.
5. Archive phải đặt ARCHIVED, published=false, archivedAt; query mới không thấy nguồn, areChunksStillPublishable trả false trong transaction caller; chunk còn tồn tại.
6. Đọc lại ai_suggestion_sources/lịch sử và so sánh dữ liệu snapshot trước/sau, không chỉ assert số row.
7. Kiểm tra tranh chấp archive/save: guard giữ shared lock đến commit; archive xảy ra trước guard thì không lưu suggestion GENERATED với citation đã mất hiệu lực. Tái sử dụng ba test AI integration hiện có, chỉ bổ sung assertion còn thiếu.

```bash
AI_MODE=mock KNOWLEDGE_POLL_DELAY_MS=3600000 ./mvnw --batch-mode --no-transfer-progress \
  -Dtest=KnowledgePublicationPostgresTest test
```

**Điều kiện qua phase:** TC-KB-05 đạt và có bằng chứng snapshot/guard; kết quả mock không được trình bày như đánh giá chất lượng RAG live.

## Phase 6 · Chạy tổng thể, báo cáo và bàn giao

**Hoàn tất kiểm thử và hồ sơ cục bộ ngày 07/12/2026** — Baseline `80fa094` trên `test/knowledge-scrum47`. Maven verify đạt **BUILD SUCCESS, 136/136 test PASS** trong 22 suite, 0 failure/error/skip; đã đóng gói Spring Boot JAR. Trong đó Knowledge upload/parser/worker/publication có 37 test, embedding/configuration có 17 test. Ca Playwright K05 nhận 415, giữ form và chống gửi trùng đạt **1/1** với API fixture. Không chạy thêm full UI/build/browser API thật hoặc Gemini live trong phase này.

Đã tạo [báo cáo SCRUM-47](../testing/2026-12-07-scrum-47-results.md) với precondition/fixture/test method/expected/actual của TC-KB-01..07 theo SRS, mode/model/dimension, bug Unicode control đã sửa, lệnh tái tạo và phần NOT RUN. Cập nhật liên kết trong task cá nhân và tách rõ sai định dạng 415 với PDF scan 202 → FAILED. Các checkbox task SCRUM-47 và task liên quan giữ nguyên, không xác nhận thay reviewer.

Lượt verify offline đầu dừng trước test vì thiếu maven-jar-plugin 3.4.2 trong cache. Chạy lại không có `--offline` để Maven tải dependency; không đổi pom/CI hoặc bỏ qua test. Log cuối `/tmp/clarune-s47-tools/phase6-verify.log`, log offline `/tmp/clarune-s47-tools/phase6-verify-offline.log`, log UI `/tmp/clarune-s47-tools/phase6-ui.log`; JUnit XML ở `backend/target/surefire-reports/`. GitHub Actions cho thay đổi mới chưa có URL/kết quả trong phiên này.

Sau kiểm tra đã dừng container DB riêng `clarune-s47-db` (`--rm`, tự xóa volume ẩn danh) và dọn 12 thư mục storage tạm rỗng của phiên; giữ log/cache công cụ. Env Phase 1 không thể dùng nguyên cổng DB cũ sau cleanup, cần tạo DB mới khi chạy lại. Chưa commit/push/mở PR; hồ sơ sẵn sàng cho Bình review và Quý Phúc đối soát contract nguồn AI.

**Tệp đầu ra:** tạo `docs/testing/2026-12-07-scrum-47-results.md`; cập nhật `ai-usage/mvp-template3/lam.md` và liên kết trong tài liệu/task khi cần. Dùng lại CI hiện có; không đổi schema hoặc pipeline nếu chưa phát hiện thiếu sót.

1. Chạy các test mới ở phase tương ứng; lưu ca phát hiện lỗi và kết quả sau sửa.
2. Chạy một lần full verify sau thay đổi cuối với DB_URL/DB_USERNAME/DB_PASSWORD/JWT_SECRET của DB test và AI_MODE=mock. Nếu có skip integration test vì thiếu DB, chưa đạt nghiệm thu.
3. Nếu có thay đổi UI/API upload, chạy ca UI 415 tương ứng. Không chạy lại toàn bộ UI nhiều lần khi không có thay đổi liên quan.
4. Báo cáo từng TC-KB-01..07: precondition, fixture/input, command/test method, expected, actual, PASS/FAIL/NOT RUN, mode/model/dimension và baseline commit. Ghi số test thực tế sau chạy; không dùng số 128 lịch sử hoặc đoán số mới.
5. Ghi lệnh tái tạo DB/test và vị trí JUnit XML/log. Test artifact nằm trong thư mục gitignore; nếu chưa upload artifact CI thì không ghi URL hoặc xác nhận CI đã PASS.
6. Ghi bug đã sửa (nếu có), phần chưa chạy và AI usage; dọn đúng container/storage tạm của phiên. Không tự tick Done SCRUM-47 hoặc xác nhận review của Bình/Quý Phúc.
7. Người phụ trách commit/push/mở PR; reviewer ghi rõ điều đã kiểm tra. Không tự gửi thông báo hoặc PR khi chưa được yêu cầu.

```bash
cd backend
AI_MODE=mock KNOWLEDGE_POLL_DELAY_MS=3600000 ./mvnw --batch-mode --no-transfer-progress verify
cd ../frontend
npm run test:knowledge -- --grep 'server MIME errors'
```

DB phải có pgvector; cách tạo DB test và môi trường được ghi ở [hồ sơ SCRUM-37](../testing/2026-12-06-scrum-37-handoff.md). Nếu dùng công cụ trong `/tmp/clarune-s47-tools`, đó chỉ là môi trường cục bộ, không phải đường dẫn bắt buộc của dự án. Đánh giá Gemini live, bộ >=30 câu hỏi SCRUM-54, seed/demo/release SCRUM-49/64 và báo cáo Template 3 tổng hợp không tự coi là đã hoàn thành trong task này.

## Checklist theo dõi

- [x] Phase 1: baseline, nhánh, mapping TC, checklist và môi trường test riêng.
- [x] Phase 2: upload/sanitize/private file, 15 test PASS và sửa lỗi Unicode control.
- [x] Phase 3: lease/crash/stale completion, 10 test worker PASS.
- [x] Phase 4: retry/backoff/PDF scan, 24 test liên quan PASS.
- [x] Phase 5: publish/archive/snapshot, 9 test publication PASS.
- [x] Phase 6: full verify 136 test, UI 415, báo cáo SCRUM-47 và hồ sơ chờ review/CI.

## Gợi ý commit

| Nhóm việc | Commit |
| --- | --- |
| Mã lỗi đã triển khai | `fix(knowledge): return 415 for unsupported uploads SCRUM-47` |
| Kế hoạch | `docs(plan): record Knowledge test phases SCRUM-47` |
| File validation/security | `test(knowledge): verify upload and private storage SCRUM-47` |
| Lease | `test(knowledge): cover stale worker and lease recovery SCRUM-47` |
| Retry/scan | `test(knowledge): verify retry backoff and scanned PDFs SCRUM-47` |
| Publish/archive | `test(knowledge): verify publication and citation retention SCRUM-47` |
| Báo cáo | `docs(test): record Knowledge acceptance results SCRUM-47` |

Chỉ tạo commit khi có thay đổi tương ứng; không tạo test/commit trùng nội dung đã đủ bằng chứng từ SCRUM-37.
