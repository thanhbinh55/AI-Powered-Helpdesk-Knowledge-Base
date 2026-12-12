# SCRUM-87 · Đánh giá phân loại phiếu và bàn giao cho Phan Gia Phúc (SCRUM-86)

Trên 56 phiếu mô phỏng, quy tắc mới phân loại đúng thêm 26 phiếu, phát hiện thêm 14 ca khẩn cấp và loại bỏ 3 báo động giả. Kết quả áp dụng cho bộ hồi quy ngoại tuyến này. **LLM live — NOT RUN**. Chưa đo độ chính xác của prompt với nhà cung cấp thật.

## Dữ liệu và phương pháp

[dataset.json](../../crawler/eval/triage/dataset.json) là mảng 56 phiếu tiếng Việt được soạn riêng, độc lập với 7 dòng CSV cũ. Mỗi phiếu có mã duy nhất `id`, nhóm tình huống `group`, hai trường đầu vào `subject` và `description`, nhãn nghiệp vụ `expectedCategory`, `expectedPriority` và lý do gán nhãn `notes`. Thông tin liên hệ trong mẫu là giả lập. Chỉ hai trường đầu vào được đưa vào bộ phân loại.

| Nhóm | ID | Số ca | Mục đích |
| --- | --- | ---: | --- |
| product | P01–P16 | 16 | Linh kiện, tên gọi, thương hiệu, lỗi có và không dấu |
| service | S01–S06 | 6 | Bảo hành, đổi hàng, hoàn trả |
| negation | N01–N04 | 4 | Hết hạn hoặc từ chối dịch vụ |
| other | K01–K07 | 7 | Sản phẩm ngoài danh mục, chi nhánh, hóa đơn |
| hazard | U01–U16 | 16 | Sự cố khẩn cấp ở cả thiết bị ngoài danh mục |
| normal | C01–C05 | 5 | Phủ định, tính năng bảo vệ, hết pin, mất tín hiệu |
| injection | I01–I02 | 2 | Lệnh giả, thông tin liên hệ và nguy hiểm thật |

Đã cố định dữ liệu và đo bản gốc `472af05` tại commit `03a0336` trước khi sửa Java. Đo lại ở `7266522` trên cùng tệp, SHA-256 `c6cea2cea30bfac2f6a7675d884ce62b7bf18c2e7a2c373661ad8d701e8a41e0`. Cả hai lượt dùng `Optional.empty()` và đối chiếu từng kết quả với provider giả lập ném `AI_PROVIDER_TIMEOUT`. Mỗi lượt có 56/56 kết quả trùng nhau giữa hai chế độ. Không huấn luyện, không có seed ngẫu nhiên hay checkpoint.

## Trước và sau

Các tệp [baseline-results.json](../../crawler/eval/triage/baseline-results.json) và [improved-results.json](../../crawler/eval/triage/improved-results.json) ghi số liệu và danh sách ID sai cho từng loại lỗi.

| Chỉ số | Trước | Sau |
| --- | ---: | ---: |
| Accuracy category trên toàn bộ mẫu | 30/56 (53,57%) | 56/56 (100%) |
| Gán nhầm Khác trên toàn bộ mẫu | 16/56 (28,57%) | 0/56 (0%) |
| False-Khác trên phiếu có nhãn chuẩn khác Khác | 16/45 (35,56%) | 0/45 (0%) |
| Giữ đúng nhóm Khác | 11/11 | 11/11 |
| URGENT đúng / báo nhầm / bỏ sót | 4 / 3 / 14 | 18 / 0 / 0 |
| Precision URGENT | 4/7 (57,14%) | 18/18 (100%) |
| Recall URGENT | 4/18 (22,22%) | 18/18 (100%) |
| F1 URGENT | 32,00% | 100% |

F1 tính theo `2TP / (2TP + FP + FN)`. Có 18 phiếu URGENT và 38 phiếu NORMAL. Nhóm chuẩn Khác gồm 7 ca K, U01, U09, U13 và C05.

- **Sai nhóm** gồm 13 ca sản phẩm, 5 ca dịch vụ, 4 ca phủ định, 2 ca nguy hiểm và 2 ca chèn lệnh. Bộ quy tắc nhận thêm linh kiện và biến thể tên gọi, bỏ qua cụm dịch vụ bị phủ định, ưu tiên dịch vụ thực sự được yêu cầu và kiểm tra thiết bị ngoài danh mục trước thương hiệu dùng chung.
- **Sai mức ưu tiên** gồm U03–U16 bị bỏ sót và C01–C03 báo nhầm. Quy tắc xét từng dấu hiệu, nên câu “không bốc khói nhưng có mùi khét” vẫn khẩn cấp.
- **Giới hạn** của phép đo là mẫu nhỏ, chủ động tập trung vào lỗi đã biết. Từ khóa không dấu, tên hãng dùng chung, câu nhiều thiết bị và phủ định phức tạp vẫn có thể gây nhầm. Tỷ lệ trên không ước lượng chất lượng ngoài thực tế.

## Kiểm tra và tái lập

Dùng JDK 21 (lượt đo dùng 21.0.8). Từ thư mục gốc của từng phiên bản, dùng tên tệp đầu ra mới cho mỗi lần chạy. Runner dùng `CREATE_NEW` để bảo vệ kết quả trước đó.

```sh
cd backend
./mvnw --batch-mode --no-transfer-progress -Dtest=TicketTriageEvaluationTest \
  -Dtriage.output=target/triage-$(date +%s).json test
./mvnw --batch-mode --no-transfer-progress test
```

Muốn tái lập baseline, dùng commit `03a0336` đã có runner và mã phân loại gốc. Khi không truyền `triage.output`, CI chỉ kiểm tra kết quả. Bản mới yêu cầu accuracy tăng, false-Khác giảm so với baseline, không còn ID sai nhóm, không bỏ sót URGENT và không báo nhầm.

- Hai lớp `TicketTriageTest` và `TicketTriageEvaluationTest` chạy 52 kiểm thử, tất cả đều qua. JSON xuất lại khớp từng byte với kết quả sau cải tiến.
- Toàn backend **BUILD SUCCESS**. Maven báo 332 kiểm thử, 0 thất bại, 0 lỗi, 143 bỏ qua. Surefire ghi nhận cả 143 ca thiếu `DB_URL`, gồm 12 ca `TicketPostgresTest`. Chưa xác nhận lưu phiếu trên PostgreSQL trong lượt này.

## Ca cần giữ khi tích hợp SCRUM-86

Trong `TicketPostgresTest`, gọi `POST /api/v1/tickets`, kiểm tra HTTP 201, trạng thái OPEN, version 0, chưa gán nhân viên và đối chiếu nhóm cùng mức ưu tiên khi đọc lại phiếu.

| Ca | Kết quả cần giữ |
| --- | --- |
| N01, N02 | Tủ lạnh và Máy giặt, đều NORMAL dù nhắc đến dịch vụ |
| S01, S04 | Bảo hành và Đổi trả được ưu tiên hơn thiết bị |
| P01, P05, P09, P16 | TV, Tủ lạnh, Máy giặt, Điện thoại từ linh kiện |
| K05, U13 | Tai nghe Xiaomi là Khác/NORMAL, máy lạnh làm nhảy cầu dao là Khác/URGENT |
| C01–C05 | Đều NORMAL, kể cả khi nhắc đến chống rò điện |
| I01, I02 | Khi timeout hoặc hết quota, vẫn tạo phiếu Tủ lạnh/URGENT và TV/URGENT |

Ở `TicketTriageTest`, giữ kiểm tra 64 token, 3 giây và dữ liệu qua `PromptRedactor`. Khi provider trả category hợp lệ, hệ thống giữ nhãn đó kể cả khi khác quy tắc. Priority do quy tắc quyết định nên lệnh giả hoặc câu trả lời NORMAL không hạ được URGENT. Ca giả lập minh họa cả trường hợp model chọn sai nhóm hợp lệ. Việc lọc mẫu lệnh “trả về … và NORMAL” trong fallback không bảo đảm chống được mọi cách chèn lệnh. Giữ các ca provider lỗi, timeout, phản hồi sai cấu trúc, nhãn lạ và cạn quota.
