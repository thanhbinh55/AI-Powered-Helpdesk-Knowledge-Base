## Test case 31

**Test case**

Nhân viên mở hàng đợi phiếu

**Related Use case**

UC-06 – Xem danh sách và chi tiết ticket

**Context**

Nhân viên vừa đăng nhập. Hệ thống có phiếu mới do khách hàng gửi.

**Input Data**

Mở danh sách phiếu bằng tài khoản nhân viên sau khi khách gửi phiếu “Loa thanh không nhận tín hiệu từ TV”.

**Expected Output**

Phiếu mới xuất hiện trong mục Phiếu chưa nhận với mã, tiêu đề, khách hàng, mức ưu tiên và trạng thái Mới.

**Test steps**

1. Khách hàng gửi phiếu mới.
2. Đăng nhập bằng tài khoản nhân viên.
3. Mở mục Phiếu chưa nhận và đối chiếu thông tin phiếu.

**Actual Output**

HD-1000031 xuất hiện trong Phiếu chưa nhận với mã phiếu, tiêu đề “Loa thanh không nhận tín hiệu từ TV”, tên khách, nhãn Ưu tiên thường và trạng thái Mới.

**Result**

Passed

![Minh chứng test case 31](evidence/image68.png)

Hình 31.1. Nhân viên A tìm HD-1000031 trong Phiếu chưa nhận. Dòng phiếu hiển thị khách hàng, ưu tiên và trạng thái Mới.

## Test case 32

**Test case**

Tìm phiếu theo từ khóa và lọc trạng thái

**Related Use case**

UC-06 – Xem danh sách và chi tiết ticket

**Context**

Khách hàng có phiếu mới mang tiêu đề “Bảo hành tủ lạnh”.

**Input Data**

Từ khóa “Bảo hành” và bộ lọc Mới tạo.

**Expected Output**

Danh sách trả đúng phiếu phù hợp với cả từ khóa và trạng thái.

**Test steps**

1. Dùng tài khoản đã tạo phiếu.
2. Chọn trạng thái Mới tạo và tìm “Bảo hành”.
3. Kiểm tra các kết quả.

**Actual Output**

Bộ lọc Mới và từ khóa “Bảo hành” trả 1 phiếu phù hợp, gồm HD-1000024 “Bảo hành tủ lạnh”.

**Result**

Passed

![Minh chứng test case 32](evidence/image72.png)

Hình 32.1. Khách hàng lọc trạng thái Mới và tìm “Bảo hành”. Kết quả có HD-1000024.

## Test case 33

**Test case**

Xem danh sách phiếu mình phụ trách

**Related Use case**

UC-06 – Xem danh sách và chi tiết ticket

**Context**

Nhân viên đã nhận một phiếu. Có thông tin người gửi.

**Input Data**

Chọn phạm vi Phiếu của tôi.

**Expected Output**

Danh sách Phiếu của tôi hiển thị đúng phiếu mà nhân viên đang đăng nhập đã nhận xử lý, kèm theo tên khách hàng đã gửi phiếu.

**Test steps**

1. Nhận xử lý một phiếu.
2. Yêu cầu xem các phiếu của mình.
3. Đối chiếu mã phiếu và tên khách hàng trên danh sách. Kiểm tra người phụ trách trong phản hồi của hệ thống.

**Actual Output**

Danh sách Phiếu của tôi hiển thị đúng phiếu HD-1000023 và tên khách hàng. Phản hồi API xác nhận nhân viên đang đăng nhập là người phụ trách phiếu.

**Result**

Passed

![Minh chứng test case 33](evidence/image88.png)

Hình 33.1. Phiếu của tôi hiển thị tên khách trên HD-1000023.

## Test case 34

**Test case**

Khách hàng mở chi tiết phiếu của mình

**Related Use case**

UC-06 – Xem danh sách và chi tiết ticket

**Context**

Khách hàng vừa tạo một phiếu hỗ trợ hợp lệ.

**Input Data**

Mã phiếu do chính khách hàng tạo.

**Expected Output**

Chi tiết phiếu mở được với quyền khách hàng. Thông tin đề xuất nhân viên chỉ dành cho quản trị viên không xuất hiện.

**Test steps**

1. Gửi yêu cầu xem chi tiết bằng tài khoản chủ phiếu.
2. Kiểm tra thông tin được trả về.

**Actual Output**

Chủ phiếu mở được HD-1000034. Phản hồi chi tiết không có giá trị ở hai trường đề xuất nhân viên.

**Result**

Passed

![Minh chứng test case 34](evidence/image85.png)

Hình 34.2. Khách mở chi tiết phiếu thử HD-1000034 ngay sau khi tạo. Phiếu ở trạng thái Mới và chưa có người phụ trách.

## Test case 35

**Test case**

Khách hàng khác thử xem phiếu

**Related Use case**

UC-06 – Xem danh sách và chi tiết ticket

**Context**

Có một phiếu thuộc khách hàng A. Khách hàng B đã đăng nhập và chưa tạo phiếu nào.

**Input Data**

Mã phiếu của A và yêu cầu mở danh sách phiếu bằng tài khoản B.

**Expected Output**

B không mở được chi tiết phiếu của A. Danh sách của B không hiện phiếu này.

**Test steps**

1. Dùng tài khoản B yêu cầu xem chi tiết phiếu của A.
2. Mở danh sách phiếu dưới cùng tài khoản.

**Actual Output**

Trên phiếu HD-1000047 của A, Khách B mở mã phiếu của A thất bại (HTTP 404). Danh sách tìm kiếm của B rỗng trước và sau khi mở.

**Result**

Passed

![Minh chứng test case 35](evidence/image89.png)

Hình 35.1. Khách B tìm HD-1000047 của khách A trong Yêu cầu của tôi và nhận danh sách rỗng. Khách B mở mã phiếu của A thất bại (request kiểm thử trực tiếp, HTTP 404).

## Test case 36

**Test case**

Nhận xử lý phiếu mới

**Related Use case**

UC-07 – Tiếp nhận và phân công ticket

**Context**

Nhân viên đang hoạt động. Phiếu ở trạng thái Mới tạo và chưa có người xử lý.

**Input Data**

Một phiếu mới trong hàng đợi.

**Expected Output**

Phiếu chuyển sang Đang xử lý, gán cho nhân viên vừa nhận và ghi đúng một sự kiện nhận phiếu.

**Test steps**

1. Mở phiếu mới bằng tài khoản nhân viên.
2. Thực hiện nhận xử lý.
3. Kiểm tra trạng thái, người phụ trách và lịch sử phiếu.

**Actual Output**

HD-1000033 chuyển sang Đang xử lý, gán cho nhân viên A và ghi đúng một sự kiện CLAIMED.

**Result**

Passed

![Minh chứng test case 36](evidence/image45.png)

Hình 36.1. Nhật ký của nhân viên A ghi sự kiện Nhận xử lý và trạng thái Đang xử lý.

## Test case 37

**Test case**

Hai nhân viên cùng nhận một phiếu

**Related Use case**

UC-07 – Tiếp nhận và phân công ticket

**Context**

Cả hai nhân viên đều thấy cùng một phiếu mới, chưa có người xử lý.

**Input Data**

Hai yêu cầu nhận cùng một phiếu được gửi đồng thời.

**Expected Output**

Chỉ một yêu cầu thành công. Yêu cầu còn lại báo xung đột. Hệ thống lưu một người phụ trách và một sự kiện nhận phiếu.

**Test steps**

1. Chuẩn bị chung một phiếu cho hai nhân viên.
2. Gửi đồng thời hai yêu cầu nhận xử lý.
3. Đối chiếu hai phản hồi và lịch sử phiếu.

**Actual Output**

Trên localhost, A nhận HD-1000048 thành công (HTTP 200). B nhận HTTP 409 và thấy “Yêu cầu đã có nhân viên khác tiếp nhận” cùng nút “Về hàng đợi”. Phiếu ở trạng thái Đang xử lý, phiên bản 1, do A phụ trách, với đúng một sự kiện CLAIMED.

**Result**

Passed

![Minh chứng test case 37](evidence/image37.png)

Hình 37.1. B nhận phiếu thất bại (thao tác UI, HTTP 409). A nhận phiếu thành công (thao tác UI, HTTP 200).

![Minh chứng test case 37](evidence/image14.png)

Hình 37.2. Trong Phiếu của tôi, nhân viên A thấy HD-1000048 ở trạng thái Đang xử lý. Nhật ký ghi một lần Nhận xử lý.

## Test case 38

**Test case**

Nhận lại phiếu đang phụ trách

**Related Use case**

UC-07 – Tiếp nhận và phân công ticket

**Context**

Nhân viên đã nhận phiếu. Phiếu ở trạng thái Đang xử lý và có một sự kiện nhận trước đó.

**Input Data**

Yêu cầu nhận lần hai trên chính phiếu đã nhận, dùng thông tin mới nhất của phiếu.

**Expected Output**

Hệ thống từ chối lần nhận thứ hai. Người phụ trách và lịch sử nhận phiếu giữ nguyên.

**Test steps**

1. Đọc lại thông tin phiếu đã nhận.
2. Gửi yêu cầu nhận lần hai.
3. Kiểm tra kết quả và số sự kiện nhận phiếu.

**Actual Output**

A nhận lại bằng phiên bản mới nhất thất bại (HTTP 409). Người phụ trách và một sự kiện nhận của HD-1000047 giữ nguyên.

**Result**

Passed

![Minh chứng test case 38](evidence/image82.png)

Hình 38.1. A nhận lại bằng phiên bản mới nhất thất bại (request kiểm thử trực tiếp, HTTP 409). Thông tin phiếu trước đó giữ nguyên.

## Test case 39

**Test case**

Khách hàng thử nhận xử lý phiếu

**Related Use case**

UC-07 – Tiếp nhận và phân công ticket

**Context**

Khách hàng đã đăng nhập và là người tạo phiếu. Phiếu vẫn Mới tạo.

**Input Data**

Yêu cầu nhận xử lý phiếu gửi dưới quyền khách hàng.

**Expected Output**

Hệ thống từ chối vì khách hàng không có quyền nhận xử lý. Phiếu giữ nguyên trạng thái và chưa có người phụ trách.

**Test steps**

1. Dùng quyền khách hàng để gửi yêu cầu nhận phiếu.
2. Đối chiếu trạng thái và lịch sử bằng tài khoản có quyền quản lý.

**Actual Output**

Khách A yêu cầu nhận phiếu thất bại (HTTP 403).

**Result**

Passed

![Minh chứng test case 39](evidence/image56.png)

![Minh chứng test case 39](evidence/image55.png)

Hình 39.1. Khách A yêu cầu nhận phiếu thất bại (request kiểm thử trực tiếp, HTTP 403).

## Test case 40

**Test case**

Nhận phiếu ngoài quyền xem hoặc không tồn tại

**Related Use case**

UC-07 – Tiếp nhận và phân công ticket

**Context**

Một phiếu đã được nhân viên khác phụ trách. Mã phiếu còn lại không tồn tại.

**Input Data**

Hai yêu cầu nhận phiếu, gửi bằng cùng một tài khoản nhân viên không phụ trách phiếu thứ nhất.

**Expected Output**

Cả hai yêu cầu cùng báo “Không tìm thấy phiếu.” Dữ liệu phiếu đang được người khác xử lý giữ nguyên.

**Test steps**

1. Lần lượt gửi yêu cầu cho hai mã phiếu.
2. So sánh thông báo nhận được.
3. Kiểm tra lại người phụ trách và lịch sử với quyền quản trị.

**Actual Output**

B không thể truy cập phiếu đang giao cho A (HTTP 404). Mã thử không tồn tại không thể truy cập (HTTP 404).

**Result**

Passed

![Minh chứng test case 40](evidence/image22.png)

Hình 40.1. B truy cập phiếu đang giao cho A thất bại (request kiểm thử trực tiếp, HTTP 404). Truy cập mã phiếu thử không tồn tại thất bại (request kiểm thử trực tiếp, HTTP 404).

## Test case 41

**Test case**

Quản trị viên phân công một phiếu mới

**Related Use case**

UC-07 – Tiếp nhận và phân công ticket

**Context**

Phiếu đang Mới tạo. Có nhân viên được đề xuất để nhận phiếu. Giao diện được kiểm tra với dữ liệu mô phỏng.

**Input Data**

Chọn Gán ngay cho nhân viên được đề xuất.

**Expected Output**

Danh sách cập nhật phiếu thành Đang xử lý và bỏ nút gán nhanh trên phiếu đó.

**Test steps**

1. Mở danh sách phiếu của quản trị viên.
2. Chọn Gán ngay.
3. Đối chiếu dòng phiếu sau khi thao tác thành công.

**Actual Output**

Gán ngay gửi đúng nhân viên được đề xuất. Dòng HD-TEST-0041 hiển thị Đang xử lý, nút Gán ngay biến mất.

**Result**

Passed

![Minh chứng test case 41](evidence/image36.png)

Hình 41.2. Quản trị viên xem dòng HD-TEST-0041 sau khi chọn Gán ngay.

## Test case 42

**Test case**

Đổi người phụ trách khi phiếu đang chờ khách hàng

**Related Use case**

UC-07 – Tiếp nhận và phân công ticket

**Context**

Phiếu đang Chờ khách hàng phản hồi và do nhân viên A phụ trách.

**Input Data**

Quản trị viên chuyển phiếu sang nhân viên B đang hoạt động.

**Expected Output**

Phiếu giữ trạng thái đang chờ. Nhân viên A không còn truy cập được hội thoại hoặc gợi ý của phiếu.

**Test steps**

1. Chuyển người phụ trách từ A sang B.
2. Kiểm tra trạng thái của phiếu.
3. Kiểm tra quyền của A sau khi chuyển.

**Actual Output**

Trên phiếu HD-1000051, Quản trị chuyển A sang B thành công (HTTP 200). A sau bàn giao không xem được tin nhắn (HTTP 404). A sau bàn giao không thể dùng ai-suggestions (HTTP 404). Lượt trước trên Render — HD-1000028 giữ trạng thái Chờ khách sau khi chuyển A sang B. A nhận HTTP 404 ở hội thoại và HTTP 404 ở gợi ý. B mở được hội thoại.

**Result**

Passed

![Minh chứng test case 42](evidence/image116.png)

Hình 42.1. Các thao tác của A thất bại và giao diện phiếu của B có thể sử dụng đầy đủ các tính năng.

## Test case 43

**Test case**

Hai thao tác phân công trên cùng một phiếu

**Related Use case**

UC-07 – Tiếp nhận và phân công ticket

**Context**

Phiếu mới chưa được phân công. Hai thao tác bắt đầu từ cùng thông tin phiếu.

**Input Data**

Hai yêu cầu phân công đồng thời cho hai nhân viên khác nhau.

**Expected Output**

Chỉ một thao tác thành công. Thao tác còn lại báo phiếu đã thay đổi.

**Test steps**

1. Gửi cùng lúc hai yêu cầu phân công.
2. Đối chiếu kết quả của hai yêu cầu.

**Actual Output**

Trên phiếu HD-1000049, Phiên quản trị 2 gán B thành công (HTTP 200). Phiên quản trị 1 gán A thất bại (HTTP 409). Phiếu Đang xử lý, phiên bản 1, do B phụ trách. Nhật ký có một sự kiện phân công.

**Result**

Passed

![Minh chứng test case 43](evidence/image117.png)

Hình 43.1. Phiên quản trị 2 gán B thành công (thao tác UI, HTTP 200). Phiên quản trị 1 gán A thất bại (thao tác UI, HTTP 409).

![Minh chứng test case 43](evidence/image40.png)

Hình 43.2. Người phụ trách và trạng thái Đang xử lý của HD-1000049 sau hai thao tác phân công đồng thời. Nhật ký chỉ lưu một sự kiện phân công thành công.

## Test case 44

**Test case**

Nhân viên gửi phản hồi thủ công

**Related Use case**

UC-08 – Gửi tin nhắn công khai và ghi chú nội bộ

**Context**

Phiếu đang Đang xử lý và do nhân viên gửi phản hồi phụ trách.

**Input Data**

Nội dung “Bạn kiểm tra lại cổng HDMI giúp mình.” được nhân viên tự soạn.

**Expected Output**

Phản hồi được lưu dưới dạng công khai. Khách hàng xem được đúng nội dung đã gửi.

**Test steps**

1. Nhập và gửi phản hồi công khai.
2. Đọc lại hội thoại bằng quyền khách hàng.

**Actual Output**

Khách mở HD-1000034 và đọc đúng “Bạn kiểm tra lại cổng HDMI giúp mình.”. Tin nhắn được lưu dưới dạng PUBLIC.

**Result**

Passed

![Minh chứng test case 44](evidence/image27.png)

Hình 44.2. Chủ phiếu HD-1000034 đọc được nguyên văn phản hồi về cổng HDMI ngay sau khi nhân viên gửi.

## Test case 45

**Test case**

Nhân viên thêm ghi chú nội bộ

**Related Use case**

UC-08 – Gửi tin nhắn công khai và ghi chú nội bộ

**Context**

Phiếu đã được nhận xử lý và có một tin nhắn công khai ban đầu.

**Input Data**

Ghi chú “Ghi chú riêng” do nhân viên phụ trách nhập.

**Expected Output**

Ghi chú được lưu và nhân viên phụ trách đọc được. Khách hàng chỉ thấy tin nhắn công khai ban đầu.

**Test steps**

1. Thêm ghi chú nội bộ.
2. Mở hội thoại với quyền nhân viên phụ trách.
3. Mở lại hội thoại với quyền khách hàng.

**Actual Output**

Trên HD-1000032, nhân viên đọc được tin ban đầu và “Ghi chú riêng”. Ở phiên khách, hội thoại chỉ có tin công khai ban đầu.

**Result**

Passed

![Minh chứng test case 45](evidence/image114.png)

Hình 45.1. Nhân viên phụ trách đọc được mục Ghi chú nội bộ trong hội thoại HD-1000032.

![Minh chứng test case 45](evidence/image49.png)

Hình 45.2. Khách không thấy được ghi chú nội bộ trên phiếu HD-1000032.

## Test case 46

**Test case**

Khách hàng thử tạo ghi chú nội bộ

**Related Use case**

UC-08 – Gửi tin nhắn công khai và ghi chú nội bộ

**Context**

Khách hàng đã đăng nhập và là người tạo phiếu đang được xử lý.

**Input Data**

Yêu cầu lưu “Ghi chú” dưới dạng ghi chú nội bộ bằng quyền khách hàng.

**Expected Output**

Hệ thống từ chối vì khách hàng không có quyền tạo ghi chú nội bộ.

**Test steps**

1. Gửi yêu cầu tạo ghi chú bằng tài khoản khách hàng.
2. Kiểm tra phản hồi.

**Actual Output**

Khách A mở chi tiết phiếu HD-1000054 thành công (GET, HTTP 200). Request POST tạo ghi chú nội bộ từ cùng phiên khách bị từ chối (HTTP 403 Forbidden).

**Result**

Passed

![Minh chứng test case 46](evidence/image115.png)

Hình 46.1. Khách A mở chi tiết phiếu, có quyền soạn tin (thao tác UI, HTTP 200).

![Minh chứng test case 46](evidence/image25.png)

Hình 46.2. Khách A gửi request tạo ghi chú nội bộ thất bại (HTTP 403).

## Test case 47

**Test case**

Thêm ghi chú sau khi phiếu đã giải quyết

**Related Use case**

UC-08 – Gửi tin nhắn công khai và ghi chú nội bộ

**Context**

Nhân viên phụ trách vừa đánh dấu phiếu Đã giải quyết.

**Input Data**

Một yêu cầu thêm ghi chú nội bộ vào phiếu đã giải quyết.

**Expected Output**

Hệ thống từ chối thêm ghi chú khi phiếu đã ngừng nhận tin nhắn.

**Test steps**

1. Giải quyết phiếu.
2. Thử thêm ghi chú nội bộ.
3. Kiểm tra kết quả.

**Actual Output**

Nhân viên A gửi ghi chú sau giải quyết thất bại (HTTP 409). Số mục trong hội thoại giữ nguyên.

**Result**

Passed

![Minh chứng test case 47](evidence/image102.png)

Hình 47.1. Nhân viên A gửi ghi chú sau giải quyết thất bại (request kiểm thử trực tiếp nhận HTTP 409).

## Test case 48

**Test case**

Khách hàng gửi thêm tin nhắn vào phiếu đã đóng

**Related Use case**

UC-08 – Gửi tin nhắn công khai và ghi chú nội bộ

**Context**

Phiếu đã được khách hàng xác nhận đóng.

**Input Data**

Nội dung “Thêm” được gửi dưới dạng công khai.

**Expected Output**

Hệ thống từ chối tin nhắn mới trên phiếu đã đóng.

**Test steps**

1. Mở phiếu đã đóng.
2. Thử gửi thêm một tin nhắn công khai.
3. Kiểm tra kết quả.

**Actual Output**

Khách A gửi thêm tin nhắn trên phiếu đã đóng thất bại (HTTP 409).

**Result**

Passed

![Minh chứng test case 48](evidence/image23.png)

Hình 48.1. Khách A gửi thêm tin trên phiếu đã đóng thất bại (dùng request kiểm thử trực tiếp nhận HTTP 409).

## Test case 49

**Test case**

Yêu cầu khách hàng bổ sung thông tin với câu hỏi bỏ trống

**Related Use case**

UC-09 – Chuyển trạng thái ticket

**Context**

Nhân viên đang phụ trách phiếu. Hội thoại công khai đang có một tin nhắn.

**Input Data**

Nội dung câu hỏi chỉ gồm khoảng trắng.

**Expected Output**

Hệ thống từ chối yêu cầu bổ sung. Phiếu vẫn Đang xử lý và không phát sinh tin nhắn công khai.

**Test steps**

1. Chuẩn bị phiếu đang xử lý.
2. Gửi yêu cầu bổ sung với câu hỏi bỏ trống.
3. Kiểm tra lại trạng thái và hội thoại.

**Actual Output**

Câu hỏi chỉ gồm ba khoảng trắng bị từ chối (HTTP 400). HD-1000054 vẫn Đang xử lý, khách thấy một tin công khai.

**Result**

Passed

![Minh chứng test case 49](evidence/image110.png)

Hình 49.1. Nhân viên nhập ba khoảng trắng. Nút Gửi câu hỏi trong hộp thoại Yêu cầu thêm thông tin bị vô hiệu hóa. Request trực tiếp cũng bị từ chối.

## Test case 50

**Test case**

Khách hàng trả lời phiếu đang chờ

**Related Use case**

UC-08 – Gửi tin nhắn công khai và ghi chú nội bộ
UC-09 – Chuyển trạng thái ticket

**Context**

Nhân viên đã gửi câu hỏi “Mẫu TV nào?”. Phiếu đang Chờ khách hàng phản hồi.

**Input Data**

Khách hàng gửi tin nhắn công khai “Đã kiểm tra lại.”

**Expected Output**

Phiếu tự chuyển về Đang xử lý sau khi khách hàng phản hồi. Lịch sử ghi nhận chuyển trạng thái.

**Test steps**

1. Đọc trạng thái của phiếu trước khi trả lời.
2. Gửi phản hồi bằng tài khoản khách hàng.
3. Kiểm tra trạng thái mới và sự kiện cuối trong lịch sử.

**Actual Output**

Sau phản hồi của khách, HD-1000034 chuyển từ Chờ khách sang Đang xử lý. Sự kiện cuối ghi đúng hai trạng thái.

**Result**

Passed

![Minh chứng test case 50](evidence/image73.png)

Hình 50.1. Ngay sau khi khách trả lời “Đã kiểm tra lại.” trên HD-1000034, hội thoại hiện mốc Chờ khách rồi Đang xử lý.

## Test case 51

**Test case**

Quản trị viên đóng phiếu đúng trạng thái

**Related Use case**

UC-09 – Chuyển trạng thái ticket

**Context**

Phiếu do nhân viên phụ trách. Nhân viên và quản trị viên đều có tài khoản đang hoạt động.

**Input Data**

Thử đóng phiếu khi đang xử lý. Sau khi phiếu được giải quyết, thử nhân viên đóng, quản trị viên mở lại và quản trị viên đóng.

**Expected Output**

Chỉ thao tác quản trị viên đóng phiếu đã giải quyết được chấp nhận. Phiếu có thời điểm đóng và ghi đúng người thực hiện.

**Test steps**

1. Thực hiện các thao tác theo từng trạng thái và vai trò nêu trên.
2. Đọc phản hồi sau mỗi thao tác.
3. Kiểm tra trạng thái cuối, thời điểm đóng và lịch sử.

**Actual Output**

Quản trị thực hiện đóng khi đang xử lý thất bại (HTTP 409). Nhân viên đóng sau giải quyết thất bại (HTTP 403). Quản trị viên mở lại phiếu thất bại (HTTP 403). Quản trị viên xác nhận đóng thành công (HTTP 200). Phiếu có giờ đóng và nhật ký ghi đúng người thực hiện.

**Result**

Passed

![Minh chứng test case 51](evidence/image108.png)

Hình 51.1. Các thao tác của Nhân viên và Quản trị viên và giao diện phiếu của Quản trị viên có trạng thái Đã đóng và tìm HD-1000052 sau thao tác đóng phiếu.

## Test case 52

**Test case**

Hai yêu cầu chuyển trạng thái đồng thời trên cùng một phiếu

**Related Use case**

UC-09 – Chuyển trạng thái ticket

**Context**

Quản trị viên có quyền thao tác trên một phiếu ở trạng thái Đang xử lý.

**Input Data**

Cùng lúc gửi yêu cầu bổ sung thông tin và đánh dấu đã giải quyết, từ cùng trạng thái ban đầu.

**Expected Output**

Một thao tác thành công. Thao tác còn lại báo phiếu đã thay đổi. Phiếu chỉ ghi nhận một lần cập nhật.

**Test steps**

1. Chuẩn bị hai yêu cầu từ cùng thông tin ban đầu của phiếu.
2. Gửi đồng thời hai yêu cầu.
3. Kiểm tra cả hai phản hồi và lần cập nhật được lưu.

**Actual Output**

Thao tác Yêu cầu thêm thông tin thất bại và nhật ký chỉ lưu nhận thao tác chuyển trạng thái phiếu thành công.

**Result**

Passed

![Minh chứng test case 52](evidence/image59.png)

Hình 52.1. Quản trị viên không thể yêu cầu thêm thông tin từ khách sau khi đã đánh dấu Đã giải quyết trên phiếu.

![Minh chứng test case 52](evidence/image35.png)

Hình 52.2. Lịch sử chỉ ghi nhận 1 thao tác Đổi trạng thái thành công.

## Test case 53

**Test case**

Khách hàng xem lịch sử trạng thái phiếu của mình

**Related Use case**

UC-09 – Chuyển trạng thái ticket
UC-10 – Xem lịch sử sự kiện ticket

**Context**

Phiếu được phân công, đổi người phụ trách, giải quyết rồi được khách hàng mở lại.

**Input Data**

Lịch sử trạng thái của phiếu. Dùng tài khoản chủ phiếu và một khách hàng khác để kiểm tra quyền xem.

**Expected Output**

Chủ phiếu thấy các mốc Đang xử lý, Đã giải quyết, Đang xử lý. Việc đổi người phụ trách không tạo mốc riêng cho khách hàng. Khách hàng không được đọc nhật ký nội bộ.

**Test steps**

1. Tạo chuỗi thao tác và đọc lịch sử bằng tài khoản chủ phiếu.
2. Kiểm tra thứ tự các mốc.
3. Thử xem từ tài khoản khách hàng khác.

**Actual Output**

Khách A xem lịch sử phiếu của mình trên HD-1000053, không thấy ghi chú nội bộ. Nhân viên phụ trách thấy nhật ký nội bộ.

**Result**

Passed

![Minh chứng test case 53](evidence/image64.png)

Hình 53.1. Nhân viên phụ trách thấy được ghi chú nội bộ và các mốc chuyển trạng thái phiếu.

![Minh chứng test case 53](evidence/image5.png)

Hình 53.2. Khách A xem các mốc Đang xử lý, Đã giải quyết và Đang xử lý trên HD-1000053, không thấy ghi chú nội bộ.

## Test case 54

**Test case**

Xem người thực hiện thao tác đóng phiếu

**Related Use case**

UC-10 – Xem lịch sử sự kiện ticket

**Context**

Quản trị viên vừa đóng một phiếu đã giải quyết.

**Input Data**

Sự kiện mới nhất trong nhật ký xử lý của phiếu.

**Expected Output**

Nhật ký ghi nhận đúng quản trị viên thực hiện thao tác đóng.

**Test steps**

1. Đóng phiếu bằng quyền quản trị.
2. Mở nhật ký xử lý và đối chiếu người thực hiện sự kiện cuối.

**Actual Output**

Sự kiện cuối của HD-1000025 ghi RESOLVED → CLOSED và mã người thực hiện khớp tài khoản quản trị đã đóng phiếu.

**Result**

Passed

![Minh chứng test case 54](evidence/image80.png)

Hình 54.2. Quản trị viên xem sự kiện Đã đóng và tên người thực hiện trong nhật ký HD-1000025.

## Test case 55

**Test case**

Kiểm tra quyền xem nhật ký sau khi đổi người phụ trách

**Related Use case**

UC-10 – Xem lịch sử sự kiện ticket

**Context**

Phiếu có hai sự kiện trong nhật ký và đã chuyển từ nhân viên A sang nhân viên B.

**Input Data**

Ba yêu cầu xem nhật ký từ quản trị viên, B và A.

**Expected Output**

Quản trị viên và B xem được nhật ký. A không còn quyền xem sau khi bàn giao.

**Test steps**

1. Dùng từng tài khoản để yêu cầu xem nhật ký của cùng phiếu sau khi đổi người phụ trách.
2. Đối chiếu số sự kiện và phản hồi.

**Actual Output**

Quản trị viên và Nhân viên B (Trương Minh Ngọc) đọc được nhật ký. Nhân viên A (Phan Anh Thư) không đọc được nhật ký.

**Result**

Passed

![Minh chứng test case 55](evidence/image32.png)

Hình 55.1. Nhân viên A không còn xem được nhật ký trên HD-1000058 sau khi Quản trị viên đã chuyển đổi người phụ trách phiếu.

![Minh chứng test case 55](evidence/image84.png)

Hình 55.2. Quản trị viên mở nhật ký HD-1000058 và đọc sự kiện chuyển người phụ trách đầy đủ.

![Minh chứng test case 55](evidence/image9.png)

Hình 55.3. Nhân viên B mở nhật ký HD-1000058 và đọc sự kiện chuyển người phụ trách đầy đủ như Quản trị viên
