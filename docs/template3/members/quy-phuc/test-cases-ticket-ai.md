# Ca kiểm thử tạo phiếu hỗ trợ và trợ lý AI

> **Dự án** Clarune — AI-Powered Helpdesk & Knowledge Base<br>
> **Thành viên** Lê Quý Phúc (`24120121`) · Nhóm 04<br>
> **Phạm vi** Test case 26–30 và 81–96 thuộc [SCRUM-74](https://ngovietthanhbinh2006-1790671331599.atlassian.net/browse/SCRUM-74), kèm test case 97–106<br>
> **Tài liệu nhóm** [Template 3](https://docs.google.com/document/d/1xczx2-ZIpk1optPVunAbMWxj3WDv2yXIVjYA6P-iWA4/edit?tab=t.0)<br>
> **Mã nguồn đối chiếu** `origin/main` (`3054aa2`), PostgreSQL 18.7 (`pgvector`), `AI_MODE=live`

Ngày 11/12/2026, toàn bộ **31/31 ca kiểm thử** trong đợt rà soát này (**21 ca** `26–30`, `81–96` thuộc `SCRUM-74` và **10 ca bổ sung** `97–106`) đều đạt (`Passed`) trên bản `origin/main` (`3054aa2`):

- **25 ca chạy trực tiếp trên stack cục bộ (`AI_MODE=live` với Gemini và Chromium 1440×900, `reducedMotion: 'reduce'`):** `26–30`, `81–82`, `84` (giao diện), `85–87`, `91–92`, `94–106`. Các ca `30`, `85`, `91` gọi thêm API trực tiếp cho tình huống không có nút tương ứng trên giao diện.
- **6 ca dùng Maven JUnit / điều kiện mô phỏng trên PostgreSQL 18.7 (`clarune_scrum74_junit`):** `83` (mô phỏng `LLMChatProviderPort`), `84` (mô phỏng HTTP 504 ở UI kèm 2 bài test timeout backend), `88–90` (integration test đồng thời và rollback transaction), `93` (integration test 51 bản ghi), cùng bộ integration test đối chiếu cho `94–95`.
- Tệp báo cáo cũ [test-cases-ai.md](test-cases-ai.md) và tám ảnh `RPT-*.png` của `SCRUM-63` được giữ nguyên.

## 3.1. Danh sách các test case

| STT | Tên test case | Đối tượng test | Kết quả | Ý nghĩa |
|---:|---|---|---|---|
| 26 | Tạo phiếu với nội dung hợp lệ | Tạo phiếu | Passed | Xác minh khách hàng tạo được phiếu mới kèm tin nhắn đầu tiên và sự kiện lịch sử. |
| 27 | Tạo phiếu với tiêu đề quá ngắn | Tạo phiếu | Passed | Xác minh chặn tiêu đề dưới 5 ký tự trên cả giao diện và API. |
| 28 | Tạo phiếu với tiêu đề quá dài | Tạo phiếu | Passed | Xác minh giới hạn tiêu đề tối đa 150 ký tự trên UI và từ chối >150 ký tự ở API. |
| 29 | Tạo phiếu với mô tả quá ngắn | Tạo phiếu | Passed | Xác minh chặn mô tả dưới 10 ký tự trên cả giao diện và API. |
| 30 | Tạo phiếu khi chưa đăng nhập | Tạo phiếu | Passed | Xác minh từ chối tạo phiếu khi chưa xác thực (HTTP 401). |
| 81 | Tạo gợi ý khi có tài liệu phù hợp | Trợ lý AI | Passed | Xác minh tạo bản nháp có trích dẫn đúng tài liệu mà không gửi tin nhắn công khai. |
| 82 | Tạo gợi ý khi kho tri thức thiếu căn cứ | Trợ lý AI | Passed | Xác minh từ chối bịa câu trả lời khi kho tri thức thiếu căn cứ. |
| 83 | Xử lý gợi ý trỏ đến nguồn ngoài danh sách | Trợ lý AI (JUnit) | Passed | Xác minh chặn gợi ý trỏ tới trích dẫn ngoài tập tài liệu truy xuất. |
| 84 | Xử lý khi trợ lý phản hồi quá thời gian chờ | Trợ lý AI (UI + JUnit) | Passed | Xác minh xử lý quá thời gian chờ AI an toàn, không làm mất hội thoại. |
| 85 | Yêu cầu gợi ý bằng tài khoản không có quyền | Phân quyền trợ lý AI | Passed | Xác minh chặn nhân viên không phụ trách và khách hàng gọi trợ lý AI. |
| 86 | Sửa gợi ý trước khi gửi cho khách hàng | Duyệt & gửi gợi ý AI | Passed | Xác minh nhân viên chỉnh sửa bản nháp trước khi gửi và đánh dấu Đã sử dụng. |
| 87 | Bỏ gợi ý rồi thử dùng lại | Bỏ gợi ý AI | Passed | Xác minh gợi ý đã bỏ không thể bỏ lại hoặc sử dụng tiếp (HTTP 409). |
| 88 | Hai thao tác cùng xác nhận sử dụng một gợi ý | Đồng thời (JUnit) | Passed | Xác minh hai thao tác cùng áp dụng một gợi ý chỉ thành công một lần. |
| 89 | Gửi và bỏ cùng một gợi ý | Đồng thời (JUnit) | Passed | Xác minh xung đột giữa gửi và bỏ cùng một gợi ý cho kết quả nhất quán. |
| 90 | Hủy thao tác đang ghi nhận sử dụng gợi ý | Transaction (JUnit) | Passed | Xác minh hoàn tác transaction đưa gợi ý về nháp và không lưu tin nhắn. |
| 91 | Dùng gợi ý trên một phiếu khác | Kiểm tra phạm vi gợi ý | Passed | Xác minh không thể dùng gợi ý của phiếu này để trả lời phiếu khác. |
| 92 | Xem lịch sử gợi ý theo thời gian | Lịch sử gợi ý AI | Passed | Xác minh danh sách lịch sử xếp mới nhất trước kèm thời điểm và người yêu cầu. |
| 93 | Mở lịch sử khi có hơn 50 gợi ý | Lịch sử gợi ý AI (JUnit) | Passed | Xác minh truy vấn lịch sử giới hạn đúng 50 gợi ý gần nhất. |
| 94 | Đọc lại đoạn trích sau khi tài liệu được lưu trữ | Lưu trữ tài liệu nguồn | Passed | Xác minh vẫn đọc được tiêu đề, đoạn trích và số trang sau khi lưu trữ tài liệu. |
| 95 | Xem liên kết nguồn gốc của đoạn trích | Liên kết nguồn gốc | Passed | Xác minh đoạn trích từ bản v1 giữ nguyên URL nguồn v1 sau khi sửa v2 và lưu trữ. |
| 96 | Xem lịch sử gợi ý sau khi đổi người phụ trách | Phân quyền sau bàn giao | Passed | Xác minh nhân viên cũ mất quyền xem lịch sử AI sau khi chuyển phiếu. |
| 97 | Khóa tài khoản sau năm lần nhập sai mật khẩu | Khóa tài khoản | Passed | Xác minh khóa tạm thời sau 5 lần nhập sai mật khẩu liên tiếp. |
| 98 | Khách hàng mở lại hoặc đóng phiếu đã giải quyết | Vòng đời phiếu | Passed | Xác minh khách hàng mở lại hoặc đóng phiếu đã giải quyết và chặn nhắn thêm. |
| 99 | Gửi gợi ý đã cũ sau khi khách nhắn thêm | Kiểm tra bản nháp cũ | Passed | Xác minh chặn gửi gợi ý cũ khi khách hàng vừa nhắn thêm tin mới (HTTP 409). |
| 100 | Tự phân loại và đánh dấu phiếu khẩn cấp | Tự động phân loại & ưu tiên | Passed | Xác minh gán danh mục, đánh dấu Khẩn cấp và giữ nguyên thứ tự hàng đợi. |
| 101 | Tạo tóm tắt cho phiếu đang xử lý | Tóm tắt hội thoại AI | Passed | Xác minh nhân viên tạo được tóm tắt có kiểm soát quyền từ phía khách hàng. |
| 102 | Soạn bài viết nháp từ phiếu đã giải quyết | Chuyển phiếu thành bài viết | Passed | Xác minh soạn nháp bài viết từ phiếu đã giải quyết ở phiên bản 1 chưa công bố. |
| 103 | Ghi chú nội bộ không đưa vào tóm tắt | Tóm tắt hội thoại AI | Passed | Xác minh ghi chú nội bộ không bị đưa vào nội dung tóm tắt. |
| 104 | Che số điện thoại và email trong tóm tắt | Bảo mật tóm tắt AI | Passed | Xác minh số điện thoại và email khách hàng không xuất hiện trong tóm tắt. |
| 105 | Cập nhật tóm tắt khi khách nhắn thêm | Cập nhật tóm tắt AI | Passed | Xác minh giữ cache khi hội thoại không đổi và cập nhật khi có tin mới. |
| 106 | Phiếu đã giải quyết không tạo thêm tóm tắt | Tóm tắt trên phiếu đã đóng/giải quyết | Passed | Xác minh không cho tạo hay cập nhật tóm tắt trên phiếu đã giải quyết. |

## 3.2. Đặc tả các test case

### 3.2.26. Test case 26

| Thuộc tính | Nội dung |
|---|---|
| Test case | Tạo phiếu với nội dung hợp lệ |
| Related Use case | UC-05 – Tạo yêu cầu hỗ trợ |
| Context | Khách hàng đã đăng nhập và có quyền tạo phiếu. |
| Input Data | Tiêu đề “TV tự tắt”. Mô tả “TV tự tắt sau hai tiếng sử dụng.” |
| Expected Output | Một phiếu mới được tạo cho khách hàng, ở trạng thái Mới tạo, mức ưu tiên thường. Mô tả xuất hiện thành tin nhắn đầu tiên và lịch sử ghi nhận việc tạo phiếu. |
| Test steps | 1. Gửi phiếu với tiêu đề và mô tả đã chuẩn bị. |
| Actual Output | Phiếu `HD-1000000` được tạo ở trạng thái Mới tạo (`OPEN`), ưu tiên thường (`NORMAL`). Khách hàng và Quản trị viên đều thấy tin nhắn đầu tiên; `GET /api/v1/tickets/{id}/events` ghi nhận 1 sự kiện `TICKET_CREATED`. |
| Result | Passed |

![Hình 26.1. Khách hàng thấy phiếu HD-1000000 ở trạng thái Mới (trái) và Quản trị viên thấy phiếu mới kèm ưu tiên thường trên Phiếu tiếp nhận (phải)](evidence/TC-26-hai-anh.jpg)

*Hình 26.1. Khách hàng thấy phiếu HD-1000000 ở trạng thái Mới (trái) và Quản trị viên thấy phiếu mới kèm ưu tiên thường trên Phiếu tiếp nhận (phải).*

### 3.2.27. Test case 27

| Thuộc tính | Nội dung |
|---|---|
| Test case | Tạo phiếu với tiêu đề quá ngắn |
| Related Use case | UC-05 – Tạo yêu cầu hỗ trợ |
| Context | Khách hàng đã đăng nhập. Mô tả đáp ứng yêu cầu độ dài. |
| Input Data | Tiêu đề “TV01” có 4 ký tự. Mô tả “TV tự tắt sau hai tiếng sử dụng.” |
| Expected Output | Hệ thống từ chối vì tiêu đề phải có ít nhất 5 ký tự. Không tạo phiếu hoặc tin nhắn mới. |
| Test steps | 1. Gửi yêu cầu tạo phiếu với tiêu đề 4 ký tự. |
| Actual Output | Nút Gửi yêu cầu bị khóa (`disabled = true`) trên giao diện; gọi API trực tiếp trả HTTP 400 (`VALIDATION_FAILED`). Tổng số phiếu giữ nguyên `1 -> 1`. |
| Result | Passed |

![Hình 27.1. Giao diện chặn gửi khi tiêu đề 4 ký tự "TV01" (trái) và kết quả API HTTP 400 VALIDATION_FAILED giữ nguyên số phiếu (phải)](evidence/TC-27-hai-anh.jpg)

*Hình 27.1. Giao diện chặn gửi khi tiêu đề 4 ký tự "TV01" (trái) và kết quả API HTTP 400 VALIDATION_FAILED giữ nguyên số phiếu (phải).*

### 3.2.28. Test case 28

| Thuộc tính | Nội dung |
|---|---|
| Test case | Tạo phiếu với tiêu đề quá dài |
| Related Use case | UC-05 – Tạo yêu cầu hỗ trợ |
| Context | Khách hàng đã đăng nhập. Mô tả đáp ứng yêu cầu độ dài. |
| Input Data | Tiêu đề gồm 151 ký tự A. Mô tả “TV tự tắt sau hai tiếng sử dụng.” |
| Expected Output | Hệ thống từ chối vì tiêu đề chỉ được dài tối đa 150 ký tự. Không tạo phiếu mới. |
| Test steps | 1. Chuẩn bị và kiểm tra độ dài tiêu đề. |
| Actual Output | Ô tiêu đề trên giao diện giới hạn tối đa 150 ký tự; gọi API trực tiếp với 151 ký tự trả HTTP 400 (`VALIDATION_FAILED`). Tổng số phiếu giữ nguyên `1 -> 1`. |
| Result | Passed |

![Hình 28.1. Ô nhập tiêu đề giới hạn 150 ký tự trên giao diện (trái) và API từ chối chuỗi 151 ký tự với HTTP 400 (phải)](evidence/TC-28-hai-anh.jpg)

*Hình 28.1. Ô nhập tiêu đề giới hạn 150 ký tự trên giao diện (trái) và API từ chối chuỗi 151 ký tự với HTTP 400 (phải).*

### 3.2.29. Test case 29

| Thuộc tính | Nội dung |
|---|---|
| Test case | Tạo phiếu với mô tả quá ngắn |
| Related Use case | UC-05 – Tạo yêu cầu hỗ trợ |
| Context | Khách hàng đã đăng nhập. Tiêu đề hợp lệ. |
| Input Data | Tiêu đề “Tivi bị lỗi”. Mô tả “123456789” có 9 ký tự. |
| Expected Output | Hệ thống từ chối vì mô tả phải có ít nhất 10 ký tự. Không tạo phiếu mới. |
| Test steps | 1. Gửi yêu cầu tạo phiếu với mô tả 9 ký tự. |
| Actual Output | Nút Gửi yêu cầu bị khóa (`disabled = true`) trên giao diện; gọi API trực tiếp trả HTTP 400 (`VALIDATION_FAILED`). Tổng số phiếu giữ nguyên `1 -> 1`. |
| Result | Passed |

![Hình 29.1. Giao diện chặn gửi khi mô tả chỉ có 9 ký tự (trái) và phản hồi API HTTP 400 giữ nguyên số phiếu (phải)](evidence/TC-29-hai-anh.jpg)

*Hình 29.1. Giao diện chặn gửi khi mô tả chỉ có 9 ký tự (trái) và phản hồi API HTTP 400 giữ nguyên số phiếu (phải).*

### 3.2.30. Test case 30

| Thuộc tính | Nội dung |
|---|---|
| Test case | Tạo phiếu khi chưa đăng nhập |
| Related Use case | UC-05 – Tạo yêu cầu hỗ trợ |
| Context | Người gửi chưa đăng nhập. |
| Input Data | Tiêu đề “TV tự tắt”. Mô tả “TV tự tắt sau hai tiếng sử dụng.” |
| Expected Output | Hệ thống từ chối vì người gửi chưa xác thực. Không tạo phiếu mới. |
| Test steps | 1. Gửi yêu cầu tạo phiếu khi chưa đăng nhập. |
| Actual Output | Yêu cầu chưa xác thực trả HTTP 401 (`UNAUTHORIZED`). Đối chiếu qua tài khoản Quản trị viên cho thấy tổng số phiếu giữ nguyên `1 -> 1`. |
| Result | Passed |

![Hình 30.1. Kết quả gửi POST /api/v1/tickets chưa đăng nhập bị từ chối HTTP 401 UNAUTHORIZED và số phiếu Quản trị viên giữ nguyên](evidence/TC-30.png)

*Hình 30.1. Kết quả gửi POST /api/v1/tickets chưa đăng nhập bị từ chối HTTP 401 UNAUTHORIZED và số phiếu Quản trị viên giữ nguyên.*

### 3.2.81. Test case 81

| Thuộc tính | Nội dung |
|---|---|
| Test case | Tạo gợi ý khi có tài liệu phù hợp |
| Related Use case | UC-14 – Tạo gợi ý câu trả lời bằng AI |
| Context | Nhân viên đang phụ trách phiếu. Kho tri thức có tài liệu liên quan đã công bố. |
| Input Data | Phiếu hỏi về TV tự tắt và nguồn hướng dẫn kiểm tra hẹn giờ ngủ. |
| Expected Output | Trợ lý tạo bản nháp có dẫn nguồn phù hợp. Hội thoại không có tin nhắn mới. |
| Test steps | 1. Yêu cầu tạo gợi ý trên phiếu.<br>2. Kiểm tra nội dung và tài liệu được dẫn.<br>3. Đọc lại hội thoại của phiếu. |
| Actual Output | Hệ thống trả HTTP 201 (`GENERATED`) trên `HD-1000000` kèm ba trích dẫn cùng tài liệu "TV Samsung tự tắt trong lúc xem". Số tin nhắn giữ nguyên `1 -> 1`. |
| Result | Passed |

![Hình 81.1. Trợ lý AI tạo gợi ý trạng thái Gợi ý trên HD-1000000 kèm ba trích dẫn tài liệu TV Samsung tự tắt, hội thoại vẫn giữ nguyên](evidence/TC-81.jpg)

*Hình 81.1. Trợ lý AI tạo gợi ý trạng thái Gợi ý trên HD-1000000 kèm ba trích dẫn tài liệu TV Samsung tự tắt, hội thoại vẫn giữ nguyên.*

### 3.2.82. Test case 82

| Thuộc tính | Nội dung |
|---|---|
| Test case | Tạo gợi ý khi kho tri thức thiếu căn cứ |
| Related Use case | UC-14 – Tạo gợi ý câu trả lời bằng AI |
| Context | Nhân viên đang phụ trách phiếu. Kho kiểm thử không có tài liệu đủ liên quan. |
| Input Data | Phiếu hỏi về máy tính Dell hiển thị màn hình xanh. |
| Expected Output | Trợ lý báo thiếu căn cứ, không đưa ra bản nháp hoặc trích dẫn. |
| Test steps | 1. Yêu cầu tạo gợi ý cho phiếu đã chuẩn bị.<br>2. Kiểm tra trạng thái gợi ý và danh sách nguồn. |
| Actual Output | Hệ thống trả HTTP 201 (`INSUFFICIENT_EVIDENCE`) trên `HD-1000001`, không có trích dẫn và không hiển thị nút Chèn vào phản hồi. |
| Result | Passed |

![Hình 82.1. Phiếu Laptop Dell màn hình xanh (HD-1000001) báo Thiếu căn cứ, không trích dẫn và không hiện nút Chèn vào phản hồi](evidence/TC-82.jpg)

*Hình 82.1. Phiếu Laptop Dell màn hình xanh (HD-1000001) báo Thiếu căn cứ, không trích dẫn và không hiện nút Chèn vào phản hồi.*

### 3.2.83. Test case 83

| Thuộc tính | Nội dung |
|---|---|
| Test case | Xử lý gợi ý trỏ đến nguồn ngoài danh sách |
| Related Use case | UC-14 – Tạo gợi ý câu trả lời bằng AI |
| Context | Phiếu do nhân viên phụ trách. Kho có tài liệu phù hợp và đã công bố. |
| Input Data | Dữ liệu kiểm thử mô phỏng câu trả lời dẫn đến một nguồn nằm ngoài các tài liệu tìm được. |
| Expected Output | Hệ thống từ chối bản nháp có trích dẫn sai, ghi nhận lần tạo thất bại và giữ nguyên hội thoại. |
| Test steps | 1. Yêu cầu tạo gợi ý với dữ liệu đã chuẩn bị.<br>2. Kiểm tra phản hồi của trợ lý, lịch sử gợi ý và hội thoại. |
| Actual Output | `AISuggestionApplicationServiceTest#tcAi03CitationOutsideRetrievedSetIsRejectedAndRecordedAsFailed` đạt (`Tests run: 1, Failures: 0`): trả `AI_PROVIDER_ERROR` (HTTP 502), lưu attempt `FAILED` với `INVALID_CITATION`, hội thoại không đổi. |
| Result | Passed |

![Hình 83.1. Kết quả JUnit AISuggestionApplicationServiceTest (mô phỏng LLMChatProviderPort) xác nhận chặn trích dẫn ngoài tập truy xuất và lưu trạng thái FAILED](evidence/TC-83.png)

*Hình 83.1. Kết quả JUnit AISuggestionApplicationServiceTest (mô phỏng LLMChatProviderPort) xác nhận chặn trích dẫn ngoài tập truy xuất và lưu trạng thái FAILED.*

### 3.2.84. Test case 84

| Thuộc tính | Nội dung |
|---|---|
| Test case | Xử lý khi trợ lý phản hồi quá thời gian chờ |
| Related Use case | UC-14 – Tạo gợi ý câu trả lời bằng AI |
| Context | Phiếu đang được nhân viên xử lý. Kho có nguồn phù hợp. |
| Input Data | Một lần tạo gợi ý được mô phỏng để vượt quá thời gian chờ. |
| Expected Output | Hệ thống báo quá thời gian chờ và ghi nhận lần tạo thất bại. Hội thoại vẫn đọc được và giữ nguyên nội dung. |
| Test steps | 1. Yêu cầu tạo gợi ý trong tình huống quá thời gian chờ.<br>2. Kiểm tra kết quả và mở lại hội thoại. |
| Actual Output | Trên giao diện (`HD-1000002`, mock HTTP 504), trợ lý báo "Trợ lý AI phản hồi quá thời gian chờ. Bạn vẫn có thể tự soạn và gửi phản hồi." và giữ nguyên hội thoại. Hai bài JUnit (`tcAi05ProviderTimeoutIsReportedAndRecorded` và `tcAi05SlowProviderTimesOut`) đạt (`Tests run: 2, Failures: 0`). |
| Result | Passed |

![Hình 84.1. Giao diện báo lỗi AI quá thời gian chờ và giữ nguyên hội thoại trên HD-1000002 (trái) cùng kết quả hai ca JUnit timeout HTTP 504 (phải)](evidence/TC-84-hai-anh.jpg)

*Hình 84.1. Giao diện báo lỗi AI quá thời gian chờ và giữ nguyên hội thoại trên HD-1000002 (trái) cùng kết quả hai ca JUnit timeout HTTP 504 (phải).*

### 3.2.85. Test case 85

| Thuộc tính | Nội dung |
|---|---|
| Test case | Yêu cầu gợi ý bằng tài khoản không có quyền |
| Related Use case | UC-14 – Tạo gợi ý câu trả lời bằng AI |
| Context | Một nhân viên đang phụ trách phiếu. Nhân viên khác không có quyền xem phiếu. Khách hàng là người tạo phiếu. |
| Input Data | Nhân viên không phụ trách thử tạo và xem gợi ý. Khách hàng thử yêu cầu tạo gợi ý. |
| Expected Output | Các yêu cầu đều bị từ chối theo quyền của người gửi. Không có gợi ý mới được lưu. |
| Test steps | 1. Gửi lần lượt các yêu cầu bằng hai tài khoản.<br>2. Dùng tài khoản nhân viên phụ trách kiểm tra lại lịch sử gợi ý. |
| Actual Output | Trên `HD-1000003` do nhân viên A phụ trách, nhân viên B gọi POST và GET đều nhận HTTP 404 (`RESOURCE_NOT_FOUND`), khách hàng gọi POST nhận HTTP 403 (`FORBIDDEN`), lịch sử của nhân viên A vẫn 0 mục. |
| Result | Passed |

![Hình 85.1. Kiểm chứng phân quyền gọi Trợ lý AI trên HD-1000003: nhân viên không phụ trách nhận HTTP 404, khách hàng nhận HTTP 403, lịch sử giữ rỗng](evidence/TC-85.png)

*Hình 85.1. Kiểm chứng phân quyền gọi Trợ lý AI trên HD-1000003: nhân viên không phụ trách nhận HTTP 404, khách hàng nhận HTTP 403, lịch sử giữ rỗng.*

### 3.2.86. Test case 86

| Thuộc tính | Nội dung |
|---|---|
| Test case | Sửa gợi ý trước khi gửi cho khách hàng |
| Related Use case | UC-15 – Kiểm duyệt, chỉnh sửa và gửi phản hồi từ gợi ý AI |
| Context | Phiếu đang xử lý và có một gợi ý trả lời mới. Nhân viên phụ trách có quyền gửi phản hồi. |
| Input Data | Sửa bản nháp thành “Nếu tivi vẫn mất tiếng, vui lòng cho biết mã mẫu.” |
| Expected Output | Hội thoại công khai xuất hiện đúng một phản hồi có nội dung đã sửa. Gợi ý được đánh dấu Đã sử dụng. |
| Test steps | 1. Dùng gợi ý làm bản nháp.<br>2. Sửa nội dung rồi gửi phản hồi công khai.<br>3. Đọc lại hội thoại từ phía khách hàng và kiểm tra trạng thái gợi ý. |
| Actual Output | Khách hàng đọc được đúng nội dung đã sửa ("Nếu tivi vẫn tự tắt hoặc mất tiếng, vui lòng cho biết mã mẫu.") trên `HD-1000000`. Gợi ý chuyển sang trạng thái `APPLIED` (Đã sử dụng). |
| Result | Passed |

![Hình 86.1. Nhân viên chỉnh sửa bản nháp gửi khách với trạng thái Đã sử dụng trên HD-1000000 (trái) và khách hàng đọc đúng nội dung đã sửa (phải)](evidence/TC-86-hai-anh.jpg)

*Hình 86.1. Nhân viên chỉnh sửa bản nháp gửi khách với trạng thái Đã sử dụng trên HD-1000000 (trái) và khách hàng đọc đúng nội dung đã sửa (phải).*

### 3.2.87. Test case 87

| Thuộc tính | Nội dung |
|---|---|
| Test case | Bỏ gợi ý rồi thử dùng lại |
| Related Use case | UC-15 – Kiểm duyệt, chỉnh sửa và gửi phản hồi từ gợi ý AI |
| Context | Nhân viên có một bản nháp gợi ý mới trên phiếu đang xử lý. |
| Input Data | Cùng một bản nháp được dùng cho hai lần bỏ và một lần thử sử dụng lại. |
| Expected Output | Lần bỏ đầu thành công. Sau đó hệ thống từ chối bỏ lần nữa hoặc sử dụng bản nháp đã bỏ. |
| Test steps | 1. Bỏ bản nháp lần đầu.<br>2. Thử bỏ lần hai trên cùng bản nháp.<br>3. Thử sử dụng bản nháp đó để chuẩn bị gửi phản hồi. |
| Actual Output | Trên `HD-1000004`, gợi ý chuyển sang Đã bỏ và hiện nút Tiếp tục soạn thủ công. Bỏ lần hai và gửi tin nhắn gắn cùng `suggestionId` đều bị từ chối HTTP 409 (`SUGGESTION_NOT_APPLICABLE`). |
| Result | Passed |

![Hình 87.1. Giao diện xác nhận Đã bỏ gợi ý trên HD-1000004 (trái) và API từ chối bỏ lần hai hoặc dùng lại với HTTP 409 (phải)](evidence/TC-87-hai-anh.jpg)

*Hình 87.1. Giao diện xác nhận Đã bỏ gợi ý trên HD-1000004 (trái) và API từ chối bỏ lần hai hoặc dùng lại với HTTP 409 (phải).*

### 3.2.88. Test case 88

| Thuộc tính | Nội dung |
|---|---|
| Test case | Hai thao tác cùng xác nhận sử dụng một gợi ý |
| Related Use case | UC-15 – Kiểm duyệt, chỉnh sửa và gửi phản hồi từ gợi ý AI |
| Context | Một bản nháp chưa được sử dụng. Hai thao tác xử lý cùng một bản nháp được thực hiện độc lập. |
| Input Data | Hai yêu cầu cùng đánh dấu bản nháp là đã sử dụng. |
| Expected Output | Một lần đánh dấu thành công và có thời điểm sử dụng. Lần còn lại bị từ chối. |
| Test steps | 1. Chuẩn bị hai yêu cầu trên cùng bản nháp.<br>2. Cho hai yêu cầu xử lý chồng thời gian.<br>3. Kiểm tra trạng thái, thời điểm sử dụng và phản hồi của yêu cầu còn lại. |
| Actual Output | `SuggestionWorkflowPostgresTest#twoAppliesCreateOneLinkedPublicReply` trên PostgreSQL 18.7 đạt (`Tests run: 1, Failures: 0`): đúng một lượt thành công (HTTP 201, `APPLIED`), lượt còn lại bị từ chối 409 và chỉ tạo một tin nhắn `PUBLIC`. |
| Result | Passed |

![Hình 88.1. Kết quả integration test trên PostgreSQL 18.7 xác nhận hai luồng cùng áp dụng một gợi ý chỉ tạo một tin nhắn PUBLIC và một lần từ chối 409](evidence/TC-88.png)

*Hình 88.1. Kết quả integration test trên PostgreSQL 18.7 xác nhận hai luồng cùng áp dụng một gợi ý chỉ tạo một tin nhắn PUBLIC và một lần từ chối 409.*

### 3.2.89. Test case 89

| Thuộc tính | Nội dung |
|---|---|
| Test case | Gửi và bỏ cùng một gợi ý |
| Related Use case | UC-15 – Kiểm duyệt, chỉnh sửa và gửi phản hồi từ gợi ý AI |
| Context | Gợi ý chưa được sử dụng. Ca kiểm thử được thiết lập để thao tác gửi bắt đầu xử lý trước. |
| Input Data | Một yêu cầu gửi và một yêu cầu bỏ cho cùng gợi ý. |
| Expected Output | Khi thao tác gửi hoàn tất việc ghi nhận, gợi ý ở trạng thái Đã sử dụng. Thao tác bỏ không được ghi đè trạng thái đó. |
| Test steps | 1. Bắt đầu xử lý yêu cầu gửi.<br>2. Cho yêu cầu bỏ đi vào xử lý trước khi yêu cầu gửi kết thúc.<br>3. Kiểm tra kết quả và trạng thái cuối của gợi ý. |
| Actual Output | `AISuggestionPostgresTest#sendAndDiscardRaceLetsOnlyOneWin` và `SuggestionWorkflowPostgresTest#applyAndDiscardCommitOneConsistentOutcome` trên PostgreSQL 18.7 đạt (`Tests run: 2, Failures: 0`): trạng thái cuối là `APPLIED`, thao tác Bỏ bị từ chối. |
| Result | Passed |

![Hình 89.1. Kết quả integration test trên PostgreSQL 18.7 xác nhận xung đột Gửi và Bỏ cho một kết quả nhất quán là Đã sử dụng](evidence/TC-89.png)

*Hình 89.1. Kết quả integration test trên PostgreSQL 18.7 xác nhận xung đột Gửi và Bỏ cho một kết quả nhất quán là Đã sử dụng.*

### 3.2.90. Test case 90

| Thuộc tính | Nội dung |
|---|---|
| Test case | Hủy thao tác đang ghi nhận sử dụng gợi ý |
| Related Use case | UC-15 – Kiểm duyệt, chỉnh sửa và gửi phản hồi từ gợi ý AI |
| Context | Gợi ý đang ở dạng bản nháp, chưa có thời điểm sử dụng. |
| Input Data | Tình huống giả lập hủy toàn bộ thao tác sau khi hệ thống bắt đầu ghi nhận việc sử dụng gợi ý. |
| Expected Output | Gợi ý trở về trạng thái bản nháp. Hệ thống không lưu thời điểm sử dụng. |
| Test steps | 1. Bắt đầu ghi nhận một gợi ý đã được dùng.<br>2. Hủy thao tác trước khi lưu hoàn tất.<br>3. Đọc lại trạng thái và thời điểm sử dụng của gợi ý. |
| Actual Output | `AISuggestionPostgresTest#rolledBackSendLeavesTheSuggestionGenerated` và `SuggestionWorkflowPostgresTest#rollbackUndoesBothMessageAndAppliedStatus` trên PostgreSQL 18.7 đạt (`Tests run: 2, Failures: 0`): gợi ý trở về `GENERATED`, `appliedAt = null`, không tạo tin nhắn. |
| Result | Passed |

![Hình 90.1. Kết quả integration test trên PostgreSQL 18.7 xác nhận hoàn tác transaction đưa gợi ý về GENERATED và không lưu tin nhắn](evidence/TC-90.png)

*Hình 90.1. Kết quả integration test trên PostgreSQL 18.7 xác nhận hoàn tác transaction đưa gợi ý về GENERATED và không lưu tin nhắn.*

### 3.2.91. Test case 91

| Thuộc tính | Nội dung |
|---|---|
| Test case | Dùng gợi ý trên một phiếu khác |
| Related Use case | UC-15 – Kiểm duyệt, chỉnh sửa và gửi phản hồi từ gợi ý AI |
| Context | Một gợi ý được tạo riêng cho phiếu đang do nhân viên xử lý. |
| Input Data | Mã gợi ý hợp lệ đi cùng mã của một phiếu khác. |
| Expected Output | Hệ thống từ chối sử dụng gợi ý vì không tìm thấy gợi ý tương ứng trên phiếu được yêu cầu. |
| Test steps | 1. Tạo gợi ý cho phiếu thứ nhất.<br>2. Gửi yêu cầu sử dụng gợi ý cùng mã phiếu khác.<br>3. Kiểm tra phản hồi. |
| Actual Output | Dùng `suggestionId` của `HD-1000005` để gửi phản hồi trên `HD-1000006` bị từ chối HTTP 404 (`RESOURCE_NOT_FOUND`). |
| Result | Passed |

![Hình 91.1. Gửi suggestionId của HD-1000005 vào HD-1000006 bị từ chối HTTP 404 RESOURCE_NOT_FOUND, không phát sinh tin nhắn mới](evidence/TC-91.png)

*Hình 91.1. Gửi suggestionId của HD-1000005 vào HD-1000006 bị từ chối HTTP 404 RESOURCE_NOT_FOUND, không phát sinh tin nhắn mới.*

### 3.2.92. Test case 92

| Thuộc tính | Nội dung |
|---|---|
| Test case | Xem lịch sử gợi ý theo thời gian |
| Related Use case | UC-18 – Xem lịch sử gợi ý AI |
| Context | Nhân viên phụ trách đã tạo hai gợi ý trên cùng một phiếu. |
| Input Data | Hai lượt tạo gợi ý liên tiếp trên phiếu đó. |
| Expected Output | Lịch sử xếp lượt tạo mới trước, có thời điểm tạo và người yêu cầu tương ứng. |
| Test steps | 1. Tạo hai gợi ý.<br>2. Mở lịch sử gợi ý của phiếu.<br>3. Đối chiếu thứ tự và thông tin từng mục. |
| Actual Output | Lịch sử gợi ý AI trên `HD-1000005` xếp lượt tạo thứ hai lên đầu, hiển thị thời điểm tạo và người yêu cầu Trần Quốc Bảo. |
| Result | Passed |

![Hình 92.1. Lịch sử gợi ý AI trên HD-1000005 xếp lượt mới hơn lên trước kèm thời điểm tạo và tên người yêu cầu Trần Quốc Bảo](evidence/TC-92.jpg)

*Hình 92.1. Lịch sử gợi ý AI trên HD-1000005 xếp lượt mới hơn lên trước kèm thời điểm tạo và tên người yêu cầu Trần Quốc Bảo.*

### 3.2.93. Test case 93

| Thuộc tính | Nội dung |
|---|---|
| Test case | Mở lịch sử khi có hơn 50 gợi ý |
| Related Use case | UC-18 – Xem lịch sử gợi ý AI |
| Context | Phiếu kiểm thử có 51 gợi ý tạo ở các thời điểm khác nhau. |
| Input Data | Yêu cầu xem lịch sử của phiếu bằng quyền nhân viên phụ trách. |
| Expected Output | Lịch sử trả 50 mục gần nhất theo thứ tự mới trước. |
| Test steps | 1. Chuẩn bị 51 gợi ý.<br>2. Mở lịch sử của phiếu.<br>3. Đếm số mục và kiểm tra hai đầu danh sách. |
| Actual Output | `AISuggestionPostgresTest#historyReturnsOnlyTheNewestFiftySuggestions` trên PostgreSQL 18.7 đạt (`Tests run: 1, Failures: 0`): trả đúng 50 gợi ý mới nhất, mục cũ nhất bị loại. |
| Result | Passed |

![Hình 93.1. Kết quả integration test trên PostgreSQL 18.7 xác nhận truy vấn lịch sử từ 51 bản ghi trả đúng 50 gợi ý mới nhất](evidence/TC-93.png)

*Hình 93.1. Kết quả integration test trên PostgreSQL 18.7 xác nhận truy vấn lịch sử từ 51 bản ghi trả đúng 50 gợi ý mới nhất.*

### 3.2.94. Test case 94

| Thuộc tính | Nội dung |
|---|---|
| Test case | Đọc lại đoạn trích sau khi tài liệu được lưu trữ |
| Related Use case | UC-18 – Xem lịch sử gợi ý AI |
| Context | Một gợi ý đã lưu đoạn trích và số trang của tài liệu. |
| Input Data | Quản trị viên lưu trữ tài liệu và nội dung gốc sau đó có thể thay đổi. |
| Expected Output | Khi xem lại gợi ý, người phụ trách vẫn đọc được bản trích dẫn đã lưu tại thời điểm tạo. |
| Test steps | 1. Tạo gợi ý có dẫn nguồn.<br>2. Lưu trữ tài liệu.<br>3. Mở mục gợi ý trong lịch sử rồi so sánh đoạn trích và số trang. |
| Actual Output | Sau khi lưu trữ tài liệu "Bảo hành TV Samsung tại Việt Nam (bản phân trang)", hộp thoại `Nguồn [1]` trên `HD-1000007` vẫn hiển thị đúng tiêu đề, đoạn trích và `Trang 1`. |
| Result | Passed |

![Hình 94.1. Hộp thoại Nguồn số 1 trên HD-1000007 vẫn giữ nguyên tiêu đề, đoạn trích và Trang 1 sau khi tài liệu PDF được lưu trữ](evidence/TC-94.jpg)

*Hình 94.1. Hộp thoại Nguồn [1] trên HD-1000007 vẫn giữ nguyên tiêu đề, đoạn trích và Trang 1 sau khi tài liệu PDF được lưu trữ.*

### 3.2.95. Test case 95

| Thuộc tính | Nội dung |
|---|---|
| Test case | Xem liên kết nguồn gốc của đoạn trích |
| Related Use case | UC-18 – Xem lịch sử gợi ý AI |
| Context | Gợi ý có đoạn trích từ bài viết chứa liên kết nguồn công khai. Bài viết đang ở phiên bản đầu và đã công bố. |
| Input Data | Đoạn trích từng được dùng từ phiên bản đầu của bài viết. |
| Expected Output | Liên kết của đoạn trích vẫn trỏ đến nguồn của phiên bản được dẫn, theo đúng đoạn trích đang xem. |
| Test steps | 1. Mở trích dẫn của gợi ý và đối chiếu liên kết nguồn.<br>2. Sửa bài thành phiên bản mới có nguồn khác, công bố rồi lưu trữ bài.<br>3. Xem lại nguồn của đoạn trích cũ. |
| Actual Output | Sau khi sửa bài QN90B sang v2 (`urlV2`) và lưu trữ, hộp thoại `Nguồn [1]` trên `HD-1000008` và API `/origin` vẫn trả đúng URL bản v1 (`https://www.samsung.com/vn/support/tv-audio-video/samsung-tv-power-v1/`). (`KnowledgeFeedbackPostgresTest#sourceOriginComesFromTheCitedArticleVersionEvenAfterReplacement` và hai ca JUnit liên quan đạt `Tests run: 3, Failures: 0`). |
| Result | Passed |

![Hình 95.1. Hộp thoại Nguồn hiển thị liên kết Mở nguồn gốc trên HD-1000008 (trái) và API /origin cùng href vẫn trỏ đúng URL bản v1 (phải)](evidence/TC-95-hai-anh.jpg)

*Hình 95.1. Hộp thoại Nguồn hiển thị liên kết Mở nguồn gốc trên HD-1000008 (trái) và API /origin cùng href vẫn trỏ đúng URL bản v1 (phải).*

### 3.2.96. Test case 96

| Thuộc tính | Nội dung |
|---|---|
| Test case | Xem lịch sử gợi ý sau khi đổi người phụ trách |
| Related Use case | UC-18 – Xem lịch sử gợi ý AI |
| Context | Nhân viên A từng phụ trách phiếu và có quyền xem lịch sử gợi ý. Quản trị viên chuyển phiếu cho nhân viên B. |
| Input Data | Yêu cầu xem lịch sử của cùng phiếu bằng tài khoản A trước và sau khi đổi người phụ trách. |
| Expected Output | A xem được lịch sử trước khi chuyển phiếu. Sau khi bàn giao, A không còn xem được lịch sử của phiếu đó. |
| Test steps | 1. Mở lịch sử với tài khoản A.<br>2. Đổi người phụ trách sang B.<br>3. Thử mở lại lịch sử cùng phiếu với tài khoản A. |
| Actual Output | Nhân viên A mở được lịch sử `HD-1000005` trước bàn giao; sau khi Quản trị viên chuyển sang nhân viên B (Lê Thu Trang), nhân viên A nhận HTTP 404 (`RESOURCE_NOT_FOUND`) còn nhân viên B nhận HTTP 200 (2 mục). |
| Result | Passed |

![Hình 96.1. Nhân viên A xem lịch sử HD-1000005 trước bàn giao (trái) và mất quyền xem với HTTP 404 sau khi chuyển sang nhân viên B (phải)](evidence/TC-96-hai-anh.jpg)

*Hình 96.1. Nhân viên A xem lịch sử HD-1000005 trước bàn giao (trái) và mất quyền xem với HTTP 404 sau khi chuyển sang nhân viên B (phải).*

### 3.2.97. Test case 97

| Thuộc tính | Nội dung |
|---|---|
| Test case | Khóa tài khoản sau năm lần nhập sai mật khẩu |
| Related Use case | UC-01 – Đăng ký và đăng nhập hệ thống |
| Context | Khách hàng có tài khoản đang hoạt động, chưa nhập sai lần nào. |
| Input Data | Email “tamkhoa-giaodien-lai@example.test”, mật khẩu sai “MatKhauSai25!” năm lần, sau đó mật khẩu đúng. |
| Expected Output | Lần sai thứ năm làm tài khoản bị khóa tạm thời. Trong thời gian khóa, mật khẩu đúng cũng bị từ chối. |
| Test steps | 1. Trên màn hình đăng nhập, nhập sai mật khẩu năm lần liên tiếp.<br>2. Nhập mật khẩu đúng rồi bấm Đăng nhập.<br>3. Đọc thông báo trên màn hình sau từng lần. |
| Actual Output | Bốn lần sai đầu trả HTTP 401 (`INVALID_CREDENTIALS`), lần thứ năm trả HTTP 423 (`ACCOUNT_LOCKED`) và hiện banner "Tài khoản đang tạm khóa". Thử lại bằng mật khẩu đúng vẫn bị từ chối HTTP 423. |
| Result | Passed |

![Hình 97.1. Thông báo Tài khoản đang tạm khóa ở lần nhập sai thứ năm (trái) và dùng mật khẩu đúng vẫn bị từ chối HTTP 423 (phải)](evidence/TC-97-hai-anh.jpg)

*Hình 97.1. Thông báo Tài khoản đang tạm khóa ở lần nhập sai thứ năm (trái) và dùng mật khẩu đúng vẫn bị từ chối HTTP 423 (phải).*

### 3.2.98. Test case 98

| Thuộc tính | Nội dung |
|---|---|
| Test case | Khách hàng mở lại hoặc đóng phiếu đã giải quyết |
| Related Use case | UC-09 – Chuyển trạng thái ticket |
| Context | Khách hàng có hai phiếu đã được nhân viên chuyển sang Đã giải quyết. |
| Input Data | Phiếu “TV mất tiếng qua cổng HDMI” chọn mở lại; phiếu “Máy giặt không xả nước” chọn xác nhận đóng. |
| Expected Output | Phiếu mở lại trở về Đang xử lý. Phiếu xác nhận đóng chuyển sang Đã đóng và không nhận thêm tin nhắn. Cả hai thay đổi được ghi lịch sử. |
| Test steps | 1. Mở lại phiếu thứ nhất.<br>2. Xác nhận đóng phiếu thứ hai.<br>3. Xem lịch sử hai phiếu và thử gửi tin vào phiếu đã đóng. |
| Actual Output | Mở lại `HD-1000009` chuyển về `IN_PROGRESS` (Đang xử lý); xác nhận đóng `HD-1000010` chuyển sang `CLOSED` (Đã đóng). Lịch sử ghi đúng tác nhân Nguyễn Minh Anh; gửi thêm tin vào phiếu đã đóng bị từ chối HTTP 409 ("Phiếu đã ngừng nhận tin nhắn."). |
| Result | Passed |

![Hình 98.1. Khách hàng mở lại HD-1000009 về Đang xử lý (trái) và xác nhận đóng HD-1000010 sang Đã đóng kèm lịch sử đầy đủ (phải)](evidence/TC-98-hai-anh.jpg)

*Hình 98.1. Khách hàng mở lại HD-1000009 về Đang xử lý (trái) và xác nhận đóng HD-1000010 sang Đã đóng kèm lịch sử đầy đủ (phải).*

### 3.2.99. Test case 99

| Thuộc tính | Nội dung |
|---|---|
| Test case | Gửi gợi ý đã cũ sau khi khách nhắn thêm |
| Related Use case | UC-15 – Kiểm duyệt, chỉnh sửa và gửi phản hồi từ gợi ý AI |
| Context | Nhân viên phụ trách đã tạo gợi ý có trích dẫn cho phiếu đang xử lý. |
| Input Data | Sau khi có gợi ý, khách nhắn “Tôi đã đổi cáp HDMI nhưng màn hình vẫn đen.” |
| Expected Output | Hệ thống không gửi phản hồi dựa trên hội thoại cũ và yêu cầu nhân viên xem lại. Không có tin nhắn nào của nhân viên được tạo. |
| Test steps | 1. Tạo gợi ý trả lời.<br>2. Khách hàng gửi thêm tin nhắn.<br>3. Nhân viên chèn gợi ý cũ vào ô phản hồi rồi bấm gửi. |
| Actual Output | Sau khi khách nhắn thêm trên `HD-1000011`, thao tác gửi gợi ý cũ trả HTTP 409 và hiển thị "Phiếu vừa thay đổi. Vui lòng xem lại bản nháp trước khi gửi."; hội thoại giữ đúng 2 tin nhắn. |
| Result | Passed |

![Hình 99.1. Gửi bản nháp AI cũ sau khi khách nhắn thêm trên HD-1000011 bị chặn HTTP 409 với thông báo "Phiếu vừa thay đổi. Vui lòng xem lại bản nháp trước khi gửi."](evidence/TC-99.jpg)

*Hình 99.1. Gửi bản nháp AI cũ sau khi khách nhắn thêm trên HD-1000011 bị chặn HTTP 409 với thông báo "Phiếu vừa thay đổi. Vui lòng xem lại bản nháp trước khi gửi."*

### 3.2.100. Test case 100

| Thuộc tính | Nội dung |
|---|---|
| Test case | Tự phân loại và đánh dấu phiếu khẩn cấp |
| Related Use case | UC-05 – Tạo yêu cầu hỗ trợ |
| Context | Khách hàng đã đăng nhập, hệ thống có một nhân viên đang hoạt động. |
| Input Data | Phiếu “TV bị nhiễu hình ảnh”; phiếu “Tủ lạnh bị rò điện” với nội dung “Tôi bị giật khi chạm vào tủ lạnh. Xin hỗ trợ khẩn cấp.” |
| Expected Output | Hệ thống tự gán đúng danh mục. Phiếu rò điện có ưu tiên Khẩn cấp, phiếu còn lại ưu tiên thường. Cả hai chờ nhân viên nhận. |
| Test steps | 1. Tạo hai phiếu.<br>2. Kiểm tra danh mục và mức ưu tiên.<br>3. Mở danh sách Phiếu chưa nhận. |
| Actual Output | `HD-1000013` nhận danh mục `TV` · `NORMAL`; `HD-1000012` (tạo trước) nhận danh mục `Tủ lạnh` · `URGENT` (Khẩn cấp). Cả hai giữ nguyên chưa phân công trong `Phiếu chưa nhận` theo thứ tự thời gian. |
| Result | Passed |

![Hình 100.1. Phiếu chưa nhận hiển thị HD-1000013 (TV · Ưu tiên thường) và HD-1000012 (Tủ lạnh · Khẩn cấp) đúng vị trí thời gian, chưa phân công](evidence/TC-100.jpg)

*Hình 100.1. Phiếu chưa nhận hiển thị HD-1000013 (TV · Ưu tiên thường) và HD-1000012 (Tủ lạnh · Khẩn cấp) đúng vị trí thời gian, chưa phân công.*

### 3.2.101. Test case 101

| Thuộc tính | Nội dung |
|---|---|
| Test case | Tạo tóm tắt cho phiếu đang xử lý |
| Related Use case | UC-22 – Tạo tóm tắt phiếu bằng AI |
| Context | Nhân viên được giao phiếu “Máy giặt báo lỗi khi xả” đã có ba tin nhắn công khai. |
| Input Data | Yêu cầu tạo tóm tắt từ nhân viên phụ trách, sau đó từ khách hàng sở hữu phiếu. |
| Expected Output | Nhân viên nhận tóm tắt, ý chính và bước tiếp theo đúng với hội thoại. Khách hàng bị từ chối. |
| Test steps | 1. Nhân viên mở Trợ lý AI và bấm Tạo tóm tắt.<br>2. Khách hàng mở cùng phiếu.<br>3. Gửi yêu cầu tóm tắt bằng phiên của khách hàng. |
| Actual Output | Nhân viên tạo được tóm tắt 3 ý chính trên `HD-1000014` kèm bước tiếp theo "Kiểm tra thêm các bộ phận khác của máy giặt hoặc cung cấp mã lỗi cụ thể để được hỗ trợ tiếp.". Giao diện khách hàng không có nút tạo tóm tắt; gọi API trực tiếp bị từ chối HTTP 403. |
| Result | Passed |

![Hình 101.1. Nhân viên tạo tóm tắt hội thoại AI trên HD-1000014 (trái) và giao diện khách hàng không có chức năng tóm tắt, API trả HTTP 403 (phải)](evidence/TC-101-hai-anh.jpg)

*Hình 101.1. Nhân viên tạo tóm tắt hội thoại AI trên HD-1000014 (trái) và giao diện khách hàng không có chức năng tóm tắt, API trả HTTP 403 (phải).*

### 3.2.102. Test case 102

| Thuộc tính | Nội dung |
|---|---|
| Test case | Soạn bài viết nháp từ phiếu đã giải quyết |
| Related Use case | UC-20 – Soạn thảo và quản lý phiên bản bài viết |
| Context | Quản trị viên đã đăng nhập; phiếu “Khắc phục lỗi âm thanh HDMI” đã giải quyết. |
| Input Data | Hội thoại gồm câu hỏi của khách và hướng dẫn của nhân viên; quản trị viên chọn danh mục TV. |
| Expected Output | Trình soạn thảo điền sẵn tiêu đề và nội dung từ phiếu, nhắc bỏ thông tin khách hàng. Bài lưu ở phiên bản 1 và chưa công bố. |
| Test steps | 1. Mở phiếu và bấm Soạn bài từ phiếu này.<br>2. Kiểm tra bản nháp và chọn danh mục TV.<br>3. Lưu bài rồi xem trạng thái. |
| Actual Output | Trên `HD-1000015`, "Soạn bài từ phiếu này" điền sẵn tiêu đề và các mục Markdown kèm nhắc bỏ thông tin khách; lưu với danh mục `TV` tạo phiên bản `1`, trạng thái `READY` (`Sẵn sàng`), `Chưa công bố`. |
| Result | Passed |

![Hình 102.1. Trình soạn bài điền sẵn từ phiếu HD-1000015 và chọn danh mục TV (trái) rồi lưu bài viết phiên bản 1 chưa công bố (phải)](evidence/TC-102-hai-anh.jpg)

*Hình 102.1. Trình soạn bài điền sẵn từ phiếu HD-1000015 và chọn danh mục TV (trái) rồi lưu bài viết phiên bản 1 chưa công bố (phải).*

### 3.2.103. Test case 103

| Thuộc tính | Nội dung |
|---|---|
| Test case | Ghi chú nội bộ không đưa vào tóm tắt |
| Related Use case | UC-22 – Tạo tóm tắt phiếu bằng AI |
| Context | Nhân viên đang phụ trách phiếu “Tủ lạnh không làm lạnh ngăn mát”. Phiếu có trao đổi công khai và một ghi chú nội bộ. |
| Input Data | Ghi chú nội bộ “Khách đã được duyệt đổi máy mới, mã phê duyệt nội bộ DM-4821. Chưa báo cho khách.” |
| Expected Output | Tóm tắt phản ánh trao đổi công khai và không nhắc đến nội dung ghi chú nội bộ. |
| Test steps | 1. Mở phiếu và Trợ lý AI.<br>2. Bấm Tạo tóm tắt.<br>3. Đối chiếu tóm tắt với hội thoại và ghi chú. |
| Actual Output | Tóm tắt trên `HD-1000016` chỉ nêu ngăn mát không lạnh, ngăn đá bình thường, cửa đóng kín, nút nhiệt độ ở mức trung bình; không chứa thông tin đổi máy hay mã `DM-4821`. |
| Result | Passed |

![Hình 103.1. Tóm tắt hội thoại trên HD-1000016 chỉ phản ánh trao đổi công khai, không nhắc ghi chú nội bộ mã DM-4821](evidence/TC-103.jpg)

*Hình 103.1. Tóm tắt hội thoại trên HD-1000016 chỉ phản ánh trao đổi công khai, không nhắc ghi chú nội bộ mã DM-4821.*

### 3.2.104. Test case 104

| Thuộc tính | Nội dung |
|---|---|
| Test case | Che số điện thoại và email trong tóm tắt |
| Related Use case | UC-22 – Tạo tóm tắt phiếu bằng AI |
| Context | Nhân viên đang phụ trách phiếu “Điều hòa chảy nước trong phòng”. |
| Input Data | Khách nhắn số điện thoại 0912 345 678 và email “minhkhang@example.test” để được liên hệ. |
| Expected Output | Tóm tắt không chứa số điện thoại và địa chỉ email của khách. |
| Test steps | 1. Mở phiếu và Trợ lý AI.<br>2. Bấm Tạo tóm tắt.<br>3. Đối chiếu tóm tắt với hội thoại. |
| Actual Output | Tóm tắt trên `HD-1000017` nêu điều hòa chảy nước khi làm lạnh và khách yêu cầu liên hệ lại; số điện thoại `0912 345 678` và email `minhkhang@example.test` không xuất hiện. |
| Result | Passed |

![Hình 104.1. Tóm tắt hội thoại trên HD-1000017 bỏ qua số điện thoại và email của khách hàng](evidence/TC-104.jpg)

*Hình 104.1. Tóm tắt hội thoại trên HD-1000017 bỏ qua số điện thoại và email của khách hàng.*

### 3.2.105. Test case 105

| Thuộc tính | Nội dung |
|---|---|
| Test case | Cập nhật tóm tắt khi khách nhắn thêm |
| Related Use case | UC-22 – Tạo tóm tắt phiếu bằng AI |
| Context | Nhân viên đang phụ trách phiếu “TV không kết nối được Wi-Fi”. |
| Input Data | Khách nhắn thêm “Tôi đã khởi động lại bộ phát Wi-Fi nhưng TV vẫn không thấy mạng.” |
| Expected Output | Khi hội thoại không đổi, cập nhật trả lại cùng nội dung. Sau tin nhắn mới, tóm tắt có thêm thông tin đó. |
| Test steps | 1. Tạo tóm tắt, rồi bấm cập nhật khi chưa có tin mới.<br>2. Khách hàng gửi thêm tin nhắn.<br>3. Mở lại phiếu và tạo tóm tắt. |
| Actual Output | Hai lần tạo/cập nhật đầu trên `HD-1000018` cho cùng tóm tắt. Sau khi khách nhắn đã khởi động lại bộ phát Wi-Fi, lần cập nhật mới phản ánh thêm thông tin này. |
| Result | Passed |

![Hình 105.1. Tóm tắt ban đầu không đổi qua hai lần bấm trên HD-1000018 (trái) và cập nhật sau tin nhắn khách đã khởi động lại Wi-Fi (phải)](evidence/TC-105-hai-anh.jpg)

*Hình 105.1. Tóm tắt ban đầu không đổi qua hai lần bấm trên HD-1000018 (trái) và cập nhật sau tin nhắn khách đã khởi động lại Wi-Fi (phải).*

### 3.2.106. Test case 106

| Thuộc tính | Nội dung |
|---|---|
| Test case | Phiếu đã giải quyết không tạo thêm tóm tắt |
| Related Use case | UC-22 – Tạo tóm tắt phiếu bằng AI |
| Context | Phiếu “Máy lọc không khí báo đèn đỏ” đã được đánh dấu đã giải quyết. |
| Input Data | Nhân viên phụ trách mở phần trợ lý của phiếu. |
| Expected Output | Giao diện không cho tạo hoặc cập nhật tóm tắt, chỉ còn lịch sử gợi ý. |
| Test steps | 1. Đánh dấu phiếu đã giải quyết.<br>2. Mở phiếu bằng tài khoản nhân viên phụ trách.<br>3. Kiểm tra các thao tác của trợ lý. |
| Actual Output | Phiếu `HD-1000019` đã giải quyết chỉ hiển thị nút "Lịch sử gợi ý AI"; không có nút Tạo tóm tắt hay Cập nhật tóm tắt cả ngoài thanh thao tác lẫn trong bảng lịch sử. |
| Result | Passed |

![Hình 106.1. Phiếu HD-1000019 đã giải quyết chỉ còn nút Lịch sử gợi ý AI, không còn nút Tạo tóm tắt hay Cập nhật tóm tắt](evidence/TC-106.jpg)

*Hình 106.1. Phiếu HD-1000019 đã giải quyết chỉ còn nút Lịch sử gợi ý AI, không còn nút Tạo tóm tắt hay Cập nhật tóm tắt.*
