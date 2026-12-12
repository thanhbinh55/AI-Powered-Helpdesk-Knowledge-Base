# Ca kiểm thử tài khoản và phiên làm việc

> **Dự án** Clarune — AI-Powered Helpdesk & Knowledge Base<br>
> **Thành viên** Ngô Viết Thanh Bình (`24120269`) · Nhóm 04<br>
> **Phạm vi** Test case 1–25 thuộc [SCRUM-71](https://ngovietthanhbinh2006-1790671331599.atlassian.net/browse/SCRUM-71)<br>
> **Tài liệu nhóm** [Template 3](https://docs.google.com/document/d/1xczx2-ZIpk1optPVunAbMWxj3WDv2yXIVjYA6P-iWA4/edit?tab=t.0)

Ngày 11/12/2026, 25 ca trong phạm vi này đều đạt trên bản triển khai Clarune. Ca 15 dùng điều kiện ngắt kết nối riêng trong trình duyệt kiểm thử để kiểm tra thao tác **Thử lại**.

## 3.1. Danh sách các test case

| STT | Tên test case | Đối tượng test | Ý nghĩa |
|---:|---|---|---|
| 1 | Đăng ký tài khoản khách hàng hợp lệ | Đăng ký | Xác minh người dùng có thể tự tạo tài khoản khách hàng. |
| 2 | Đăng ký với email viết hoa | Đăng ký | Xác minh cách viết hoa hoặc thường không làm thay đổi địa chỉ email của tài khoản. |
| 3 | Đăng ký bằng email đã được sử dụng | Đăng ký | Xác minh mỗi email chỉ được dùng cho một tài khoản. |
| 4 | Đăng ký với hai mật khẩu không khớp | Đăng ký | Xác minh người dùng phải xác nhận đúng mật khẩu đã nhập. |
| 5 | Đăng ký bằng email sai định dạng | Đăng ký | Xác minh hệ thống kiểm tra định dạng email trước khi tạo tài khoản. |
| 6 | Đăng nhập bằng thông tin hợp lệ | Đăng nhập | Xác nhận khách hàng có thể đăng nhập bằng tài khoản hợp lệ. |
| 7 | Đăng nhập với mật khẩu sai | Đăng nhập | Xác minh hệ thống từ chối mật khẩu sai. |
| 8 | Đăng nhập bằng email chưa đăng ký | Đăng nhập | Xác minh thông báo lỗi không làm lộ email đã đăng ký. |
| 9 | Đăng nhập thiếu mật khẩu | Đăng nhập | Xác minh mật khẩu là thông tin bắt buộc. |
| 10 | Đăng nhập bằng tài khoản đã bị vô hiệu hóa | Đăng nhập | Xác minh việc vô hiệu hóa tài khoản có hiệu lực khi đăng nhập. |
| 11 | Tiếp tục phiên làm việc còn hiệu lực | Phiên làm việc | Xác minh người dùng tiếp tục làm việc bằng phiên đã được gia hạn. |
| 12 | Đăng xuất khi quyền truy cập đã hết hạn | Phiên làm việc | Kiểm tra đăng xuất có hiệu lực ngay cả khi quyền truy cập hiện tại đã hết hạn. |
| 13 | Phiên hết hạn và không thể gia hạn | Phiên làm việc | Giúp người dùng biết khi nào cần đăng nhập lại. |
| 14 | Tài khoản bị vô hiệu hóa trong lúc đang dùng | Phiên làm việc | Xác minh ứng dụng xử lý rõ ràng khi quyền sử dụng tài khoản bị thu hồi. |
| 15 | Thử lại sau lỗi tạm thời khi làm mới phiên | Phiên làm việc | Phân biệt sự cố tạm thời với phiên thực sự hết hạn. |
| 16 | Mở hồ sơ cá nhân sau khi đăng nhập | Hồ sơ và mật khẩu | Xác minh người dùng mở được hồ sơ của mình. |
| 17 | Cập nhật họ tên trong hồ sơ | Hồ sơ và mật khẩu | Xác minh người dùng có thể sửa họ tên của mình. |
| 18 | Đổi mật khẩu với mật khẩu hiện tại sai | Hồ sơ và mật khẩu | Kiểm tra mật khẩu hiện tại trước khi thay đổi mật khẩu. |
| 19 | Đổi mật khẩu hợp lệ và đăng nhập lại | Hồ sơ và mật khẩu | Xác minh mật khẩu vừa đổi sử dụng được. |
| 20 | Phiên cũ sau khi đổi mật khẩu | Hồ sơ và mật khẩu | Xác minh phiên cũ không tiếp tục được gia hạn sau khi đổi mật khẩu. |
| 21 | Quản trị viên tạo tài khoản nhân viên | Quản lý nhân viên | Xác minh quản trị viên có thể cấp tài khoản cho nhân viên hỗ trợ. |
| 22 | Tạo nhân viên với mật khẩu chỉ có chữ số | Quản lý nhân viên | Xác minh việc cấp tài khoản áp dụng yêu cầu về mật khẩu. |
| 23 | Kiểm tra quyền mở danh sách nhân viên | Quản lý nhân viên | Xác minh danh sách quản lý nhân viên thuộc quyền quản trị. |
| 24 | Vô hiệu hóa nhân viên đang có phiên | Quản lý nhân viên | Kiểm tra hiệu lực của thao tác vô hiệu hóa đối với phiên đang dùng. |
| 25 | Xem trạng thái khóa và mở khóa nhân viên | Quản lý nhân viên | Xác minh quản trị viên nhận biết và mở khóa được nhân viên. |

## 3.2. Đặc tả các test case

### 3.2.1. Test case 1

| Thuộc tính | Nội dung |
|---|---|
| Test case | Đăng ký tài khoản khách hàng hợp lệ |
| Related Use case | UC-01 – Đăng ký và đăng nhập hệ thống |
| Context | Người dùng chưa đăng nhập. Email dùng để đăng ký chưa có tài khoản. |
| Input Data | Họ tên “Nguyễn Minh Anh”, email “minhanh.scrum71.20261211@example.test”, mật khẩu và xác nhận mật khẩu giống nhau, có ít nhất 8 ký tự. |
| Expected Output | Hệ thống tạo tài khoản mới và cấp đúng vai trò Khách hàng. |
| Test steps | 1. Chuẩn bị họ tên, email và mật khẩu hợp lệ.<br>2. Gửi thông tin đăng ký.<br>3. Kiểm tra kết quả và vai trò của tài khoản mới. |
| Actual Output | Tài khoản được tạo với email đã nhập và vai trò Khách hàng. |
| Result | Passed |

![Hình 1.1. Thông báo tạo tài khoản thành công (trái) · Hình 1.2. Hồ sơ xác nhận vai trò Khách hàng (phải)](evidence/TC-01-hai-anh.jpg)

*Hình 1.1. Thông báo tạo tài khoản thành công (trái).*

*Hình 1.2. Hồ sơ xác nhận vai trò Khách hàng (phải).*

### 3.2.2. Test case 2

| Thuộc tính | Nội dung |
|---|---|
| Test case | Đăng ký với email viết hoa |
| Related Use case | UC-01 – Đăng ký và đăng nhập hệ thống |
| Context | Email dùng trong lần đăng ký này chưa có tài khoản. |
| Input Data | Họ tên “Trần Minh”, email “MINH.TRAN.SCRUM71.20261211@EXAMPLE.TEST”, mật khẩu và xác nhận hợp lệ. |
| Expected Output | Hệ thống chấp nhận thông tin đăng ký và ghi nhận email ở dạng chữ thường. |
| Test steps | 1. Gửi thông tin đăng ký với email viết hoa.<br>2. Kiểm tra địa chỉ email được ghi nhận trên tài khoản mới. |
| Actual Output | Đăng ký thành công. Email được ghi nhận là “minh.tran.scrum71.20261211@example.test”. |
| Result | Passed |

![Hình 2.1. Email viết hoa được nhập vào biểu mẫu (trái) · Hình 2.2. Email hiển thị bằng chữ thường trong hồ sơ (phải)](evidence/TC-02-hai-anh.jpg)

*Hình 2.1. Email viết hoa được nhập vào biểu mẫu (trái).*

*Hình 2.2. Email hiển thị bằng chữ thường trong hồ sơ (phải).*

### 3.2.3. Test case 3

| Thuộc tính | Nội dung |
|---|---|
| Test case | Đăng ký bằng email đã được sử dụng |
| Related Use case | UC-01 – Đăng ký và đăng nhập hệ thống |
| Context | Tài khoản có email “minhanh.scrum71.20261211@example.test” đã được tạo. |
| Input Data | Đăng ký lại bằng email “MINHANH.SCRUM71.20261211@EXAMPLE.TEST” với họ tên và mật khẩu hợp lệ. |
| Expected Output | Hệ thống báo email đã được đăng ký và không tạo thêm tài khoản. |
| Test steps | 1. Xác nhận email đã có tài khoản.<br>2. Gửi lại thông tin đăng ký với cùng email viết hoa.<br>3. Kiểm tra thông báo và số tài khoản. |
| Actual Output | Hệ thống báo địa chỉ email đã được đăng ký.<br>Số tài khoản giữ nguyên. |
| Result | Passed |

![Hình 3. Clarune từ chối đăng ký lại địa chỉ email đã được sử dụng](evidence/TC-03.jpg)

*Hình 3. Clarune từ chối đăng ký lại địa chỉ email đã được sử dụng.*

### 3.2.4. Test case 4

| Thuộc tính | Nội dung |
|---|---|
| Test case | Đăng ký với hai mật khẩu không khớp |
| Related Use case | UC-01 – Đăng ký và đăng nhập hệ thống |
| Context | Người dùng chưa có tài khoản. Họ tên và email đều hợp lệ. |
| Input Data | Mật khẩu “MatKhau!123”, xác nhận mật khẩu “MatKhau!124”. |
| Expected Output | Hệ thống báo mật khẩu và xác nhận mật khẩu không khớp. Không tạo tài khoản mới. |
| Test steps | 1. Nhập hai giá trị khác nhau vào ô mật khẩu và ô xác nhận.<br>2. Gửi thông tin đăng ký.<br>3. Kiểm tra phản hồi và kết quả tạo tài khoản. |
| Actual Output | Hệ thống báo hai mật khẩu không khớp.<br>Tài khoản không được tạo. |
| Result | Passed |

![Hình 4. Biểu mẫu báo mật khẩu và xác nhận mật khẩu không khớp](evidence/TC-04.jpg)

*Hình 4. Biểu mẫu báo mật khẩu và xác nhận mật khẩu không khớp.*

### 3.2.5. Test case 5

| Thuộc tính | Nội dung |
|---|---|
| Test case | Đăng ký bằng email sai định dạng |
| Related Use case | UC-01 – Đăng ký và đăng nhập hệ thống |
| Context | Người dùng chưa có tài khoản. Họ tên và hai ô mật khẩu hợp lệ. |
| Input Data | Email “minhanh-example.test” thiếu ký tự @. |
| Expected Output | Hệ thống báo email sai định dạng và không tạo tài khoản mới. |
| Test steps | 1. Gửi thông tin đăng ký với email thiếu ký tự @.<br>2. Kiểm tra thông báo cho trường email.<br>3. Kiểm tra kết quả tạo tài khoản. |
| Actual Output | Yêu cầu bị từ chối với thông báo email không đúng định dạng.<br>Số tài khoản giữ nguyên. |
| Result | Passed |

![Hình 5. Cảnh báo định dạng khi trường email thiếu ký tự @](evidence/TC-05.jpg)

*Hình 5. Cảnh báo định dạng khi trường email thiếu ký tự @.*

### 3.2.6. Test case 6

| Thuộc tính | Nội dung |
|---|---|
| Test case | Đăng nhập bằng thông tin hợp lệ |
| Related Use case | UC-01 – Đăng ký và đăng nhập hệ thống |
| Context | Khách hàng đã có tài khoản đang hoạt động và chưa đăng nhập. |
| Input Data | Email và mật khẩu đúng của tài khoản kiểm thử. |
| Expected Output | Hệ thống xác thực thành công và cấp phiên có quyền của khách hàng. |
| Test steps | 1. Nhập email và mật khẩu hợp lệ.<br>2. Gửi yêu cầu đăng nhập.<br>3. Kiểm tra phiên và vai trò được cấp. |
| Actual Output | Đăng nhập thành công.<br>Phiên được cấp đúng vai trò khách hàng. |
| Result | Passed |

![Hình 6. Hồ sơ khách hàng hiển thị sau khi đăng nhập thành công](evidence/TC-06.jpg)

*Hình 6. Hồ sơ khách hàng hiển thị sau khi đăng nhập thành công.*

### 3.2.7. Test case 7

| Thuộc tính | Nội dung |
|---|---|
| Test case | Đăng nhập với mật khẩu sai |
| Related Use case | UC-01 – Đăng ký và đăng nhập hệ thống |
| Context | Tài khoản khách hàng đang hoạt động và chưa bị khóa. |
| Input Data | Email đúng, mật khẩu sai. |
| Expected Output | Hệ thống báo thông tin đăng nhập không chính xác và không cấp phiên. |
| Test steps | 1. Nhập email đã đăng ký và mật khẩu sai.<br>2. Gửi yêu cầu đăng nhập.<br>3. Kiểm tra thông báo và trạng thái đăng nhập. |
| Actual Output | Hệ thống từ chối đăng nhập bằng thông báo chung về thông tin xác thực.<br>Không có phiên mới. |
| Result | Passed |

![Hình 7. Thông báo khi nhập sai mật khẩu](evidence/TC-07.jpg)

*Hình 7. Thông báo khi nhập sai mật khẩu.*

### 3.2.8. Test case 8

| Thuộc tính | Nội dung |
|---|---|
| Test case | Đăng nhập bằng email chưa đăng ký |
| Related Use case | UC-01 – Đăng ký và đăng nhập hệ thống |
| Context | Email dùng trong ca này chưa được đăng ký. Có kết quả của Test case 7 để đối chiếu. |
| Input Data | Một email chưa đăng ký và một mật khẩu bất kỳ. |
| Expected Output | Hệ thống dùng cùng thông báo như khi nhập sai mật khẩu và không cấp phiên. |
| Test steps | 1. Gửi yêu cầu đăng nhập bằng email chưa đăng ký.<br>2. So sánh thông báo với Test case 7.<br>3. Kiểm tra trạng thái đăng nhập. |
| Actual Output | Đăng nhập bị từ chối.<br>Thông báo giống Test case 7 và không có phiên mới. |
| Result | Passed |

![Hình 8. Thông báo khi đăng nhập bằng email chưa đăng ký](evidence/TC-08.jpg)

*Hình 8. Thông báo khi đăng nhập bằng email chưa đăng ký.*

### 3.2.9. Test case 9

| Thuộc tính | Nội dung |
|---|---|
| Test case | Đăng nhập thiếu mật khẩu |
| Related Use case | UC-01 – Đăng ký và đăng nhập hệ thống |
| Context | Khách hàng có tài khoản đang hoạt động. |
| Input Data | Chỉ gửi email đã đăng ký, bỏ trống mật khẩu. |
| Expected Output | Yêu cầu bị từ chối vì thiếu mật khẩu. Hệ thống không cấp phiên. |
| Test steps | 1. Chuẩn bị thông tin đăng nhập chỉ có email.<br>2. Gửi yêu cầu và kiểm tra hệ thống xử lý trường mật khẩu bị thiếu. |
| Actual Output | Hệ thống báo dữ liệu đăng nhập không hợp lệ và không cấp phiên. |
| Result | Passed |

![Hình 9. Biểu mẫu yêu cầu điền mật khẩu trước khi đăng nhập](evidence/TC-09.jpg)

*Hình 9. Biểu mẫu yêu cầu điền mật khẩu trước khi đăng nhập.*

### 3.2.10. Test case 10

| Thuộc tính | Nội dung |
|---|---|
| Test case | Đăng nhập bằng tài khoản đã bị vô hiệu hóa |
| Related Use case | UC-01 – Đăng ký và đăng nhập hệ thống |
| Context | Quản trị viên đã vô hiệu hóa một tài khoản nhân viên. |
| Input Data | Email và mật khẩu đúng của tài khoản đó. |
| Expected Output | Hệ thống báo tài khoản đã bị vô hiệu hóa và không cấp phiên. |
| Test steps | 1. Xác nhận tài khoản đang bị vô hiệu hóa.<br>2. Gửi yêu cầu đăng nhập bằng thông tin đúng.<br>3. Kiểm tra thông báo và trạng thái đăng nhập. |
| Actual Output | Hệ thống từ chối đăng nhập vì tài khoản đã bị vô hiệu hóa.<br>Không có phiên mới. |
| Result | Passed |

![Hình 10. Clarune từ chối đăng nhập bằng tài khoản đã bị vô hiệu hóa](evidence/TC-10.jpg)

*Hình 10. Clarune từ chối đăng nhập bằng tài khoản đã bị vô hiệu hóa.*

### 3.2.11. Test case 11

| Thuộc tính | Nội dung |
|---|---|
| Test case | Tiếp tục phiên làm việc còn hiệu lực |
| Related Use case | UC-02 – Làm mới phiên và đăng xuất |
| Context | Khách hàng đã đăng nhập và phiên vẫn có thể được gia hạn. |
| Input Data | Thông tin duy trì phiên hiện tại. |
| Expected Output | Làm mới thành công để tiếp tục sử dụng. Thông tin duy trì phiên cũ hết hiệu lực sau khi được thay thế. |
| Test steps | 1. Đăng nhập bằng tài khoản kiểm thử.<br>2. Yêu cầu làm mới phiên.<br>3. Đối chiếu thông tin phiên mới và thử lại thông tin cũ. |
| Actual Output | Hệ thống cấp phiên mới và từ chối lần làm mới tiếp theo dùng thông tin cũ. |
| Result | Passed |

![Hình 11. Chrome Network ghi nhận gia hạn thành công và từ chối sử dụng lại phiên cũ](evidence/TC-11-inspect-network.png)

*Hình 11. Chrome Network ghi nhận gia hạn thành công và từ chối sử dụng lại phiên cũ.*

### 3.2.12. Test case 12

| Thuộc tính | Nội dung |
|---|---|
| Test case | Đăng xuất khi quyền truy cập đã hết hạn |
| Related Use case | UC-02 – Làm mới phiên và đăng xuất |
| Context | Khách hàng đã đăng nhập. Quyền truy cập hiện tại không còn hiệu lực, nhưng phiên vẫn có thể được gia hạn. |
| Input Data | Yêu cầu đăng xuất từ phiên đang dùng. |
| Expected Output | Hệ thống kết thúc phiên. Thông tin duy trì phiên đó không còn dùng được. |
| Test steps | 1. Gửi yêu cầu đăng xuất.<br>2. Thử làm mới bằng thông tin của phiên vừa kết thúc. |
| Actual Output | Đăng xuất thành công.<br>Hệ thống từ chối làm mới phiên đã kết thúc. |
| Result | Passed |

![Hình 12. Chrome Network ghi nhận quyền truy cập đã hết hạn, đăng xuất thành công và phiên cũ không thể gia hạn](evidence/TC-12-inspect-network.png)

*Hình 12. Chrome Network ghi nhận quyền truy cập đã hết hạn, đăng xuất thành công và phiên cũ không thể gia hạn.*

### 3.2.13. Test case 13

| Thuộc tính | Nội dung |
|---|---|
| Test case | Phiên hết hạn và không thể gia hạn |
| Related Use case | UC-02 – Làm mới phiên và đăng xuất |
| Context | Nhân viên đã đăng nhập trên bản triển khai. Quyền truy cập đã hết hạn sau 15 phút và phiên dùng để gia hạn đã bị thu hồi. |
| Input Data | Mở Phiếu của tôi khi phiên không còn làm mới được. |
| Expected Output | Ứng dụng đưa nhân viên về màn hình đăng nhập và thông báo lý do. |
| Test steps | 1. Mở Phiếu của tôi.<br>2. Quan sát giao diện sau khi phiên không được gia hạn. |
| Actual Output | Màn hình đăng nhập hiện thông báo “Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại.” |
| Result | Passed |

![Hình 13. Màn hình đăng nhập thông báo phiên đã hết hạn và yêu cầu đăng nhập lại](evidence/TC-13-render-live.jpg)

*Hình 13. Màn hình đăng nhập thông báo phiên đã hết hạn và yêu cầu đăng nhập lại.*

### 3.2.14. Test case 14

| Thuộc tính | Nội dung |
|---|---|
| Test case | Tài khoản bị vô hiệu hóa trong lúc đang dùng |
| Related Use case | UC-02 – Làm mới phiên và đăng xuất |
| Context | Nhân viên đang sử dụng ứng dụng trên bản triển khai. Quản trị viên vô hiệu hóa tài khoản thử khi phiên của nhân viên vẫn đang mở. |
| Input Data | Yêu cầu mở danh sách phiếu bằng phiên hiện tại. |
| Expected Output | Ứng dụng kết thúc phiên và hiện lý do trên màn hình đăng nhập. |
| Test steps | 1. Mở danh sách phiếu.<br>2. Kiểm tra màn hình hiển thị và thông báo sau khi ứng dụng nhận trạng thái tài khoản. |
| Actual Output | Ứng dụng kết thúc phiên, quay về màn hình đăng nhập và hiển thị thông báo “Tài khoản đã bị vô hiệu hóa. Vui lòng liên hệ Quản trị viên.” |
| Result | Passed |

![Hình 14.1. Phiên nhân viên đang mở trước khi tài khoản bị vô hiệu hóa (trái) · Hình 14.2. Thông báo tài khoản bị vô hiệu hóa sau khi ứng dụng kết thúc phiên (phải)](evidence/TC-14-hai-anh.jpg)

*Hình 14.1. Phiên nhân viên đang mở trước khi tài khoản bị vô hiệu hóa (trái).*

*Hình 14.2. Thông báo tài khoản bị vô hiệu hóa sau khi ứng dụng kết thúc phiên (phải).*

### 3.2.15. Test case 15

| Thuộc tính | Nội dung |
|---|---|
| Test case | Thử lại sau lỗi tạm thời khi làm mới phiên |
| Related Use case | UC-02 – Làm mới phiên và đăng xuất |
| Context | Nhân viên đang ở màn hình Phiếu của tôi trên bản triển khai. Trình duyệt kiểm thử bị ngắt kết nối trong lúc ứng dụng gửi yêu cầu gia hạn phiên. |
| Input Data | Mở Phiếu của tôi trong lúc yêu cầu gia hạn bị gián đoạn. Khôi phục kết nối của trình duyệt rồi chọn Thử lại. |
| Expected Output | Ứng dụng báo lỗi kết nối và giữ người dùng ở khu vực làm việc. Sau khi kết nối được khôi phục, người dùng có thể chọn Thử lại để tải danh sách phiếu. |
| Test steps | 1. Mở danh sách trong lúc lượt làm mới bị lỗi.<br>2. Quan sát thông báo.<br>3. Khôi phục điều kiện bình thường và chọn Thử lại. |
| Actual Output | Ứng dụng báo không thể kết nối, vẫn hiển thị màn hình Phiếu của tôi và có nút Thử lại.<br>Sau khi khôi phục kết nối và chọn Thử lại, hệ thống gia hạn phiên thành công và hiển thị danh sách phiếu. |
| Result | Passed |

![Hình 15.1. Màn hình Phiếu của tôi hiển thị lỗi kết nối và nút Thử lại (trái) · Hình 15.2. Danh sách phiếu tải lại khi kết nối được khôi phục (phải)](evidence/TC-15-hai-anh.jpg)

*Hình 15.1. Màn hình Phiếu của tôi hiển thị lỗi kết nối và nút Thử lại (trái).*

*Hình 15.2. Danh sách phiếu tải lại khi kết nối được khôi phục (phải).*

![Hình 15.3. Chrome Network ghi nhận yêu cầu gia hạn bị gián đoạn và thành công sau khi thử lại](evidence/TC-15-inspect-network.png)

*Hình 15.3. Chrome Network ghi nhận yêu cầu gia hạn bị gián đoạn và thành công sau khi thử lại.*

### 3.2.16. Test case 16

| Thuộc tính | Nội dung |
|---|---|
| Test case | Mở hồ sơ cá nhân sau khi đăng nhập |
| Related Use case | UC-03 – Xem và cập nhật hồ sơ cá nhân |
| Context | Tài khoản nhân viên đang hoạt động và đã đăng nhập. |
| Input Data | Yêu cầu mở hồ sơ của tài khoản đang sử dụng. |
| Expected Output | Màn hình hồ sơ hiển thị đúng họ tên, email và vai trò của tài khoản đang đăng nhập; email không sửa được. |
| Test steps | 1. Đăng nhập bằng tài khoản nhân viên.<br>2. Bấm thẻ nhân viên ở thanh bên để mở Hồ sơ của tôi.<br>3. Đối chiếu thông tin hiển thị với tài khoản. |
| Actual Output | Màn hình “Hồ sơ của tôi” hiển thị họ tên “Nguyễn Văn An”, email “agent1@clarune.vn”, vai trò Nhân viên hỗ trợ và ngày tham gia.<br>Email kèm ghi chú không thay đổi được. |
| Result | Passed |

![Hình 16. Hồ sơ hiển thị đúng thông tin nhân viên và trường email chỉ đọc](evidence/TC-16.jpg)

*Hình 16. Hồ sơ hiển thị đúng thông tin nhân viên và trường email chỉ đọc.*

### 3.2.17. Test case 17

| Thuộc tính | Nội dung |
|---|---|
| Test case | Cập nhật họ tên trong hồ sơ |
| Related Use case | UC-03 – Xem và cập nhật hồ sơ cá nhân |
| Context | Khách hàng đã đăng nhập, hồ sơ đang có họ tên ban đầu. |
| Input Data | Họ tên mới “Nguyễn Minh Khang”. |
| Expected Output | Hệ thống lưu họ tên mới và trả thông tin hồ sơ đã cập nhật. |
| Test steps | 1. Gửi thay đổi họ tên từ tài khoản đang đăng nhập.<br>2. Kiểm tra hồ sơ được trả về. |
| Actual Output | Cập nhật thành công.<br>Họ tên mới trong hồ sơ là “Nguyễn Minh Khang”. |
| Result | Passed |

![Hình 17.1. Họ tên trong hồ sơ trước khi cập nhật (trái) · Hình 17.2. Họ tên mới sau khi lưu thay đổi (phải)](evidence/TC-17-hai-anh.jpg)

*Hình 17.1. Họ tên trong hồ sơ trước khi cập nhật (trái).*

*Hình 17.2. Họ tên mới sau khi lưu thay đổi (phải).*

### 3.2.18. Test case 18

| Thuộc tính | Nội dung |
|---|---|
| Test case | Đổi mật khẩu với mật khẩu hiện tại sai |
| Related Use case | UC-03 – Xem và cập nhật hồ sơ cá nhân |
| Context | Khách hàng đã đăng nhập và có mật khẩu hiện tại đã biết. |
| Input Data | Mật khẩu hiện tại nhập sai. Mật khẩu mới và xác nhận giống nhau. |
| Expected Output | Hệ thống từ chối yêu cầu đổi mật khẩu. |
| Test steps | 1. Gửi yêu cầu đổi mật khẩu với mật khẩu hiện tại sai.<br>2. Kiểm tra kết quả. |
| Actual Output | Hệ thống từ chối vì mật khẩu hiện tại không đúng. Khách hàng vẫn đăng nhập được bằng mật khẩu cũ. |
| Result | Passed |

![Hình 18. Hồ sơ khách hàng sau khi đăng nhập lại bằng mật khẩu cũ, sau khi yêu cầu đổi mật khẩu bị từ chối](evidence/TC-18-giao-dien.jpg)

*Hình 18. Hồ sơ khách hàng sau khi đăng nhập lại bằng mật khẩu cũ, sau khi yêu cầu đổi mật khẩu bị từ chối.*

### 3.2.19. Test case 19

| Thuộc tính | Nội dung |
|---|---|
| Test case | Đổi mật khẩu hợp lệ và đăng nhập lại |
| Related Use case | UC-03 – Xem và cập nhật hồ sơ cá nhân |
| Context | Khách hàng đã đăng nhập và biết mật khẩu hiện tại. |
| Input Data | Mật khẩu hiện tại đúng. Mật khẩu mới và phần xác nhận giống nhau. |
| Expected Output | Hệ thống chấp nhận đổi mật khẩu. Khách hàng đăng nhập được bằng mật khẩu mới. |
| Test steps | 1. Gửi thông tin đổi mật khẩu hợp lệ.<br>2. Thực hiện một lần đăng nhập bằng mật khẩu mới. |
| Actual Output | Đổi mật khẩu thành công.<br>Lần đăng nhập bằng mật khẩu mới được chấp nhận. |
| Result | Passed |

![Hình 19. Hồ sơ khách hàng sau khi đăng nhập lại bằng mật khẩu mới](evidence/TC-19-giao-dien.jpg)

*Hình 19. Hồ sơ khách hàng sau khi đăng nhập lại bằng mật khẩu mới.*

### 3.2.20. Test case 20

| Thuộc tính | Nội dung |
|---|---|
| Test case | Phiên cũ sau khi đổi mật khẩu |
| Related Use case | UC-03 – Xem và cập nhật hồ sơ cá nhân |
| Context | Khách hàng có phiên đang hoạt động trước khi đổi mật khẩu. |
| Input Data | Đổi mật khẩu hợp lệ rồi thử làm mới phiên đã có trước đó. |
| Expected Output | Hệ thống không cho gia hạn phiên cũ. |
| Test steps | 1. Ghi nhận thông tin phiên trước khi đổi mật khẩu.<br>2. Đổi mật khẩu.<br>3. Yêu cầu làm mới phiên trước đó. |
| Actual Output | Lần làm mới bị từ chối vì phiên cũ đã bị thu hồi. |
| Result | Passed |

![Hình 20. Chrome Network ghi nhận yêu cầu gia hạn phiên cũ bị từ chối sau khi đổi mật khẩu](evidence/TC-20-inspect-network.png)

*Hình 20. Chrome Network ghi nhận yêu cầu gia hạn phiên cũ bị từ chối sau khi đổi mật khẩu.*

### 3.2.21. Test case 21

| Thuộc tính | Nội dung |
|---|---|
| Test case | Quản trị viên tạo tài khoản nhân viên |
| Related Use case | UC-04 – Quản lý tài khoản Agent |
| Context | Quản trị viên đang hoạt động và đã đăng nhập. Email nhân viên chưa được sử dụng. |
| Input Data | Họ tên, email mới và mật khẩu hợp lệ cho một nhân viên hỗ trợ. |
| Expected Output | Hệ thống tạo tài khoản nhân viên. Người được cấp tài khoản đăng nhập được bằng thông tin vừa tạo. |
| Test steps | 1. Tạo nhân viên bằng tài khoản quản trị.<br>2. Thực hiện đăng nhập bằng tài khoản vừa được cấp. |
| Actual Output | Tài khoản được tạo.<br>Nhân viên đăng nhập thành công bằng thông tin mới. |
| Result | Passed |

![Hình 21.1. Tài khoản mới xuất hiện trong danh sách nhân viên (trái) · Hình 21.2. Hồ sơ của nhân viên sau khi đăng nhập bằng tài khoản mới (phải)](evidence/TC-21-hai-anh.jpg)

*Hình 21.1. Tài khoản mới xuất hiện trong danh sách nhân viên (trái).*

*Hình 21.2. Hồ sơ của nhân viên sau khi đăng nhập bằng tài khoản mới (phải).*

### 3.2.22. Test case 22

| Thuộc tính | Nội dung |
|---|---|
| Test case | Tạo nhân viên với mật khẩu chỉ có chữ số |
| Related Use case | UC-04 – Quản lý tài khoản Agent |
| Context | Quản trị viên đã đăng nhập. Họ tên và email hợp lệ. |
| Input Data | Mật khẩu gồm 8 chữ số, không có chữ cái hoặc ký tự khác. |
| Expected Output | Hệ thống từ chối vì mật khẩu không đáp ứng yêu cầu. |
| Test steps | 1. Chuẩn bị thông tin nhân viên với mật khẩu chỉ có chữ số.<br>2. Gửi yêu cầu tạo và kiểm tra phản hồi. |
| Actual Output | Yêu cầu tạo tài khoản bị từ chối. |
| Result | Passed |

![Hình 22. Biểu mẫu từ chối mật khẩu chỉ gồm tám chữ số](evidence/TC-22.jpg)

*Hình 22. Biểu mẫu từ chối mật khẩu chỉ gồm tám chữ số.*

### 3.2.23. Test case 23

| Thuộc tính | Nội dung |
|---|---|
| Test case | Kiểm tra quyền mở danh sách nhân viên |
| Related Use case | UC-04 – Quản lý tài khoản Agent |
| Context | Có tài khoản khách hàng, nhân viên và quản trị viên đang hoạt động. |
| Input Data | Cùng yêu cầu xem danh sách quản lý nhân viên được gửi bằng ba vai trò. |
| Expected Output | Quản trị viên mở được danh sách. Khách hàng và nhân viên bị từ chối. |
| Test steps | 1. Gửi lần lượt yêu cầu bằng ba tài khoản.<br>2. So sánh kết quả theo vai trò. |
| Actual Output | Danh sách mở được với quyền quản trị. Hai vai trò còn lại đều bị từ chối. |
| Result | Passed |

![Hình 23.1. Quản trị viên mở được danh sách nhân viên](evidence/TC-23-admin.jpg)

*Hình 23.1. Quản trị viên mở được danh sách nhân viên.*

![Hình 23.2. Giao diện của nhân viên hỗ trợ (trái) · Hình 23.3. Giao diện của khách hàng (phải)](evidence/TC-23-vai-tro.jpg)

*Hình 23.2. Giao diện của nhân viên hỗ trợ (trái).*

*Hình 23.3. Giao diện của khách hàng (phải).*

![Hình 23.4. Chrome Network ghi nhận HTTP 200 cho quản trị viên và HTTP 403 cho nhân viên, khách hàng](evidence/TC-23-inspect-network.png)

*Hình 23.4. Chrome Network ghi nhận HTTP 200 cho quản trị viên và HTTP 403 cho nhân viên, khách hàng.*

### 3.2.24. Test case 24

| Thuộc tính | Nội dung |
|---|---|
| Test case | Vô hiệu hóa nhân viên đang có phiên |
| Related Use case | UC-04 – Quản lý tài khoản Agent |
| Context | Nhân viên đã đăng nhập và mở được hồ sơ. Quản trị viên có quyền quản lý tài khoản. |
| Input Data | Quản trị viên vô hiệu hóa tài khoản nhân viên. Nhân viên thử mở lại hồ sơ bằng phiên đang dùng. |
| Expected Output | Tài khoản được đánh dấu vô hiệu hóa. Phiên cũ không truy cập được hồ sơ và các phiên còn hiệu lực của nhân viên bị thu hồi. |
| Test steps | 1. Mở hồ sơ trước khi vô hiệu hóa.<br>2. Vô hiệu hóa nhân viên bằng quyền quản trị.<br>3. Thử mở lại hồ sơ và kiểm tra phiên. |
| Actual Output | Hồ sơ không còn truy cập được từ phiên cũ. Không còn phiên nào của tài khoản đó đang hoạt động. |
| Result | Passed |

![Hình 24.1. Nhân viên mở được hồ sơ trước khi bị vô hiệu hóa (trái) · Hình 24.2. Ứng dụng kết thúc phiên và đưa nhân viên về màn hình đăng nhập (phải)](evidence/TC-24-hai-anh.jpg)

*Hình 24.1. Nhân viên mở được hồ sơ trước khi bị vô hiệu hóa (trái).*

*Hình 24.2. Ứng dụng kết thúc phiên và đưa nhân viên về màn hình đăng nhập (phải).*

![Hình 24.3. Danh sách quản trị ghi nhận tài khoản nhân viên đã bị vô hiệu hóa](evidence/TC-24-admin.jpg)

*Hình 24.3. Danh sách quản trị ghi nhận tài khoản nhân viên đã bị vô hiệu hóa.*

### 3.2.25. Test case 25

| Thuộc tính | Nội dung |
|---|---|
| Test case | Xem trạng thái khóa và mở khóa nhân viên |
| Related Use case | UC-04 – Quản lý tài khoản Agent |
| Context | Tài khoản nhân viên bị khóa tạm thời sau năm lần nhập sai mật khẩu. Quản trị viên đã đăng nhập. |
| Input Data | Danh sách nhân viên và yêu cầu mở khóa cho tài khoản đó. |
| Expected Output | Danh sách cho biết tài khoản đang bị khóa và thời hạn khóa. Sau khi mở khóa, hai thông tin này được cập nhật. |
| Test steps | 1. Đọc trạng thái nhân viên trong danh sách.<br>2. Thực hiện mở khóa với quyền quản trị.<br>3. Đọc lại trạng thái và thời hạn khóa. |
| Actual Output | Trước thao tác, danh sách đánh dấu đang khóa và có thời hạn khóa. Sau thao tác, tài khoản không còn bị đánh dấu khóa và thời hạn được xóa. |
| Result | Passed |

![Hình 25.1. Danh sách hiển thị trạng thái Tạm khóa và giờ tự mở (trái) · Hình 25.2. Tài khoản trở lại trạng thái Hoạt động sau khi mở khóa (phải)](evidence/TC-25-hai-anh.jpg)

*Hình 25.1. Danh sách hiển thị trạng thái Tạm khóa và giờ tự mở (trái).*

*Hình 25.2. Tài khoản trở lại trạng thái Hoạt động sau khi mở khóa (phải).*

![Hình 25.3. Thông báo tạm khóa sau lần nhập sai mật khẩu thứ năm](evidence/TC-25-login.jpg)

*Hình 25.3. Thông báo tạm khóa sau lần nhập sai mật khẩu thứ năm.*
