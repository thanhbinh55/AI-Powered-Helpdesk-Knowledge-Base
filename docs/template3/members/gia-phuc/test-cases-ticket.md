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
