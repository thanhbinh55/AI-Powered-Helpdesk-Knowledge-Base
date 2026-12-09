# SCRUM-69 · Kết quả kiểm thử và bàn giao Knowledge Authoring

Ngày kiểm tra: **09/12/2026**, UTC+7. Người phụ trách: Nguyễn Đức Lãm. Việc chạy lệnh và tự kiểm tra trong hồ sơ này do **Codex** thực hiện; chưa xác nhận thay người phụ trách, reviewer hoặc owner phía nhận contract.

## Baseline và phạm vi

- Nhánh backend `feat/knowledge-authoring-hybrid`, baseline Phase 8 `037c9d5` (đã có Phase 1–7).
- Main được fetch trong phiên ở `098d5d9`; migration mới nhất trên main là V6. Không có V8 trên ref main này. Không sửa migration V1–V7.
- Frontend [PR #36](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/pull/36) có head `deb5a0bc207996ac48c0c51e6557c23522c121ef`, chưa nằm trong main đã kiểm tra. Đối chiếu `types/api.ts`, `services/knowledgeApi.ts`, editor, detail/history, QaView và CustomerPortal tại head này.
- Tích hợp kiểm thử bằng detached worktree: backend SCRUM-69 + **toàn bộ thư mục frontend PR #36** + bản sửa/test Knowledge Phase 8. Không merge frontend PR #36 vào nhánh backend hoặc mang thay đổi ticket/identity của PR đó vào commit này.
- Bản frontend trên nhánh backend chưa có editor/Hỏi đáp của PR #36; build và fixture trên nhánh này chỉ chứng minh giao diện hiện có. Smoke authoring phải chạy bản kết hợp nêu trên.

## Môi trường và kết quả chạy

Java OpenJDK 21.0.11, Maven Wrapper 3.10.1; Node 24.14.1, npm 11.11.0, Playwright/Chromium headless. CI khai báo Node 22; chưa suy kiểm tra cục bộ thành kết quả CI.

PostgreSQL 16/pgvector trong container **riêng** `clarune-authoring-test-db`, cổng loopback động. DB Maven `clarune_ka_test`; smoke dùng DB `clarune_ka_ui` riêng, backend `127.0.0.1:18089`, Vite `127.0.0.1:4173` proxy đến backend. Không dùng DB demo `clarune-postgres:5432`, Supabase hoặc khóa Gemini thật.

`AI_MODE=mock`, dimension=768. Runtime UI dùng model `mock-gemini-embedding-2-768d`; các test ranking dùng vector kiểm soát hoặc provider stub theo từng suite. Poll Maven một giờ, runtime smoke 200 ms để xử lý job thật nhanh hơn; parse/chunk/embed vẫn chạy nền. Không trộn mock/live trong kho dữ liệu.

| Kiểm tra | Expected | Actual |
| --- | --- | --- |
| Maven verify cuối, chạy tuần tự | Không failure/error/skip, gồm PostgreSQL integration | **221/221 PASS, 32 suite, 0 failure/error/skip, BUILD SUCCESS** |
| Fresh V1–V7 và upgrade V6→V7 | Constraint/default/index đúng, upload/chunk/job/citation cũ còn nguyên | **5/5 PASS** trong `KnowledgeMigrationPostgresTest` ở verify cuối |
| Frontend PR #36 ban đầu | Build và fixture hoạt động | Build PASS; 78 fixture PASS trước sửa nhãn archive; không coi đây là bằng chứng nhãn đúng |
| Frontend kết hợp sau sửa hai trục | Build và fixture PASS | **Build PASS, 78/78 fixture PASS**, 0 skip/flaky/failure; gồm Knowledge/QA/ticket/identity của PR #36 |
| Frontend nhánh backend sau sửa | Build và fixture cũ PASS | **Build PASS, 14/14 fixture PASS**, 0 skip/flaky/failure |
| Patch history UPLOAD trên PR #36 | UPLOAD có metadata V7 không có history/edit; bài web giữ history | **Build PASS, 34/34 fixture Knowledge/version diff/QA PASS**, gồm regression mới; 0 skip/flaky/failure |
| UI dùng backend thật | Authoring/vote/history/archive và upload/Agent hoạt động | **3/3 PASS** trên bản kết hợp; không mock route HTTP |
| CI GitHub và reviewer | Kiểm tra trên PR/commit cuối | **NOT RUN / pending**; chưa push hoặc mở PR trong phiên |

Lượt Maven đầu chạy đồng thời build/fixture có **1 failure** trong `ProviderJsonClientTest.returnsProviderErrorWithinTheDeadlineWhenTheRetryDelayCannotFit`: đo khoảng **424 ms** so với assertion `<400 ms`. Không sửa logic AI hay nới assertion để bỏ qua lỗi. Chạy lại toàn bộ tuần tự sau phần UI, ghi kết quả cuối riêng. Đây là tín hiệu test phụ thuộc lịch CPU; chưa kết luận lỗi provider chỉ từ một lần đo.

Tổng hợp có thể đọc bằng máy: [verification-summary.json](assets/scrum69/verification-summary.json). Log lượt cuối ở `/tmp/clarune-ka-tools/phase8-verify-final.log`, `phase8-integration-build-final.log`, `phase8-integration-fixtures-final.log`, `phase8-root-frontend-build.log`, `phase8-root-fixtures-final.log`; backend XML trong `backend/target/surefire-reports` (gitignore). Không commit log/trace chứa authentication của test.

Môi trường `/tmp` và container test của lượt đầu đã bị dọn giữa phiên. JSON/ảnh đã đưa vào repo trước đó còn nguyên; môi trường riêng được tạo lại để hoàn tất verify/fixture. Log tạm có thể mất khi môi trường bị dọn; bằng chứng được giữ lâu dài là test source, JSON/ảnh dưới đây và kết quả tổng hợp trong hồ sơ này.

Sau kiểm tra đã bỏ các worktree tạm do task tạo, dừng/xóa container DB test `--rm` và xóa env chứa credential ngẫu nhiên. DB demo `clarune-postgres:5432` giữ nguyên. Muốn tái kiểm phải tạo lại môi trường riêng, không dùng env tạm của Phase 1 như một cấu hình bền vững.

## Luồng UI/API thật đã kiểm tra

Test [authoring-real-api.spec.ts](../../frontend/tests/knowledge/authoring-real-api.spec.ts) không dùng `page.route` để giả response. Test đăng nhập bằng form thật; Customer được đăng ký và Agent được tạo qua API trên DB smoke. Token chỉ ở bộ nhớ test/application, không đưa vào ảnh/JSON bàn giao.

1. Admin soạn title/content/category/tags qua editor; POST trả 202/UPLOADED/unpublished, worker thật xử lý lên READY rồi Admin công bố.
2. Customer mở Hỏi đáp, tìm HDMI, đọc Markdown và đổi vote true→false; response totals/myVote khớp, một phiếu được thay thế.
3. API trực tiếp xác nhận Customer đọc/vote UPLOAD đã công bố đều 404, history 403; Agent vẫn semantic search được UPLOAD nội bộ.
4. Admin sửa qua editor; PUT trả 202/unpublished. Customer đọc/vote khi chưa công bố lại bị 404. Sau READY và publish, chỉ nội dung v2 xuất hiện.
5. Admin mở history UI nhận version 2/1 và nội dung đúng, Agent history API 200, Customer vẫn bị chặn. Phiếu Customer cũ còn và đổi lại true được totals 1/0.
6. Admin archive; UI hiện **Lưu trữ / Chưa công bố**, API trả ARCHIVED/unpublished. Customer đọc/vote 404, public-search `data=[]`, UI hiển thị không có kết quả; Admin còn history.

Hai smoke cũ trong [real-api.spec.ts](../../frontend/tests/knowledge/real-api.spec.ts) chạy thêm: upload đoạn chính sách thật → publish → Agent tìm/đọc → archive; upload toàn bộ Markdown corpus → READY → tìm exact chunk → archive. Chúng dùng file `bao-hanh-iphone-apple.md` trong corpus. Hash mock cần query đúng đoạn ở semantic search nội bộ; không dùng kết quả này để khẳng định chất lượng semantic của Gemini.

### JSON và ảnh đã lưu

[contract-samples.json](assets/scrum69/contract-samples.json) chứa response thật create/publish/public-search/detail/feedback/update/history/republish/archive, empty và lỗi quyền. UUID/title/timestamp là fixture cục bộ, không phải dữ liệu khách hàng thật. Không có accessToken, refreshToken, cookie, password hoặc secret.

| Ảnh | Điều đã quan sát |
| --- | --- |
| [Admin công bố](assets/scrum69/admin-published.png) | Bài web đã xử lý và công bố |
| [History](assets/scrum69/admin-history.png) | Hai version và thay đổi nội dung |
| [Customer v2/vote](assets/scrum69/customer-v2-vote.png) | Markdown hiện hành, trạng thái vote và totals |
| [Archive hai trục](assets/scrum69/admin-archived-axes.png) | Xử lý=Lưu trữ, Công bố=Chưa công bố, history còn |
| [Public empty](assets/scrum69/customer-archived-empty.png) | Bài archive không còn trong Hỏi đáp |

## Ma trận kiểm chứng

KA là mã theo dõi trong kế hoạch, không thay mã TC chính thức của SRS. Tất cả kết quả dưới dùng DB/PostgreSQL thật; AI provider được mock/stub.

| ID | Kịch bản / test | Expected và Actual |
| --- | --- | --- |
| KA-01 | `KnowledgeMigrationPostgresTest` | PASS: fresh và upgrade V6→V7; giữ default/constraint/unique hai cột/FK/citation |
| KA-02 | `KnowledgeAuthoringPostgresTest` | PASS: 202 đúng request `content`, snapshot/job nguyên tử, rollback và không embed/file trong HTTP; UI create thật PASS |
| KA-03 | Authoring + UI smoke | Version 2/1, content/editor name đúng shape, quyền staff/history: UI/API PASS |
| KA-04 | `KnowledgeArticleIngestionPostgresTest`, worker suite | PASS: lease/version cũ không ghi đè hoặc FAILED phiên bản mới |
| KA-05 | `KnowledgePublicationPostgresTest` | PASS: citation v1/snapshot còn nguyên sau v2/archive; guard từ chối v1 trước AI-save |
| KA-06 | `KnowledgeReadPostgresTest` | PASS: filter AND/category/tag/status/q, count/pagination/escape, không lộ storage/vector |
| KA-07 | Read/feedback/public suite + UI trực tiếp | PASS: Customer chỉ WEB_EDITOR/READY/published; UPLOAD/history/draft/archive bị chặn |
| KA-08 | Read suite | PASS: 12 GET cạnh tranh có counter 1..12, timestamp không đổi; reject/search/feedback không đếm view |
| KA-09 | `KnowledgeFeedbackPostgresTest` | PASS: một phiếu/user/bài, strict boolean, true↔false, concurrent upsert/rollback/lifecycle; UI đổi vote PASS |
| KA-10 | `KnowledgePublicSearchPostgresTest` | PASS: 0.7/0.3, lọc trước LIMIT, một bài/kết quả, current_version và excerpt Unicode |
| KA-11 | Public suite | PASS: q rỗng không embed; lỗi provider/validation giữ envelope; không fallback âm thầm |
| KA-12 | Full backend, frontend và 3 real UI | PASS các luồng đã chạy: backend 221/221, frontend kết hợp 78/78, frontend nhánh 14/14, real UI 3/3; nhánh history của UPLOAD còn lưu ý ở phần giới hạn |

## Sửa lỗi tìm thấy ở Phase 8

Frontend cũ và PR #36 đều map ARCHIVED thành “Sẵn sàng” ở cột Xử lý, rồi dùng badge công bố để biểu diễn lưu trữ. Sửa helper dùng chung [knowledgeView.tsx](../../frontend/src/features/knowledge/knowledgeView.tsx): Xử lý theo status, Công bố chỉ theo published. Test cũ từng kỳ vọng nhãn sai đã được sửa; một lượt negative chứng minh expectation mới thất bại trước khi sửa helper. Bản nhánh backend chỉ nhận thay đổi nhỏ này, không nhận toàn bộ frontend PR #36.

Smoke upload cũ được cập nhật để dùng được màn Agent PR #36 (đã ở trang search, không có nút chuyển “Tìm kiếm chính sách”), mở lại ledger rõ ràng khi Admin đăng nhập, và kiểm tra nhãn archive mới. Smoke authoring có selector đúng “Sửa bài”; lượt thử đầu dừng vì test dùng nhãn “Sửa bài viết”, không phải lỗi API. Các lượt cuối **3/3 PASS** sau chỉnh test. Playwright fixture mặc định bỏ qua cả hai file `*real-api.spec.ts`, không cần backend thật/credentials trong CI fixture.

Ngoài bản sửa chung hai trục, có [patch history UPLOAD cho owner PR #36](assets/scrum69/pr36-upload-history.patch). Patch chỉ sửa `supportsArticles` thành kiểm tra content khác null, kèm regression fixture UPLOAD có đầy đủ metadata V7. Negative test trên head gốc chứng minh tab history xuất hiện sai; patch áp dụng sạch bằng `git apply --check` trên đúng `deb5a0bc`. Bản kết hợp có cả hai fix build PASS và chạy **34/34 test Knowledge/version diff/QA PASS**, gồm regression mới. Lượt 78 test đầy đủ ở bảng trên chạy trước patch history; không tuyên bố đã chạy 79 test toàn frontend. Không đưa toàn bộ KnowledgeDocumentDetail mới vào nhánh backend chỉ để sửa một guard; owner frontend nhận patch để hợp nhất trên nhánh của mình. Log riêng ở `/tmp/clarune-ka-tools/phase8-history-before-guard.log`, `phase8-history-build.log`, `phase8-history-tests.log`; summary giữ kết quả lâu dài.

## Chạy lại

Chỉ dùng DB/storage riêng; cung cấp DB_URL/DB_USERNAME/DB_PASSWORD/JWT_SECRET, Java 21. Từ backend:

```bash
AI_MODE=mock KNOWLEDGE_POLL_DELAY_MS=3600000 \
  ./mvnw --batch-mode --no-transfer-progress verify
```

Frontend nhánh backend:

```bash
cd frontend
npm ci
npm run build
CI=1 npm run test:knowledge
```

Để kiểm tra authoring/Hỏi đáp, dùng checkout kết hợp với frontend PR #36 như baseline đã ghi; áp dụng bản sửa helper/test của Phase 8 lên head đó. Sau khi Phase 8 được commit, có thể tạo bản kết hợp bằng:

```bash
TASK_INTEGRATION_DIR=$(mktemp -d /tmp/clarune-ka-review.XXXXXX)
git worktree add --detach "$TASK_INTEGRATION_DIR" HEAD
git -C "$TASK_INTEGRATION_DIR" restore --source=origin/pr-36 -- frontend
git diff --binary 037c9d5 HEAD -- frontend > "$TASK_INTEGRATION_DIR/phase8.patch"
git -C "$TASK_INTEGRATION_DIR" apply --3way "$TASK_INTEGRATION_DIR/phase8.patch"
git -C "$TASK_INTEGRATION_DIR" apply "$PWD/docs/testing/assets/scrum69/pr36-upload-history.patch"
cd "$TASK_INTEGRATION_DIR/frontend"
npm ci
npm run build
CI=1 npm run test:knowledge
```

Ref `origin/pr-36` được lấy bằng `git fetch origin refs/pull/36/head:refs/remotes/origin/pr-36`; kiểm tra head trước chạy. Nếu head thay đổi hoặc patch có conflict, đối chiếu lại thay vì ghi đè frontend. Checkout tạm chỉ phục vụ kiểm tra, không push nó thành nhánh task.

Chạy backend riêng ở 18089 từ thư mục không chứa `.env` của dự án, cấu hình `AI_MODE=mock`, DB UI riêng, `KNOWLEDGE_POLL_DELAY_MS=200`, private storage riêng và bootstrap Admin với mật khẩu ngẫu nhiên. Khai báo CORS `http://127.0.0.1:4173`. Trong frontend kết hợp:

```bash
VITE_API_BASE_URL='' VITE_BACKEND_PROXY_TARGET=http://127.0.0.1:18089 \
  KNOWLEDGE_REAL_API=1 CI=1 npm run test:knowledge -- \
  tests/knowledge/authoring-real-api.spec.ts tests/knowledge/real-api.spec.ts
```

Hai biến `KNOWLEDGE_SMOKE_EMAIL`, `KNOWLEDGE_SMOKE_PASSWORD` phải lấy từ Admin của DB smoke qua env riêng; không commit giá trị. Test tạo user/document thật trong DB đó, cần DB không có bài public khác để assertion empty/top-k độc lập. Trước chạy lại, dùng DB mới hoặc archive đúng fixture của lần trước. Sau kiểm tra, dừng process, bỏ DB/storage/worktree riêng; giữ bằng chứng cần review.

## Còn chờ và giới hạn

- **Pending:** owner frontend hợp nhất PR #36, bản sửa status helper và patch history UPLOAD; owner AI/Identity review KnowledgeRetriever/version guard và scalar tên người sửa; chưa có xác nhận owner đã review.
- **NOT RUN:** GitHub Actions trên commit cuối, review/merge thật, Gemini live, đánh giá chất lượng truy hồi trên ≥30 câu hỏi, benchmark lớn/coverage định lượng. Không đánh dấu Done Jira thay người phụ trách.
- Client PR #36 gửi category/tag; status/q ledger đã kiểm ở HTTP backend, không tự thêm bộ lọc UI ngoài contract frontend hiện tại.
- Head PR #36 nguyên bản có thể hiện history cho UPLOAD nhận metadata V7, còn backend giữ history chỉ WEB_EDITOR/404 cho file. Patch bàn giao giới hạn tab bằng content khác null, không đổi quyền API. Ba smoke API thật chạy trước patch này, không bấm tab history của UPLOAD; việc ẩn tab được kiểm riêng bằng fixture có metadata V7, không suy smoke PASS thành nhánh chưa bấm đã được kiểm qua backend thật.
- Mỗi GET detail hợp lệ, kể cả polling và staff, tăng view theo quyết định Phase 1. Đây không phải số người đọc duy nhất. Sửa bài bỏ công bố; cần publish lại.
- API không có expectedVersion nên hai PUT được serialize theo khóa, không có optimistic conflict UI. FTS simple giữ dấu, chưa cam kết tìm không dấu/OCR. Ranking toàn corpus có thể cần tối ưu khi dữ liệu tăng; GIN hiện có không chứng minh planner luôn chọn index.
- Chưa commit/push hoặc gửi thông báo ngoài repo trong phiên; reviewer mặc định Bình review Lãm, reviewer/người merge xác nhận bằng kết quả thực tế.

## Bổ sung sau kiểm toán bảo mật & hiệu năng (09/12/2026)

- **Phạm vi PR #42:** Đã revert toàn bộ thay đổi `frontend/` khỏi nhánh `feat/knowledge-authoring-hybrid` để tránh xung đột với `PR #36`; chuyển migration sang `V9__kb_authoring_and_metrics.sql` (kèm `published_at` trên `knowledge_document_versions` và các index FTS/job/chunk/HNSW).
- **Bảo mật & khóa DB:** Tách projection chi tiết theo vai trò (`CustomerArticleDetailDto`, `AgentDocumentDetailDto`, `KnowledgeDocumentDetailDto`), chuyển `GET /documents/{id}` và `POST /feedback` sang `FOR SHARE` + đếm `viewCount` nguyên tử trong transaction riêng (chỉ đếm với `CUSTOMER`/`AGENT` khi `chunkPage=0` trên bài đã công bố), ẩn các version chưa từng công bố khỏi `AGENT`, áp `@CurrentActor` ở đầu mọi endpoint `KnowledgeController`.
- **Tìm kiếm & Ingestion:** `/public-search` giới hạn `q <= 500`, bổ sung lọc `category`, 2 nhánh top-K (`vector >= 0.55` + GIN FTS `@@` trên `content`/`title`/`tags`), rate limit 30 req/phút/user, `Semaphore` đồng thời và cache embedding ngắn hạn; thêm `batchEmbedContents` (`LiveEmbeddingProviderAdapter`), `JdkClientHttpRequestFactory`, giới hạn trang PDF trong `KnowledgeFileValidator` và chống treo `KnowledgeIngestionWorker`.
- **Kiểm chứng mới nhất (PostgreSQL 16 + pgvector tạm `clarune-audit-test-db`):** `AI_MODE=mock KNOWLEDGE_POLL_DELAY_MS=3600000 ./mvnw --batch-mode --no-transfer-progress clean verify` đạt **226/226 PASS, 0 failure, 0 error, 0 skip, BUILD SUCCESS**.
