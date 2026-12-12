# Frontend Clarune — React, TypeScript và Vite

Repo dùng Vite/React/TypeScript/Tailwind. Luồng đăng nhập và các màn Knowledge hiện gọi API qua `src/lib/apiClient.ts`; một số màn prototype khác vẫn dùng dữ liệu trong `src/mock/data.ts`. Role switch của prototype không phải kiểm soát truy cập; quyền thực tế do backend kiểm tra từ JWT.

03–08/11 hoàn thiện mockup/tài liệu Template 1; cài đặt API/adapter và UI P0 từ **09–22/11**. Dùng giao diện hiện có làm đầu vào; không viết lại toàn bộ chỉ để giống mockup.

Các script đang khai báo trong package.json:

```bash
npm ci
npm run dev
npm run build
```

`npm run build` kiểm tra TypeScript và tạo bản Vite production. Knowledge có script kiểm thử trình duyệt `npm run test:knowledge` bên dưới; chưa có script lint riêng.

## Knowledge Base · SCRUM-37

Đăng nhập backend rồi chọn **Kho chính sách**. Agent tìm kiếm và đọc tài liệu READY đã công bố. Admin có thêm sổ tài liệu, tải PDF/TXT/MD thật tối đa 10 MiB (10.485.760 byte), công bố, thử lại và xác nhận lưu trữ. Hai cột Xử lý/Công bố tách biệt; tài liệu ARCHIVED hiển thị **Sẵn sàng / ĐÃ LƯU TRỮ** theo Template 2.

Upload trả 202; màn chi tiết và sổ có tài liệu chờ xử lý tự cập nhật tuần tự mỗi 2 giây, tối đa 60 lượt rồi cho kiểm tra thủ công. Rời màn hủy request đọc và timer; write đang gửi bị khóa thao tác trùng. Phân trang sổ 7 tài liệu, chi tiết 4 đoạn; kết quả search có `chunkIndex` để mở đúng trang đoạn. Không có thao tác tự công bố sau upload hoặc hủy công bố bằng toggle.

Chạy kiểm thử HTTP fixture trên Chromium từ `frontend/`:

```bash
npm ci
npx playwright install chromium
npm run test:knowledge
```

Playwright tự khởi động Vite tại `http://127.0.0.1:4173`. Fixture mô phỏng HTTP để kiểm tra UI, không xác nhận DB/quyền thật. Các ca kiểm tra gồm hai trục trạng thái, phân trang, upload sai định dạng/rỗng/quá giới hạn, đúng biên 10 MiB, giữ form khi lỗi server, chống gửi trùng, quyền hiển thị Agent, source vừa archive, response cũ, nội dung HTML không được thực thi, PDF scan/retry, dừng polling và màn mobile. Kết quả, ảnh chụp và trace lỗi nằm trong `test-results/` đã được gitignore.

Có thêm hai ca dùng backend thật tại `tests/knowledge/real-api.spec.ts`. Chỉ chạy trên DB test riêng ở chế độ `AI_MODE=mock`, kho vector sạch, backend đã khởi động và tài khoản Admin đã sẵn sàng. Ca đầu tạo một Agent và upload/công bố/lưu trữ tệp TXT chứa một đoạn nguyên văn từ corpus bảo hành iPhone. Ca thứ hai upload toàn bộ `bao-hanh-iphone-apple.md` qua UI, kiểm tra READY/unpublished, công bố, truy vấn chính xác qua HTTP API, đọc nguồn và archive. Cấu hình backend `CORS_ALLOWED_ORIGINS=http://127.0.0.1:4173` cho origin kiểm thử; giữ cấu hình origin phát triển khi chạy ứng dụng ở cổng 5173.

```bash
# Cung cấp tài khoản Admin của DB test qua biến môi trường, không ghi mật khẩu vào repo.
export KNOWLEDGE_SMOKE_EMAIL
export KNOWLEDGE_SMOKE_PASSWORD
# Tài khoản Customer đã xác minh trên DB test, dùng cho các ca phiếu.
export TICKET_SMOKE_CUSTOMER_EMAIL
export TICKET_SMOKE_CUSTOMER_PASSWORD
KNOWLEDGE_REAL_API=1 VITE_BACKEND_PROXY_TARGET=http://127.0.0.1:8080 npm run test:knowledge
```

Các ca API thật xác minh đăng nhập Admin/Agent, upload 202, worker READY chưa công bố, công bố thủ công, Agent tìm và đọc đúng đoạn, archive giữ đoạn và tìm kiếm sau archive rỗng. Query dùng chính nội dung đoạn để kiểm chứng luồng với mock embedding; query MD có xuống dòng được gửi qua HTTP API vì input một dòng loại ký tự xuống dòng. Chất lượng tìm kiếm ngữ nghĩa cần bộ đánh giá live riêng. Test thường và test API thật được chọn tách nhau bởi `KNOWLEDGE_REAL_API`, không suy PASS cho ca chưa chạy. Ma trận TC-KB-01..07, kết quả backend và hợp đồng bàn giao ở [hồ sơ SCRUM-37](../docs/testing/2026-12-06-scrum-37-handoff.md).

| Phần việc | Owner | Hợp đồng cần theo |
|---|---|---|
| Auth/profile/Agent management và Axios session | Bình | Principal server-side, cookie/CSRF, access memory, single-flight refresh |
| Ticket/Customer UI | Gia Phúc | subject/body/visibility, đủ WAITING_CUSTOMER, priority LOW/NORMAL/HIGH |
| Knowledge UI | Lãm | document UPLOADED/PROCESSING/READY/FAILED/ARCHIVED, published boolean; PENDING chỉ là job |
| AI panel/citations/provider errors | Quý Phúc | id/status/suggestedText nullable, sourceId là chunk UUID; không coi confidence mock là xác suất đúng |
| CI build frontend/backend | Quý Phúc | Từng owner cung cấp lệnh, Bình review |

Chi tiết API DTO, mẫu lỗi, mapping view model và tests ở [MVP_CONTRACTS Mục 8](../reports/MVP_CONTRACTS.md) và [SRS Mục 11](../reports/SRS-master.md). Types/fixtures hiện có còn thiếu state và khác naming; mỗi owner sửa trong task tích hợp module mình từ 09/11, không tự thay API cho khớp mock. Tạo DTO API và adapter rõ ràng, không truyền sender/role từ browser làm nguồn quyền. Loading/error/empty/disabled cần thể hiện cả trong mockup lẫn UI.

Analytics UI có sẵn chỉ là prototype P1; không tạo cam kết backend Analytics trước 22/11. Auth thật, download nguồn và mọi endpoint cần kiểm tra quyền ở backend. Nút Send khóa khi đang gửi nhưng server vẫn phải chống double-send.
