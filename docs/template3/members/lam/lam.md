# Phần kiểm thử Template 3 — Nguyễn Đức Lãm (Test case 56–80)

Phạm vi: **25 test case (56–80)** thuộc các ca sử dụng **UC-11** (Tải lên tài liệu), **UC-20** (Soạn thảo và phiên bản bài viết), **UC-12** (Công bố và lưu trữ tài liệu), **UC-13** (Tra cứu kho tri thức) và **UC-21** (Đánh giá bài viết).

## 1. Danh sách các test case (56–80)

| STT | Tên test case | Đối tượng test | Ý nghĩa |
|---:|---|---|---|
| 56 | Tải lên PDF có lớp văn bản | Tải lên tài liệu | Xác minh tài liệu hợp lệ được xử lý và sẵn sàng để quản trị viên duyệt. |
| 57 | Tải lên tệp vượt giới hạn dung lượng | Tải lên tài liệu | Xác minh giới hạn dung lượng được áp dụng khi tải tài liệu. |
| 58 | Tải lên tệp văn bản mang đuôi PDF | Tải lên tài liệu | Xác minh hệ thống kiểm tra định dạng thực của tệp. |
| 59 | Tải lên PDF chỉ chứa ảnh quét | Tải lên tài liệu | Xác minh hệ thống báo rõ khi tệp đã tải lên nhưng không thể trích xuất văn bản. |
| 60 | Nhân viên thử tải tài liệu | Tải lên tài liệu | Xác minh quyền tải tài liệu thuộc về quản trị viên. |
| 61 | Quản trị viên tạo bài viết trong kho tri thức | Soạn thảo và phiên bản bài viết | Xác minh có thể tạo bài viết trực tiếp trong kho tri thức. |
| 62 | Từ chối lưu bài có tiêu đề quá dài | Soạn thảo và phiên bản bài viết | Xác minh hệ thống kiểm tra độ dài tiêu đề trước khi lưu. |
| 63 | Sửa bài và xem lại phiên bản trước | Soạn thảo và phiên bản bài viết | Xác minh nội dung trước và sau khi chỉnh sửa có thể đối chiếu được. |
| 64 | Lưu bài từ bản mở trước khi người khác sửa | Soạn thảo và phiên bản bài viết | Xác minh sửa bài đồng thời không làm mất nội dung đã lưu. |
| 65 | Xem lịch sử bài viết theo quyền | Soạn thảo và phiên bản bài viết | Xác minh lịch sử biên tập tuân theo quyền và trạng thái công bố. |
| 66 | Công bố tài liệu đã sẵn sàng | Công bố và lưu trữ tài liệu | Xác minh công bố đưa tài liệu sẵn sàng vào phạm vi tra cứu. |
| 67 | Từ chối công bố tài liệu chưa xử lý xong | Công bố và lưu trữ tài liệu | Xác minh chỉ tài liệu đã xử lý xong mới có thể công bố. |
| 68 | Nhân viên thử công bố hoặc lưu trữ | Công bố và lưu trữ tài liệu | Xác minh các thay đổi công bố và lưu trữ thuộc quyền quản trị. |
| 69 | Lưu trữ tài liệu đã công bố | Công bố và lưu trữ tài liệu | Xác minh lưu trữ rút tài liệu khỏi phạm vi sử dụng hiện hành. |
| 70 | Hủy xác nhận lưu trữ | Công bố và lưu trữ tài liệu | Xác minh thay đổi chỉ xảy ra sau khi quản trị viên xác nhận. |
| 71 | Mở Hỏi đáp khi chưa nhập từ khóa | Tra cứu kho tri thức | Xác minh danh sách mặc định giúp người dùng duyệt bài công bố gần đây. |
| 72 | Tìm bài với từ khóa tiếng Việt có dấu | Tra cứu kho tri thức | Xác minh tìm kiếm xử lý đúng cụm từ tiếng Việt trong dữ liệu kiểm thử. |
| 73 | Tìm kiếm khi có tài liệu ngoài phạm vi công bố | Tra cứu kho tri thức | Xác minh tìm kiếm không đưa nội dung chưa được phép công bố ra Hỏi đáp. |
| 74 | Khách hàng mở bài viết đã công bố | Tra cứu kho tri thức | Xác minh nội dung chi tiết bài được cung cấp đúng phạm vi quyền. |
| 75 | Nhân viên tìm và mở đoạn liên quan trong tài liệu | Tra cứu kho tri thức | Xác minh luồng tra cứu nối kết quả tìm kiếm với vị trí nội dung tương ứng. |
| 76 | Lặp lại hoặc đổi đánh giá bài viết | Đánh giá bài viết | Xác minh việc lặp lại hoặc đổi đánh giá không làm tăng số lượt sai. |
| 77 | Hoàn tác đánh giá của mình | Đánh giá bài viết | Xác minh người dùng chỉ hoàn tác được đánh giá của mình. |
| 78 | Gửi đánh giá thiếu hoặc sai dữ liệu | Đánh giá bài viết | Xác minh hệ thống chỉ nhận lựa chọn đánh giá có định dạng hợp lệ. |
| 79 | Đánh giá tài liệu theo quyền và trạng thái | Đánh giá bài viết | Xác minh hệ thống áp dụng đồng thời quyền đọc và trạng thái công bố. |
| 80 | Một khách hàng gửi nhiều lượt đánh giá cùng lúc | Đánh giá bài viết | Xác minh nhiều yêu cầu đồng thời từ một người không tạo đánh giá trùng. |

## 2. Đặc tả các test case (56–80)

### Test case 56

| Thuộc tính | Nội dung |
|---|---|
| Test case | Tải lên PDF có lớp văn bản |
| Related Use case | UC-11 – Tải lên và xử lý tài liệu tri thức |
| Context | Quản trị viên đã đăng nhập. Chức năng xử lý tài liệu đang hoạt động. |
| Input Data | Tệp PDF văn bản có một trang, không quá 10 MiB, với tiêu đề “Chính sách bảo hành TV”. |
| Expected Output | Hệ thống tiếp nhận tệp. Sau khi xử lý, tài liệu ở trạng thái Sẵn sàng, có đoạn nội dung và vẫn chưa công bố. |
| Test steps | 1. Điền tiêu đề và tải tệp lên.2. Theo dõi tài liệu đến khi xử lý xong.3. Kiểm tra nội dung và trạng thái công bố. |
| Actual Output | Tệp được tiếp nhận. Tài liệu chuyển sang Sẵn sàng, có đoạn nội dung và chưa công bố. |
| Result | Passed |

![Hình 56.1. Tài liệu PDF có lớp văn bản được xử lý và chuyển sang trạng thái Sẵn sàng.](evidence/TC56.png)

*Hình 56.1. Tài liệu PDF có lớp văn bản được xử lý và chuyển sang trạng thái Sẵn sàng.*

### Test case 57

| Thuộc tính | Nội dung |
|---|---|
| Test case | Tải lên tệp vượt giới hạn dung lượng |
| Related Use case | UC-11 – Tải lên và xử lý tài liệu tri thức |
| Context | Quản trị viên đã đăng nhập trên môi trường kiểm thử cục bộ (127.0.0.1:18053, commit 0b0cab0). |
| Input Data | Tệp văn bản UTF-8 có dung lượng 10.485.761 byte, vượt 10 MiB đúng 1 byte. |
| Expected Output | Hệ thống từ chối vì quá dung lượng. Không có tài liệu mới trong kho. |
| Test steps | 1. Chuẩn bị tệp và kiểm tra dung lượng.2. Gửi yêu cầu tải lên.3. Kiểm tra phản hồi và đối chiếu kho tài liệu. |
| Actual Output | Hệ thống trả HTTP 413 · FILE_TOO_LARGE (“Kích thước tệp vượt quá giới hạn tối đa 10 MiB”, requestId: 7def47fd-4666-4077-be66-29dd1ad652a8). Số tài liệu và số tệp lưu trữ giữ nguyên (không phát sinh bản ghi hay tệp mồ côi). (Đối chiếu trên clarune.onrender.com: proxy ngắt kết nối khi gửi > 10 MiB, số tài liệu giữ nguyên 60 / 60). |
| Result | Passed |

![Hình 57.1. Kết quả kiểm tra giới hạn dung lượng đối với tệp vượt 10 MiB đúng một byte.](evidence/TC57.png)

*Hình 57.1. Kết quả kiểm tra giới hạn dung lượng đối với tệp vượt 10 MiB đúng một byte.*

### Test case 58

| Thuộc tính | Nội dung |
|---|---|
| Test case | Tải lên tệp văn bản mang đuôi PDF |
| Related Use case | UC-11 – Tải lên và xử lý tài liệu tri thức |
| Context | Quản trị viên đã đăng nhập. Tệp nhỏ hơn giới hạn dung lượng. |
| Input Data | Tệp có tên “sai-dinh-dang.pdf” nhưng nội dung chỉ là văn bản thuần. |
| Expected Output | Hệ thống từ chối vì nội dung tệp không đúng định dạng PDF. Kho tài liệu không thay đổi. |
| Test steps | 1. Đặt đuôi PDF cho một tệp văn bản thuần.2. Gửi yêu cầu tải lên rồi kiểm tra phản hồi và kho tài liệu. |
| Actual Output | Hệ thống báo định dạng tệp không được hỗ trợ. Không có tài liệu hoặc tệp lưu mới. |
| Result | Passed |

![Hình 58.1. Hệ thống từ chối tệp văn bản mang phần mở rộng PDF.](evidence/TC58.png)

*Hình 58.1. Hệ thống từ chối tệp văn bản mang phần mở rộng PDF.*

### Test case 59

| Thuộc tính | Nội dung |
|---|---|
| Test case | Tải lên PDF chỉ chứa ảnh quét |
| Related Use case | UC-11 – Tải lên và xử lý tài liệu tri thức |
| Context | Quản trị viên đã đăng nhập. Chức năng xử lý tài liệu đang hoạt động. |
| Input Data | Một tệp PDF hợp lệ về định dạng nhưng chỉ chứa hình ảnh, không có lớp văn bản. |
| Expected Output | Hệ thống tiếp nhận tệp. Sau xử lý, tài liệu ở trạng thái Thất bại vì không đọc được văn bản và chưa được công bố. |
| Test steps | 1. Tải tệp PDF ảnh quét lên.2. Theo dõi tài liệu đến khi xử lý kết thúc.3. Kiểm tra lý do thất bại và trạng thái công bố. |
| Actual Output | Tệp được tiếp nhận. Tài liệu chuyển sang Thất bại vì là PDF ảnh quét và vẫn chưa công bố. |
| Result | Passed |

![Hình 59.1. Kết quả xử lý tài liệu PDF chỉ chứa ảnh quét.](evidence/TC59.png)

*Hình 59.1. Kết quả xử lý tài liệu PDF chỉ chứa ảnh quét.*

### Test case 60

| Thuộc tính | Nội dung |
|---|---|
| Test case | Nhân viên thử tải tài liệu |
| Related Use case | UC-11 – Tải lên và xử lý tài liệu tri thức |
| Context | Nhân viên đã đăng nhập bằng tài khoản không có quyền quản trị. |
| Input Data | Một tệp PDF hợp lệ và tiêu đề tài liệu hợp lệ. |
| Expected Output | Hệ thống từ chối yêu cầu tải lên của nhân viên. Kho tài liệu không thay đổi. |
| Test steps | 1. Gửi yêu cầu tải tài liệu dưới quyền nhân viên.2. Dùng tài khoản quản trị đối chiếu danh sách tài liệu trước và sau. |
| Actual Output | Yêu cầu bị từ chối vì không đủ quyền. Không có tài liệu hoặc tệp lưu mới. |
| Result | Passed |

![Hình 60.1. Yêu cầu tải tài liệu lên kho bằng tài khoản nhân viên bị từ chối.](evidence/TC60.png)

*Hình 60.1. Yêu cầu tải tài liệu lên kho bằng tài khoản nhân viên bị từ chối.*

### Test case 61

| Thuộc tính | Nội dung |
|---|---|
| Test case | Quản trị viên tạo bài viết trong kho tri thức |
| Related Use case | UC-20 – Soạn thảo và quản lý phiên bản bài viết |
| Context | Quản trị viên đã đăng nhập và có quyền soạn nội dung. |
| Input Data | Bài “Hướng dẫn bảo hành TV”, danh mục TV, hai thẻ TV và Bảo hành, nội dung hướng dẫn hợp lệ. |
| Expected Output | Bài được tạo ở phiên bản đầu tiên, chưa công bố và chờ xử lý. |
| Test steps | 1. Điền tiêu đề, nội dung, danh mục và thẻ.2. Lưu bài rồi kiểm tra dữ liệu của bản mới. |
| Actual Output | Hệ thống tiếp nhận bài, lưu phiên bản 1, giữ đúng danh mục và hai thẻ. Bài chưa công bố. |
| Result | Passed |

![Hình 61.1. Bài viết mới trong kho tri thức sau khi quản trị viên lưu phiên bản đầu tiên.](evidence/TC61.png)

*Hình 61.1. Bài viết mới trong kho tri thức sau khi quản trị viên lưu phiên bản đầu tiên.*

### Test case 62

| Thuộc tính | Nội dung |
|---|---|
| Test case | Từ chối lưu bài có tiêu đề quá dài |
| Related Use case | UC-20 – Soạn thảo và quản lý phiên bản bài viết |
| Context | Quản trị viên đang tạo bài viết mới. Nội dung và danh mục hợp lệ. |
| Input Data | Tiêu đề gồm 201 ký tự. |
| Expected Output | Hệ thống từ chối dữ liệu vượt độ dài cho phép. Không tạo bài viết mới. |
| Test steps | 1. Chuẩn bị tiêu đề 201 ký tự.2. Gửi thông tin tạo bài.3. Kiểm tra kết quả và đối chiếu số bài viết. |
| Actual Output | Yêu cầu bị từ chối do dữ liệu không hợp lệ. Không có bài viết mới. |
| Result | Passed |

![Hình 62.1. Yêu cầu lưu bài có tiêu đề vượt giới hạn bị từ chối.](evidence/TC62.png)

*Hình 62.1. Yêu cầu lưu bài có tiêu đề vượt giới hạn bị từ chối.*

### Test case 63

| Thuộc tính | Nội dung |
|---|---|
| Test case | Sửa bài và xem lại phiên bản trước |
| Related Use case | UC-20 – Soạn thảo và quản lý phiên bản bài viết |
| Context | Bài đã có phiên bản 1. Quản trị viên thứ hai có quyền chỉnh sửa. |
| Input Data | Tiêu đề “Chính sách bảo hành điện thoại (cập nhật)”, nội dung “Nội dung phiên bản hai.” và danh mục Điện thoại. |
| Expected Output | Hệ thống lưu phiên bản 2 và đưa bài về trạng thái chưa công bố. Lịch sử giữ nội dung phiên bản 1, xếp phiên bản 2 lên trước và ghi người sửa. |
| Test steps | 1. Sửa tiêu đề, nội dung và danh mục.2. Lưu bài.3. Mở lịch sử để so sánh hai phiên bản. |
| Actual Output | Phiên bản 2 có nội dung vừa sửa và tên người thực hiện. Phiên bản 1 vẫn giữ nội dung cũ. |
| Result | Passed |

![Hình 63.1. Lịch sử hiển thị nội dung của hai phiên bản bài viết.](evidence/TC63.png)

*Hình 63.1. Lịch sử hiển thị nội dung của hai phiên bản bài viết.*

### Test case 64

| Thuộc tính | Nội dung |
|---|---|
| Test case | Lưu bài từ bản mở trước khi người khác sửa |
| Related Use case | UC-20 – Soạn thảo và quản lý phiên bản bài viết |
| Context | Hai quản trị viên mở cùng phiên bản 1. Một người đã lưu phiên bản 2. |
| Input Data | Bản chỉnh sửa còn lại dựa trên phiên bản 1. |
| Expected Output | Hệ thống báo bài đã thay đổi và không ghi đè phiên bản 2. |
| Test steps | 1. Mở bài ở phiên bản 1.2. Lưu một chỉnh sửa bằng tài khoản thứ nhất.3. Gửi bản chỉnh sửa cũ từ tài khoản thứ hai và kiểm tra phiên bản hiện tại. |
| Actual Output | Lượt lưu thứ nhất tạo phiên bản 2. Lượt lưu từ phiên bản cũ bị từ chối do xung đột. |
| Result | Passed |

![Hình 64.1. Hệ thống phát hiện xung đột khi người dùng lưu từ phiên bản cũ.](evidence/TC64.png)

*Hình 64.1. Hệ thống phát hiện xung đột khi người dùng lưu từ phiên bản cũ.*

### Test case 65

| Thuộc tính | Nội dung |
|---|---|
| Test case | Xem lịch sử bài viết theo quyền |
| Related Use case | UC-20 – Soạn thảo và quản lý phiên bản bài viết |
| Context | Bài đã từng công bố, sau đó được sửa thành một phiên bản mới chưa công bố. |
| Input Data | Lịch sử phiên bản, lần lượt mở bằng tài khoản quản trị, nhân viên và khách hàng. |
| Expected Output | Quản trị viên xem được cả hai phiên bản. Nhân viên chỉ xem được các phiên bản đã công bố khi bài đang khả dụng. Khách hàng không được mở lịch sử biên tập. |
| Test steps | 1. Đọc lịch sử trước và sau khi sửa bằng các vai trò kiểm thử.2. Đối chiếu số phiên bản và kết quả truy cập. |
| Actual Output | Quản trị viên xem được hai phiên bản. Nhân viên xem được bản đã công bố trước khi sửa và bị từ chối khi bản mới chưa công bố. Khách hàng bị từ chối xem lịch sử. |
| Result | Passed |

![Hình 65.1. Kết quả truy cập lịch sử bài viết theo vai trò và trạng thái công bố.](evidence/TC65.png)

*Hình 65.1. Kết quả truy cập lịch sử bài viết theo vai trò và trạng thái công bố.*

### Test case 66

| Thuộc tính | Nội dung |
|---|---|
| Test case | Công bố tài liệu đã sẵn sàng |
| Related Use case | UC-12 – Công bố và lưu trữ tài liệu tri thức |
| Context | Tài liệu đã xử lý xong và đang Chưa công bố. Quản trị viên đã đăng nhập. |
| Input Data | Tài liệu hướng dẫn bảo hành TV. |
| Expected Output | Công bố thành công. Nhân viên có thể tìm thấy đoạn nội dung của tài liệu. |
| Test steps | 1. Kiểm tra tài liệu đang Sẵn sàng nhưng chưa công bố.2. Thực hiện công bố bằng quyền quản trị.3. Tìm tài liệu với quyền nhân viên. |
| Actual Output | Tài liệu chuyển sang Đã công bố và xuất hiện trong kết quả tìm kiếm của nhân viên. |
| Result | Passed |

![Hình 66.1. Tài liệu sau khi công bố và kết quả tra cứu trong kho tri thức.](evidence/TC66.png)

*Hình 66.1. Tài liệu sau khi công bố và kết quả tra cứu trong kho tri thức.*

### Test case 67

| Thuộc tính | Nội dung |
|---|---|
| Test case | Từ chối công bố tài liệu chưa xử lý xong |
| Related Use case | UC-12 – Công bố và lưu trữ tài liệu tri thức |
| Context | Quản trị viên đã đăng nhập. Tài liệu đang xử lý hoặc xử lý thất bại. |
| Input Data | Yêu cầu công bố lần lượt với hai trạng thái nêu trên. |
| Expected Output | Hệ thống từ chối vì tài liệu chưa sẵn sàng. |
| Test steps | 1. Chuẩn bị tài liệu ở từng trạng thái.2. Thử công bố.3. Đối chiếu phản hồi và phạm vi tìm kiếm. |
| Actual Output | Cả hai yêu cầu bị từ chối vì tài liệu chưa sẵn sàng. Tài liệu không được đưa vào kết quả tìm kiếm. |
| Result | Passed |

![Hình 67.1. Yêu cầu công bố tài liệu chưa sẵn sàng bị từ chối.](evidence/TC67.png)

*Hình 67.1. Yêu cầu công bố tài liệu chưa sẵn sàng bị từ chối.*

### Test case 68

| Thuộc tính | Nội dung |
|---|---|
| Test case | Nhân viên thử công bố hoặc lưu trữ |
| Related Use case | UC-12 – Công bố và lưu trữ tài liệu tri thức |
| Context | Nhân viên hỗ trợ đã đăng nhập và không có quyền quản trị. |
| Input Data | Một tài liệu sẵn sàng để công bố, sau đó thử lưu trữ tài liệu khi đã công bố. |
| Expected Output | Yêu cầu công bố và yêu cầu lưu trữ dưới quyền nhân viên đều bị từ chối. |
| Test steps | 1. Thử công bố bằng quyền nhân viên.2. Để quản trị viên công bố tài liệu.3. Thử lưu trữ bằng quyền nhân viên. |
| Actual Output | Hệ thống từ chối cả hai thao tác của nhân viên. |
| Result | Passed |

![Hình 68.1. Kết quả khi nhân viên yêu cầu công bố hoặc lưu trữ tài liệu.](evidence/TC68.png)

*Hình 68.1. Kết quả khi nhân viên yêu cầu công bố hoặc lưu trữ tài liệu.*

### Test case 69

| Thuộc tính | Nội dung |
|---|---|
| Test case | Lưu trữ tài liệu đã công bố |
| Related Use case | UC-12 – Công bố và lưu trữ tài liệu tri thức |
| Context | Một tài liệu đang công bố và tìm được trong kho. Quản trị viên có quyền lưu trữ. |
| Input Data | Tài liệu PDF có ba đoạn nội dung đã được xử lý. |
| Expected Output | Tài liệu chuyển sang Đã lưu trữ và bị loại khỏi tìm kiếm. Nội dung đã xử lý vẫn được giữ. |
| Test steps | 1. Đối chiếu tài liệu trước khi lưu trữ.2. Lưu trữ bằng quyền quản trị.3. Tìm lại và kiểm tra các đoạn nội dung đã lưu. |
| Actual Output | Tài liệu chuyển sang Đã lưu trữ (ARCHIVED, published = false), không xuất hiện trong tìm kiếm. Cả ba đoạn nội dung đã lập chỉ mục vẫn được giữ nguyên. |
| Result | Passed |

![Hình 69.1. Trạng thái và phạm vi tra cứu của tài liệu sau khi lưu trữ.](evidence/TC69.png)

*Hình 69.1. Trạng thái và phạm vi tra cứu của tài liệu sau khi lưu trữ.*

### Test case 70

| Thuộc tính | Nội dung |
|---|---|
| Test case | Hủy xác nhận lưu trữ |
| Related Use case | UC-12 – Công bố và lưu trữ tài liệu tri thức |
| Context | Quản trị viên đang xem danh sách tài liệu đã công bố trong tình huống kiểm thử giao diện. |
| Input Data | Chọn Lưu trữ, rồi chọn Hủy trong hộp thoại xác nhận. |
| Expected Output | Hộp thoại đóng và tài liệu giữ nguyên trạng thái. |
| Test steps | 1. Mở hộp thoại lưu trữ.2. Chọn Hủy.3. Kiểm tra lại trạng thái tài liệu trong danh sách. |
| Actual Output | Tài liệu vẫn Sẵn sàng và Đã công bố, không chuyển sang Đã lưu trữ. |
| Result | Passed |

![Hình 70.1. Trạng thái tài liệu sau khi quản trị viên hủy xác nhận lưu trữ.](evidence/TC70.png)

*Hình 70.1. Trạng thái tài liệu sau khi quản trị viên hủy xác nhận lưu trữ.*

### Test case 71

| Thuộc tính | Nội dung |
|---|---|
| Test case | Mở Hỏi đáp khi chưa nhập từ khóa |
| Related Use case | UC-13 – Tìm kiếm tri thức |
| Context | Có bài viết công bố mới, bài cũ, bản chưa công bố và tài liệu nội bộ. |
| Input Data | Mở danh sách Hỏi đáp với ô tìm kiếm để trống. |
| Expected Output | Danh sách trả bài đã công bố theo thứ tự mới trước. Bản nháp và tài liệu nội bộ không xuất hiện. |
| Test steps | 1. Mở Hỏi đáp.2. Để trống từ khóa rồi kiểm tra thứ tự và nội dung danh sách. |
| Actual Output | Danh sách ưu tiên các bài công bố mới. Bản nháp và tài liệu nội bộ không xuất hiện. |
| Result | Passed |

![Hình 71.1. Danh sách bài viết được hiển thị khi mở Hỏi đáp và chưa nhập từ khóa.](evidence/TC71.png)

*Hình 71.1. Danh sách bài viết được hiển thị khi mở Hỏi đáp và chưa nhập từ khóa.*

### Test case 72

| Thuộc tính | Nội dung |
|---|---|
| Test case | Tìm bài với từ khóa tiếng Việt có dấu |
| Related Use case | UC-13 – Tìm kiếm tri thức |
| Context | Kho có bài viết dùng cụm “Bảo hành” (có dấu) và bài viết dùng cụm “Bao hanh” (không dấu) trên môi trường triển khai (clarune.onrender.com) bật tìm kiếm kết hợp từ khóa và ngữ nghĩa thật. |
| Input Data | Lần lượt tìm chính xác “bảo hành” và “bao hanh”. |
| Expected Output | Truy vấn có dấu “bảo hành” trả các bài viết có dấu phù hợp. Truy vấn không dấu “bao hanh” ưu tiên xếp bài không dấu lên đầu và có thể trả kèm các bài có dấu liên quan theo ngữ nghĩa. |
| Test steps | 1. Gửi truy vấn có dấu rồi kiểm tra bài tìm được.2. Lặp lại với truy vấn không dấu và đối chiếu kết quả. |
| Actual Output | Truy vấn có dấu “bảo hành” trả 10 bài có dấu phù hợp (đầu danh sách: “Hướng dẫn bảo hành TV”, “Bảo hành máy giặt Samsung tại Việt Nam”…). Truy vấn không dấu “bao hanh” trả 10 kết quả, xếp bài không dấu “Quy dinh Bao hanh san pham T72” lên đầu và vẫn trả kèm các bài có dấu liên quan (“Bảo hành giới hạn một năm cho iPhone”…). |
| Result | Passed |

![Hình 72.1. Kết quả tìm bài viết bằng cụm từ “bảo hành” và “bao hanh”.](evidence/TC72.png)

*Hình 72.1. Kết quả tìm bài viết bằng cụm từ “bảo hành” và “bao hanh”.*

### Test case 73

| Thuộc tính | Nội dung |
|---|---|
| Test case | Tìm kiếm khi có tài liệu ngoài phạm vi công bố |
| Related Use case | UC-13 – Tìm kiếm tri thức |
| Context | Có một bài đã công bố, tài liệu nội bộ và các tài liệu chưa sẵn sàng, chưa công bố hoặc đã lưu trữ. |
| Input Data | Tìm một từ khóa chung của các tài liệu kiểm thử trong Hỏi đáp. |
| Expected Output | Kết quả Hỏi đáp chỉ trả bài công bố đủ điều kiện, kể cả khi tài liệu ẩn có nội dung trùng từ khóa. |
| Test steps | 1. Chuẩn bị cả bài công bố và tài liệu không đủ điều kiện.2. Tìm từ khóa chung.3. Kiểm tra các mục được trả về. |
| Actual Output | Chỉ bài công bố đủ điều kiện xuất hiện trong danh sách kết quả. |
| Result | Passed |

![Hình 73.1. Kết quả Hỏi đáp khi các tài liệu có cùng từ khóa nhưng khác trạng thái công bố.](evidence/TC73.png)

*Hình 73.1. Kết quả Hỏi đáp khi các tài liệu có cùng từ khóa nhưng khác trạng thái công bố.*

### Test case 74

| Thuộc tính | Nội dung |
|---|---|
| Test case | Khách hàng mở bài viết đã công bố |
| Related Use case | UC-13 – Tìm kiếm tri thức |
| Context | Khách hàng đã đăng nhập. Bài viết có nội dung và đã công bố. |
| Input Data | Chọn một bài hợp lệ để xem chi tiết. |
| Expected Output | Khách hàng đọc được nội dung cùng thông tin công khai của bài. Chi tiết quản trị không xuất hiện. |
| Test steps | 1. Mở chi tiết bài dưới quyền khách hàng.2. Đối chiếu nội dung và thông tin có thể xem. |
| Actual Output | Hệ thống trả nội dung bài cùng thông tin công khai. Dữ liệu xử lý và lưu trữ nội bộ không được trả. |
| Result | Passed |

![Hình 74.1. Nội dung bài viết đã công bố trong phạm vi truy cập của khách hàng.](evidence/TC74.png)

*Hình 74.1. Nội dung bài viết đã công bố trong phạm vi truy cập của khách hàng.*

### Test case 75

| Thuộc tính | Nội dung |
|---|---|
| Test case | Nhân viên tìm và mở đoạn liên quan trong tài liệu |
| Related Use case | UC-13 – Tìm kiếm tri thức |
| Context | Nhân viên đã đăng nhập. Kho có tài liệu công bố gồm nhiều đoạn. |
| Input Data | Từ khóa liên quan đến một đoạn nội dung trong tài liệu kiểm thử. |
| Expected Output | Nhân viên tìm thấy tài liệu và mở được đúng đoạn được gợi ý. |
| Test steps | 1. Tìm trong Kho chính sách.2. Chọn một kết quả.3. Đối chiếu đoạn được tô nổi bật với nội dung của kết quả tìm kiếm. |
| Actual Output | Nhân viên mở được tài liệu và thấy đúng đoạn trích từ kết quả tìm kiếm. |
| Result | Passed |

![Hình 75.1. Đoạn nội dung mà nhân viên mở từ kết quả tìm kiếm trong kho tri thức.](evidence/TC75.png)

*Hình 75.1. Đoạn nội dung mà nhân viên mở từ kết quả tìm kiếm trong kho tri thức.*

### Test case 76

| Thuộc tính | Nội dung |
|---|---|
| Test case | Lặp lại hoặc đổi đánh giá bài viết |
| Related Use case | UC-21 – Đánh giá bài viết trong kho tri thức |
| Context | Khách hàng được đọc một bài viết đã công bố, chưa có đánh giá. |
| Input Data | Lần lượt chọn Hữu ích, lặp lại lựa chọn, đổi sang Không hữu ích, rồi đổi lại Hữu ích. |
| Expected Output | Mỗi lượt chỉ giữ một lựa chọn của khách hàng. Bộ đếm phản ánh lựa chọn hiện tại và nội dung bài viết giữ nguyên. |
| Test steps | 1. Gửi lần lượt các lựa chọn trên cùng bài viết.2. Kiểm tra lựa chọn và hai bộ đếm sau mỗi lượt.3. Đối chiếu lại bài viết. |
| Actual Output | Mỗi lượt chỉ ghi nhận một lựa chọn. Sau lượt cuối, lựa chọn là Hữu ích và thông tin bài viết không đổi. |
| Result | Passed |

![Hình 76.1. Số lượt đánh giá sau khi người dùng lặp lại hoặc thay đổi lựa chọn.](evidence/TC76.png)

*Hình 76.1. Số lượt đánh giá sau khi người dùng lặp lại hoặc thay đổi lựa chọn.*

### Test case 77

| Thuộc tính | Nội dung |
|---|---|
| Test case | Hoàn tác đánh giá của mình |
| Related Use case | UC-21 – Đánh giá bài viết trong kho tri thức |
| Context | Hai khách hàng đã đánh giá cùng một bài viết. Một người chọn Hữu ích, người còn lại chọn Không hữu ích. |
| Input Data | Khách hàng đã chọn Hữu ích gửi yêu cầu hoàn tác hai lần. |
| Expected Output | Sau mỗi lần, người thực hiện không còn lựa chọn. Bài viết còn 0 lượt hữu ích và 1 lượt không hữu ích của người còn lại. |
| Test steps | 1. Chuẩn bị đánh giá của hai tài khoản.2. Hoàn tác hai lần bằng tài khoản thứ nhất.3. Kiểm tra hai bộ đếm và lựa chọn còn lại. |
| Actual Output | Cả hai lần đều trả số lượt hữu ích là 0 và không hữu ích là 1. Lựa chọn của người thứ hai được giữ. |
| Result | Passed |

![Hình 77.1. Số lượt đánh giá còn lại sau khi người dùng hoàn tác lựa chọn của mình.](evidence/TC77.png)

*Hình 77.1. Số lượt đánh giá còn lại sau khi người dùng hoàn tác lựa chọn của mình.*

### Test case 78

| Thuộc tính | Nội dung |
|---|---|
| Test case | Gửi đánh giá thiếu hoặc sai dữ liệu |
| Related Use case | UC-21 – Đánh giá bài viết trong kho tri thức |
| Context | Khách hàng có quyền đọc một bài viết đã công bố. Bài viết chưa có đánh giá. |
| Input Data | Yêu cầu thiếu lựa chọn, có giá trị sai kiểu hoặc gửi dưới dạng văn bản thuần. |
| Expected Output | Hệ thống từ chối các yêu cầu không hợp lệ. Bài viết không phát sinh lượt đánh giá. |
| Test steps | 1. Gửi lần lượt các yêu cầu với dữ liệu thiếu và sai kiểu.2. Gửi thêm yêu cầu không đúng định dạng.3. Kiểm tra lại số lượt đánh giá và thông tin bài viết. |
| Actual Output | Các yêu cầu đều bị từ chối. Không phát sinh đánh giá và thông tin bài viết không đổi. |
| Result | Passed |

![Hình 78.1. Phản hồi khi gửi yêu cầu đánh giá thiếu dữ liệu hoặc sai định dạng.](evidence/TC78.png)

*Hình 78.1. Phản hồi khi gửi yêu cầu đánh giá thiếu dữ liệu hoặc sai định dạng.*

### Test case 79

| Thuộc tính | Nội dung |
|---|---|
| Test case | Đánh giá tài liệu theo quyền và trạng thái |
| Related Use case | UC-21 – Đánh giá bài viết trong kho tri thức |
| Context | Có bài viết trực tuyến và tài liệu tải lên ở các trạng thái khác nhau, gồm đã công bố, chưa công bố, đang xử lý, xử lý thất bại và đã lưu trữ. |
| Input Data | Lựa chọn Không hữu ích, lần lượt gửi bằng tài khoản khách hàng, nhân viên và quản trị viên. |
| Expected Output | Chỉ tài liệu đã sẵn sàng, đã công bố và thuộc quyền đọc mới được đánh giá. Tài liệu tải lên nội bộ không cho khách hàng đánh giá. |
| Test steps | 1. Đối chiếu từng loại tài liệu và trạng thái với quyền của người dùng.2. Gửi đánh giá cho từng tình huống.3. Kiểm tra phản hồi và các lựa chọn đã lưu. |
| Actual Output | Các trường hợp có quyền được ghi nhận. Yêu cầu ngoài quyền hoặc sai trạng thái bị từ chối, không thay đổi lựa chọn cũ. |
| Result | Passed |

![Hình 79.1. Kết quả đánh giá tài liệu theo quyền truy cập và trạng thái công bố.](evidence/TC79.png)

*Hình 79.1. Kết quả đánh giá tài liệu theo quyền truy cập và trạng thái công bố.*

### Test case 80

| Thuộc tính | Nội dung |
|---|---|
| Test case | Một khách hàng gửi nhiều lượt đánh giá cùng lúc |
| Related Use case | UC-21 – Đánh giá bài viết trong kho tri thức |
| Context | Khách hàng có quyền đọc bài viết đã công bố. Bài viết chưa có đánh giá. |
| Input Data | 12 yêu cầu đồng thời trên cùng bài viết, luân phiên giữa Hữu ích và Không hữu ích. |
| Expected Output | Tổng hai bộ đếm trong từng phản hồi bằng 1. Sau khi các yêu cầu hoàn tất, bài viết vẫn chỉ có một lựa chọn của khách hàng. |
| Test steps | 1. Chuẩn bị 12 yêu cầu từ cùng một tài khoản.2. Gửi đồng thời và kiểm tra số lượt trong từng phản hồi.3. Đếm lại số lựa chọn sau khi xử lý xong. |
| Actual Output | Mỗi phản hồi có tổng số lượt là 1. Sau đợt kiểm thử chỉ còn một lựa chọn, thông tin bài viết giữ nguyên. |
| Result | Passed |

![Hình 80.1. Số lựa chọn được lưu sau nhiều yêu cầu đánh giá đồng thời của cùng một khách hàng.](evidence/TC80.png)

*Hình 80.1. Số lựa chọn được lưu sau nhiều yêu cầu đánh giá đồng thời của cùng một khách hàng.*
