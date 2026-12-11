# Ghi chú phát triển sau MVP

## Cho phép sửa và cải thiện phân loại phiếu

Hiện tại, hệ thống tự gán một trong bảy nhãn khi khách tạo phiếu. Danh mục trộn loại thiết bị như `TV` với loại yêu cầu như `Bảo hành`. Nhân viên và quản trị viên chưa có chức năng sửa nhãn, nên một phiếu TV bị gán `Khác` sẽ giữ nhãn đó. [Logic phân loại](../../backend/src/main/java/vn/edu/hcmus/helpdesk/ticket/application/TicketTriage.java)

- **Ưu tiên cho phép sửa nhãn.** Nhân viên phụ trách và quản trị viên có thể sửa phân loại do AI gán khi xử lý phiếu.
- **Tách thiết bị và loại yêu cầu.** Một phiếu có thể đồng thời mang giá trị `TV` ở trường **Thiết bị** và `Bảo hành` ở trường **Loại yêu cầu**.
- **Dùng dữ liệu để mở rộng danh mục.** Theo dõi tỷ lệ phiếu vào nhóm `Khác` và số lần nhân viên sửa nhãn. Xem các trường hợp lặp lại nhiều để bổ sung nhóm phù hợp.
