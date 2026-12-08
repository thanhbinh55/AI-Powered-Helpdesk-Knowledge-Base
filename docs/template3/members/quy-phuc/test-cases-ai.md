# Ca kiểm thử AI Copilot — Lê Quý Phúc (SCRUM-63)

Kết quả: **7/7 ca Passed** trong lượt chạy ngày 08/12/2026. Năm ca `RPT-GENERATE` là chức năng Tạo gợi ý AI trong [danh mục chung](../../../../reports/testing/TEST_CASE_CATALOG.md). Hai ca còn lại thuộc chức năng khác và là phần bổ sung, không tính vào năm ca đó.

## Môi trường và cách chạy

- Code ứng dụng giống `main` tại `c368221`. Dữ liệu nạp bằng `infra/seed-electronics-demo.py`, với tài liệu mẫu của nhánh SCRUM-54.
- PostgreSQL và pgvector, backend và frontend chạy ở máy, Google Chrome 158, màn hình 1440×900.
- Claude Code viết script Playwright để thao tác trên giao diện, gọi API và đối chiếu cơ sở dữ liệu. Kết quả và ảnh trong từng ca lấy từ lượt này.
- Lê Quý Phúc thử lại bằng tay RPT-GENERATE-01 và RPT-REVIEW-01 ngày 08/12/2026 trên dữ liệu mới, phiếu HD-6F1EED: đều đạt. Gợi ý có sau 8,6 giây, trích đúng tài liệu; bản nháp được thêm câu "Bạn xem thử nhé ạ." rồi gửi thành đúng một tin, gợi ý thành `APPLIED`. Bước gửi lại cùng gợi ý và năm ca còn lại chỉ chạy bằng script.
- Hai lượt trước không được tính: một lượt script bấm nhầm nút lịch sử, một lượt dữ liệu khôi phục thiếu cờ công bố. Cả hai là lỗi của script hoặc dữ liệu thử. Sau khi sửa, cả bảy ca được chạy lại.
- Câu chữ do Gemini soạn có thể khác giữa các lượt, nên kết quả mong đợi kiểm tra trạng thái, nguồn và dữ liệu, không so nguyên văn.

## Danh sách ca kiểm thử

| STT | Tên test case | Đối tượng test | Ý nghĩa |
|---:|---|---|---|
| 1 | RPT-GENERATE-01: Tạo gợi ý khi kho có tài liệu phù hợp | Tạo gợi ý AI | Gợi ý có nguồn đúng và không tự gửi cho khách |
| 2 | RPT-GENERATE-02: Từ chối khi kho không có tài liệu phù hợp | Tạo gợi ý AI | AI không bịa câu trả lời khi thiếu căn cứ |
| 3 | RPT-GENERATE-03: Chặn câu trả lời có trích dẫn bịa | Tạo gợi ý AI | Nội dung dựa trên nguồn không tồn tại không tới được nhân viên |
| 4 | RPT-GENERATE-04: Dịch vụ AI quá thời gian chờ | Tạo gợi ý AI | AI chậm hoặc hỏng không chặn việc trả lời khách |
| 5 | RPT-GENERATE-05: Nhân viên không phụ trách gọi tạo gợi ý | Tạo gợi ý AI | Không lộ nội dung phiếu cho người không có quyền |
| 6 | RPT-REVIEW-01: Sửa bản nháp rồi gửi, sau đó gửi lại cùng gợi ý | Kiểm duyệt và gửi gợi ý | Khách nhận đúng nội dung nhân viên đã duyệt, không bị gửi trùng |
| 7 | RPT-HISTORY-01: Xem lại nguồn sau khi tài liệu bị lưu trữ | Lịch sử gợi ý AI | Vẫn kiểm tra được câu trả lời cũ dựa trên nguồn nào |

## Đặc tả ca kiểm thử

### RPT-GENERATE-01: Tạo gợi ý khi kho có tài liệu phù hợp

| Thuộc tính | Nội dung |
|---|---|
| Test case | RPT-GENERATE-01: Tạo gợi ý khi kho có tài liệu phù hợp |
| Related Use case | UC-14, luồng chính. FR-AI-01, 03, 04, 05, 07; TC-AI-01, 06 |
| Kỹ thuật | Phân vùng tương đương: câu hỏi có căn cứ |
| Context | agent1 đã đăng nhập và đang phụ trách phiếu ở trạng thái Đang xử lý. Kho có 20 tài liệu đã công bố. Gemini thật (`gemini-3.5-flash-lite`, `gemini-embedding-2`), top-k 5, ngưỡng 0,72. |
| Input Data | Phiếu "TV Samsung tự tắt sau hai tiếng": "TV Samsung nhà em cứ xem khoảng 2 tiếng là tự tắt, bật lại thì xem bình thường. Em cần kiểm tra gì?" |
| Expected Output | 1. HTTP 201, trạng thái `GENERATED`.<br>2. Có ít nhất một trích dẫn, trong đó có tài liệu "TV Samsung tự tắt trong lúc xem".<br>3. Số tin nhắn, trạng thái, phiên bản và người phụ trách của phiếu không đổi. |
| Test steps | 1. Mở phiếu trong Phiếu của tôi.<br>2. Bấm Trợ lý AI, rồi Tạo gợi ý trả lời.<br>3. Đọc bản nháp và nguồn.<br>4. Đối chiếu phiếu và tin nhắn trong cơ sở dữ liệu trước và sau. |
| Actual Output | Phiếu HD-13162E. HTTP 201 sau 5,0 giây, `GENERATED`. Bản nháp hướng dẫn kiểm tra hẹn giờ ngủ và tùy chọn tự tắt, có một trích dẫn [1] "TV Samsung tự tắt trong lúc xem". Không có tin nhắn mới, phiếu không đổi. |
| Result | Passed |
| Evidence | [RPT-GENERATE-01](evidence/RPT-GENERATE-01.png) |

### RPT-GENERATE-02: Từ chối khi kho không có tài liệu phù hợp

| Thuộc tính | Nội dung |
|---|---|
| Test case | RPT-GENERATE-02: Từ chối khi kho không có tài liệu phù hợp |
| Related Use case | UC-14, A.3a. FR-AI-03, 06; TC-AI-02 |
| Kỹ thuật | Phân vùng tương đương: câu hỏi không có căn cứ |
| Context | agent1 đã đăng nhập và đang phụ trách phiếu ở trạng thái Đang xử lý. Kho có 20 tài liệu đã công bố. Gemini thật (`gemini-3.5-flash-lite`, `gemini-embedding-2`), top-k 5, ngưỡng 0,72. Kho không có tài liệu về laptop. |
| Input Data | Phiếu "Laptop Dell màn hình xanh": "Laptop Dell của em mở lên là màn hình xanh, hiện mã lỗi rồi tự khởi động lại." |
| Expected Output | 1. HTTP 201, trạng thái `INSUFFICIENT_EVIDENCE`.<br>2. Nội dung gợi ý là null, danh sách trích dẫn rỗng.<br>3. Giao diện báo kho chưa đủ căn cứ và không có nút Chèn vào phản hồi. |
| Test steps | 1. Mở phiếu, bấm Trợ lý AI, rồi Tạo gợi ý trả lời.<br>2. Đọc thông báo và các nút hiển thị.<br>3. Đối chiếu bản ghi gợi ý trong cơ sở dữ liệu. |
| Actual Output | Phiếu HD-548673. HTTP 201, `INSUFFICIENT_EVIDENCE`, nội dung null, 0 trích dẫn, `modelName` null. Giao diện hiện "Kho chính sách chưa đủ căn cứ để đề xuất câu trả lời." và không có nút chèn. |
| Result | Passed |
| Evidence | [RPT-GENERATE-02](evidence/RPT-GENERATE-02.png) |

### RPT-GENERATE-03: Chặn câu trả lời có trích dẫn bịa

| Thuộc tính | Nội dung |
|---|---|
| Test case | RPT-GENERATE-03: Chặn câu trả lời có trích dẫn bịa |
| Related Use case | UC-14, A.5a. FR-AI-05; TC-AI-03 |
| Kỹ thuật | Đoán lỗi: đầu ra của dịch vụ ngoài không hợp lệ |
| Context | agent1 đã đăng nhập và đang phụ trách phiếu ở trạng thái Đang xử lý. Tìm tài liệu bằng Gemini thật; phần soạn câu trả lời trỏ tới máy chủ AI giả chạy ở máy để tạo lỗi có kiểm soát. |
| Input Data | Phiếu "Hỏi đổi TV Samsung Plaza": "Mình mua TV ở Samsung Plaza được 3 ngày, giao sai model. Đổi trả thế nào?" Máy chủ giả trả "Bạn được đổi TV miễn phí trong 90 ngày [99].", trong khi chỉ có tối đa 5 nguồn. |
| Expected Output | 1. HTTP 502, mã `AI_PROVIDER_ERROR`.<br>2. Lần tạo được lưu là `FAILED`, không có nội dung và nguồn.<br>3. Giao diện báo lỗi, không hiện câu "90 ngày".<br>4. Không có tin nhắn mới. |
| Test steps | 1. Đặt máy chủ giả ở chế độ trích nguồn số 99.<br>2. Mở phiếu, bấm Trợ lý AI, rồi Tạo gợi ý trả lời.<br>3. Đọc thông báo; đối chiếu gợi ý và tin nhắn trong cơ sở dữ liệu. |
| Actual Output | Phiếu HD-47D118. Máy chủ giả được gọi đúng một lần. HTTP 502 `AI_PROVIDER_ERROR`; bản ghi `FAILED`, nội dung null, 0 nguồn. Giao diện hiện "Trợ lý AI tạm thời không phản hồi. Bạn vẫn có thể tự soạn và gửi phản hồi.", không có câu bịa. Không có tin nhắn mới. |
| Result | Passed |
| Evidence | [RPT-GENERATE-03](evidence/RPT-GENERATE-03.png) |

### RPT-GENERATE-04: Dịch vụ AI quá thời gian chờ

| Thuộc tính | Nội dung |
|---|---|
| Test case | RPT-GENERATE-04: Dịch vụ AI quá thời gian chờ |
| Related Use case | UC-14, A.4a. FR-AI-09, NFR-REL-01; TC-AI-05 |
| Kỹ thuật | Đoán lỗi: phản hồi 20 giây vượt giới hạn 12 giây |
| Context | agent1 đã đăng nhập và đang phụ trách phiếu ở trạng thái Đang xử lý. Tìm tài liệu bằng Gemini thật; phần soạn câu trả lời trỏ tới máy chủ AI giả chạy ở máy để tạo lỗi có kiểm soát. |
| Input Data | Phiếu "Máy giặt Samsung không lên nguồn": "Bấm nút nguồn máy giặt Samsung không có đèn cũng không kêu gì hết." Máy chủ giả chờ 20 giây mới trả lời. Phản hồi thủ công: "Bạn thử cắm thiết bị khác vào ổ điện này giúp mình nhé." |
| Expected Output | 1. Sau khoảng 12 giây có HTTP 504, mã `AI_PROVIDER_TIMEOUT`.<br>2. Giao diện báo quá thời gian chờ.<br>3. Nhân viên vẫn gửi được phản hồi thủ công: HTTP 201, thêm đúng một tin nhắn. |
| Test steps | 1. Đặt máy chủ giả ở chế độ chờ 20 giây.<br>2. Mở phiếu, bấm Trợ lý AI, rồi Tạo gợi ý trả lời; đo thời gian.<br>3. Đọc thông báo lỗi.<br>4. Nhập phản hồi thủ công, bấm Gửi phản hồi. |
| Actual Output | Phiếu HD-9A8EBE. HTTP 504 `AI_PROVIDER_TIMEOUT` sau 12,1 giây. Giao diện hiện "Trợ lý AI phản hồi quá thời gian chờ. Bạn vẫn có thể tự soạn và gửi phản hồi." Phản hồi thủ công gửi được: HTTP 201, thêm một tin nhắn. |
| Result | Passed |
| Evidence | [RPT-GENERATE-04](evidence/RPT-GENERATE-04.png) |

### RPT-GENERATE-05: Nhân viên không phụ trách gọi tạo gợi ý

| Thuộc tính | Nội dung |
|---|---|
| Test case | RPT-GENERATE-05: Nhân viên không phụ trách gọi tạo gợi ý |
| Related Use case | UC-14, A.2a. FR-AI-01; TC-WF-04 |
| Kỹ thuật | Bảng quyết định theo vai trò và người phụ trách |
| Context | Phiếu do agent1 phụ trách. agent2 và customer1 (chủ phiếu) đã đăng nhập. Tìm tài liệu bằng Gemini thật; phần soạn câu trả lời trỏ tới máy chủ AI giả chạy ở máy để tạo lỗi có kiểm soát. |
| Input Data | Phiếu "Galaxy sạc chậm". `POST` và `GET /api/v1/tickets/{id}/ai-suggestions` bằng token của agent2; `POST` cùng đường dẫn bằng token của customer1. |
| Expected Output | 1. agent2: cả hai lệnh trả HTTP 404 `RESOURCE_NOT_FOUND`.<br>2. customer1: HTTP 403 `FORBIDDEN`.<br>3. Lỗi không chứa nội dung phiếu.<br>4. Không gọi dịch vụ soạn câu trả lời, không lưu gợi ý. |
| Test steps | 1. Ghi số lần máy chủ giả đã được gọi.<br>2. Gửi các lệnh trên qua API, vì giao diện không mở phiếu này cho agent2.<br>3. Đối chiếu số lần gọi và bảng gợi ý. |
| Actual Output | Phiếu HD-AF3DC7. agent2: `POST` 404 `RESOURCE_NOT_FOUND`, "Không tìm thấy phiếu."; `GET` 404. customer1: 403 `FORBIDDEN`. Số lần gọi máy chủ giả không tăng, 0 gợi ý được lưu. |
| Result | Passed |
| Evidence | Phản hồi API, `requestId` `9dd88bfc-d27d-4677-b316-006b9049c751` |

### RPT-REVIEW-01: Sửa bản nháp rồi gửi, sau đó gửi lại cùng gợi ý

| Thuộc tính | Nội dung |
|---|---|
| Test case | RPT-REVIEW-01: Sửa bản nháp rồi gửi, sau đó gửi lại cùng gợi ý |
| Related Use case | UC-15, luồng A và A.4d. FR-AI-07; TC-AI-07 |
| Kỹ thuật | Chuyển trạng thái: `GENERATED` sang `APPLIED`, rồi dùng lại |
| Context | Tiếp theo RPT-GENERATE-01: gợi ý đang ở `GENERATED`, ô phản hồi trống. |
| Input Data | Bản nháp của RPT-GENERATE-01, thêm dòng "Nếu vẫn tự tắt, bạn gửi mình mã model TV nhé." Sau đó gửi lại qua API với cùng `suggestionId`, nội dung "Gửi lại". |
| Expected Output | 1. Chèn xong, ô phản hồi không còn ký hiệu `[1]`, chưa có tin nhắn mới.<br>2. Gửi: HTTP 201, thêm đúng một tin; khách thấy đúng nội dung đã sửa.<br>3. Tin nhắn gắn với gợi ý, gợi ý thành `APPLIED`.<br>4. Gửi lại: HTTP 409 `SUGGESTION_NOT_APPLICABLE`, không thêm tin. |
| Test steps | 1. Bấm Chèn vào phản hồi.<br>2. Thêm dòng trên vào cuối bản nháp.<br>3. Bấm Gửi phản hồi.<br>4. Đọc hội thoại bằng tài khoản customer1.<br>5. Gửi lại cùng `suggestionId` qua API. |
| Actual Output | Phiếu HD-13162E. Bản nháp được chèn không còn `[1]`, chưa gửi. Gửi: HTTP 201, thêm một tin, customer1 đọc được đúng nội dung đã sửa; gợi ý `APPLIED`. Gửi lại: HTTP 409 `SUGGESTION_NOT_APPLICABLE`, số tin không đổi. |
| Result | Passed |
| Evidence | [RPT-REVIEW-01-truoc-khi-gui](evidence/RPT-REVIEW-01-truoc-khi-gui.png)<br>[RPT-REVIEW-01](evidence/RPT-REVIEW-01.png) |

### RPT-HISTORY-01: Xem lại nguồn sau khi tài liệu bị lưu trữ

| Thuộc tính | Nội dung |
|---|---|
| Test case | RPT-HISTORY-01: Xem lại nguồn sau khi tài liệu bị lưu trữ |
| Related Use case | UC-18, A.5a |
| Kỹ thuật | Chuyển trạng thái tài liệu: đã công bố sang lưu trữ |
| Context | Tiếp theo RPT-REVIEW-01: phiếu có một gợi ý đã sử dụng, trích tài liệu "TV Samsung tự tắt trong lúc xem". |
| Input Data | Admin lưu trữ tài liệu trên. agent1 mở lịch sử gợi ý của phiếu. |
| Expected Output | 1. Tài liệu thành `ARCHIVED` và không còn trong kết quả tìm kiếm.<br>2. Lịch sử vẫn có gợi ý, đoạn trích giống hệt lúc tạo.<br>3. Xem lịch sử không tạo gợi ý mới. |
| Test steps | 1. Admin lưu trữ tài liệu qua API.<br>2. agent1 mở phiếu, bấm Trợ lý AI, rồi Lịch sử (1).<br>3. Chọn gợi ý, bấm nguồn [1].<br>4. So đoạn trích với dữ liệu lúc tạo; tìm kiếm lại tài liệu qua API. |
| Actual Output | Phiếu HD-13162E. Tài liệu `ARCHIVED`, tìm kiếm không còn trả về. Lịch sử hiện một mục Đã sử dụng, 1 nguồn; đoạn trích giống hệt lúc tạo. Số gợi ý không đổi. |
| Result | Passed |
| Evidence | [RPT-HISTORY-01-danh-sach](evidence/RPT-HISTORY-01-danh-sach.png)<br>[RPT-HISTORY-01](evidence/RPT-HISTORY-01.png) |
