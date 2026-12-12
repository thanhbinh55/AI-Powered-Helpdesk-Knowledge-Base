# Báo cáo sử dụng AI — Template 3

Nhóm 04 · Nhập môn Công nghệ phần mềm (CS10014) · Trường Đại học Khoa học tự nhiên, ĐHQG-HCM

**Dự án** · Clarune — AI-Powered Helpdesk & Knowledge Base

## 1. Nguyên tắc minh bạch và kiểm chứng trong Template 3

Nhóm sử dụng trợ lý lập trình trong quá trình triển khai MVP, chuẩn bị kịch bản kiểm thử, đối chiếu kết quả và trình bày minh chứng. Yêu cầu được tóm lược từ nhật ký, đã lược bỏ thông tin nhạy cảm. Báo cáo ghi tên công cụ và phiên bản mô hình khi nhật ký có thông tin, đồng thời phân biệt mô hình hỗ trợ làm việc với dịch vụ AI của Clarune được kiểm thử.

Kết quả của một ca được đối chiếu với điều kiện ban đầu, thao tác thực hiện và dữ liệu quan sát được. Ảnh giao diện thể hiện thông tin người dùng nhìn thấy. Với mã phản hồi, thay đổi quyền truy cập hoặc thao tác đồng thời, nhóm đối chiếu thêm qua API, lịch sử phiếu hoặc kiểm thử tích hợp. Các tình huống chủ động tạo lỗi được ghi rõ trong đặc tả.

## 2. Nhật ký sử dụng AI theo thành viên

| Thành viên | Phạm vi đặc tả cuối cùng | Nguồn đối chiếu |
| --- | --- | --- |
| Ngô Viết Thanh Bình | Tài khoản và phiên làm việc (ca 1–25) | [Nhật ký cá nhân](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/binh.md) |
| Nguyễn Đức Lãm | Kho tri thức (ca 56–80) | [Nhật ký cá nhân](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/lam.md) |
| Phan Gia Phúc | Quản lý phiếu hỗ trợ (ca 31–55) | [Nhật ký cá nhân](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/gia-phuc.md) |
| Lê Quý Phúc | Tạo phiếu, trợ lý AI và các tình huống bổ sung (ca 26–30, 81–106) | [Nhật ký cá nhân](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/quy-phuc.md) |

### 2.1. Ngô Viết Thanh Bình — 24120269

[Nhật ký cá nhân](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/binh.md) · [Hồ sơ bàn giao tại PR #53](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/pull/53)

| Mã phiên | Thời gian | Thành viên | Công cụ và mô hình | Nội dung công việc | Minh chứng |
| --- | --- | --- | --- | --- | --- |
| T3-BINH-01 | 10/12/2026 | Ngô Viết Thanh Bình (`24120269`) | OpenAI Codex, Google Docs | Xây dựng kế hoạch và danh mục ca | [Nhật ký phiên](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/binh.md#L54) |
| T3-BINH-02 | 10/12/2026 | Ngô Viết Thanh Bình (`24120269`) | OpenAI Codex, Jira Cloud | Phân công rà soát | [Nhật ký phiên](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/binh.md#L64) |
| T3-BINH-03 | 11/12/2026 | Ngô Viết Thanh Bình (`24120269`) | OpenAI Codex, Chromium | Đăng ký, đăng nhập và hồ sơ | [Nhật ký phiên](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/binh.md#L74) |
| T3-BINH-04 | 11/12/2026 | Ngô Viết Thanh Bình (`24120269`) | OpenAI Codex, Chromium, API Clarune | Đổi mật khẩu và quản lý nhân viên | [Nhật ký phiên](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/binh.md#L84) |
| T3-BINH-05 | 11/12/2026 | Ngô Viết Thanh Bình (`24120269`) | OpenAI Codex, Chromium, Chrome DevTools | Gia hạn phiên và khôi phục kết nối | [Nhật ký phiên](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/binh.md#L94) |
| T3-BINH-06 | 11/12/2026 | Ngô Viết Thanh Bình (`24120269`) | OpenAI Codex, Chromium, Google Docs | Minh chứng và bố cục | [Nhật ký phiên](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/binh.md#L104) |
| T3-BINH-07 | 11/12/2026 | Ngô Viết Thanh Bình (`24120269`) | OpenAI Codex, Google Docs, Git | Bàn giao ca 1–25 | [Nhật ký phiên](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/binh.md#L114) |
| T3-BINH-08 | 10/12/2026 | Ngô Viết Thanh Bình (`24120269`) | OpenAI Codex, Render, API Clarune, Playwright | Thông báo khóa tài khoản | [Nhật ký phiên](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/binh.md#L124) |
| T3-BINH-09 | 10/12/2026 | Ngô Viết Thanh Bình (`24120269`) | OpenAI Codex, Docker, Render, Supabase, Git | Chuẩn bị môi trường triển khai | [Nhật ký phiên](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/binh.md#L134) |

<a id="t3-binh-01"></a>

#### Phiên T3-BINH-01 — Xây dựng kế hoạch và danh mục ca

- **Thời gian** — 10/12/2026.
- **Tác giả chịu trách nhiệm** — Ngô Viết Thanh Bình (`24120269`).
- **Công cụ và mô hình** — OpenAI Codex, Google Docs.
- **Yêu cầu đã khử dữ liệu nhạy cảm** — Bình yêu cầu đối chiếu Template 0–2, hoàn thiện các chức năng còn thiếu và sắp xếp các ca theo hành trình sử dụng.
- **Phần AI hỗ trợ** — Sắp xếp các ca theo luồng sử dụng và đồng bộ danh mục với đặc tả.
- **Kiểm chứng và hiệu chỉnh** — Bình rà lại thứ tự và yêu cầu đối chiếu từng kết quả với đúng lượt chạy. Codex đưa đăng ký lên trước đăng nhập, chuẩn hóa tên ca và chỉ dùng Passed hoặc Failed trong ô Result. Bình yêu cầu tách điều kiện của từng lượt chạy khỏi ô kết quả.
- **Minh chứng** — [Nhật ký phiên](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/binh.md#L54)

<a id="t3-binh-02"></a>

#### Phiên T3-BINH-02 — Phân công rà soát

- **Thời gian** — 10/12/2026.
- **Tác giả chịu trách nhiệm** — Ngô Viết Thanh Bình (`24120269`).
- **Công cụ và mô hình** — OpenAI Codex, Jira Cloud.
- **Yêu cầu đã khử dữ liệu nhạy cảm** — Bình yêu cầu chia 96 ca ban đầu cho bốn người và tạo một nhiệm vụ Jira cho mỗi người.
- **Phần AI hỗ trợ** — Lập bốn nhiệm vụ SCRUM-71 đến SCRUM-74 và ghi phạm vi, minh chứng cần có.
- **Kiểm chứng và hiệu chỉnh** — Bình xác nhận cách chia nhiệm vụ và liên kết tài liệu. Mười ca bổ sung sau đó được ghi trong hồ sơ của Lê Quý Phúc. Phạm vi ban đầu lần lượt là 25, 25, 25 và 21 ca. Codex đối chiếu phân công và liên kết Google Docs theo yêu cầu của Bình. Mười ca 97–106 thuộc phần bổ sung sau đó.
- **Minh chứng** — [Nhật ký phiên](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/binh.md#L64)

<a id="t3-binh-03"></a>

#### Phiên T3-BINH-03 — Đăng ký, đăng nhập và hồ sơ

- **Thời gian** — 11/12/2026.
- **Tác giả chịu trách nhiệm** — Ngô Viết Thanh Bình (`24120269`).
- **Công cụ và mô hình** — OpenAI Codex, Chromium.
- **Yêu cầu đã khử dữ liệu nhạy cảm** — Bình yêu cầu dùng đúng dữ liệu trong đặc tả và phân biệt lỗi chức năng với dữ liệu đã tồn tại.
- **Phần AI hỗ trợ** — Chạy các ca trên biểu mẫu, ghi nhận phản hồi và chụp ảnh ở kích thước 1440 × 900.
- **Kiểm chứng và hiệu chỉnh** — Bình phát hiện email thử và tỷ lệ khung hình chưa đúng. Nhóm đồng bộ dữ liệu rồi chạy lại, phân biệt email đã tồn tại với lỗi của chức năng đăng ký. Bình phát hiện địa chỉ email ở lượt đầu khác đặc tả. Sau khi chọn cập nhật dữ liệu thử, Codex đồng bộ ca 1–3 và chạy lại, đồng thời chụp minh chứng ở khung 1440 × 900.
- **Minh chứng** — [Nhật ký phiên](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/binh.md#L74)

<a id="t3-binh-04"></a>

#### Phiên T3-BINH-04 — Đổi mật khẩu và quản lý nhân viên

- **Thời gian** — 11/12/2026.
- **Tác giả chịu trách nhiệm** — Ngô Viết Thanh Bình (`24120269`).
- **Công cụ và mô hình** — OpenAI Codex, Chromium, API Clarune.
- **Yêu cầu đã khử dữ liệu nhạy cảm** — Bình yêu cầu kiểm tra quyền theo vai trò, trạng thái tài khoản và hiệu lực phiên khi đổi mật khẩu.
- **Phần AI hỗ trợ** — Thao tác trên tài khoản thử, đối chiếu quyền mở danh sách nhân viên và khả năng đăng nhập lại.
- **Kiểm chứng và hiệu chỉnh** — Bình xác nhận tài khoản dùng riêng cho thử nghiệm. Phản hồi và trạng thái trước, sau thao tác được đối chiếu theo từng vai trò. Nhóm dùng tài khoản nhân viên thử riêng do Bình xác nhận. Codex so sánh kết quả trước và sau khi vô hiệu hóa, khóa hoặc mở khóa và kiểm tra lại quyền truy cập.
- **Minh chứng** — [Nhật ký phiên](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/binh.md#L84)

<a id="t3-binh-05"></a>

#### Phiên T3-BINH-05 — Gia hạn phiên và khôi phục kết nối

- **Thời gian** — 11/12/2026.
- **Tác giả chịu trách nhiệm** — Ngô Viết Thanh Bình (`24120269`).
- **Công cụ và mô hình** — OpenAI Codex, Chromium, Chrome DevTools.
- **Yêu cầu đã khử dữ liệu nhạy cảm** — Bình yêu cầu chạy trên bản triển khai và chụp DevTools khi ca cần xác nhận mã HTTP.
- **Phần AI hỗ trợ** — Theo dõi yêu cầu gia hạn, sự kiện vô hiệu hóa và thao tác Thử lại sau khi trình duyệt mất kết nối.
- **Kiểm chứng và hiệu chỉnh** — Ca 13 dùng phiên đã hết hạn. Ca 14 ghi nhận việc vô hiệu hóa tài khoản trong phiên đang mở. Ở ca 15, ứng dụng tải lại danh sách sau khi kết nối được khôi phục. Codex chờ phiên thật hết hạn ở ca 13, quan sát tác động của việc vô hiệu hóa tài khoản ở ca 14 và giới hạn việc mất kết nối ở ca 15 trong trình duyệt thử.
- **Minh chứng** — [Nhật ký phiên](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/binh.md#L94)

<a id="t3-binh-06"></a>

#### Phiên T3-BINH-06 — Minh chứng và bố cục

- **Thời gian** — 11/12/2026.
- **Tác giả chịu trách nhiệm** — Ngô Viết Thanh Bình (`24120269`).
- **Công cụ và mô hình** — OpenAI Codex, Chromium, Google Docs.
- **Yêu cầu đã khử dữ liệu nhạy cảm** — Bình yêu cầu thay ảnh ca 18–19, căn giữa ảnh và chú thích, đồng thời xử lý khoảng trắng và số mục.
- **Phần AI hỗ trợ** — Ghép ảnh với chú thích và kiểm tra bản xuất PDF.
- **Kiểm chứng và hiệu chỉnh** — Bình chỉ ra khoảng trắng và số mục thừa. Ở ca 18, ảnh thể hiện lần đăng nhập lại, còn việc từ chối đổi mật khẩu được xác nhận qua phản hồi hệ thống. Ở ca 18, ảnh đăng nhập lại bằng mật khẩu cũ và phản hồi API bổ trợ nhau để chứng minh yêu cầu đổi mật khẩu đã bị từ chối.
- **Minh chứng** — [Nhật ký phiên](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/binh.md#L104)

<a id="t3-binh-07"></a>

#### Phiên T3-BINH-07 — Bàn giao ca 1–25

- **Thời gian** — 11/12/2026.
- **Tác giả chịu trách nhiệm** — Ngô Viết Thanh Bình (`24120269`).
- **Công cụ và mô hình** — OpenAI Codex, Google Docs, Git.
- **Yêu cầu đã khử dữ liệu nhạy cảm** — Bình yêu cầu xuất phần phụ trách sang Markdown và kèm nhật ký sử dụng AI theo cách trình bày của Template 2.
- **Phần AI hỗ trợ** — Trích 25 bảng đặc tả, liên kết ảnh tương đối và đối chiếu chú thích.
- **Kiểm chứng và hiệu chỉnh** — Codex đối chiếu số thứ tự, trường Result và ảnh theo từng ca theo yêu cầu của Bình. Codex đối chiếu đủ 25 đặc tả, số thứ tự, ô Result, tệp ảnh và chú thích với tài liệu nhóm trước khi bàn giao.
- **Minh chứng** — [Nhật ký phiên](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/binh.md#L114)

<a id="t3-binh-08"></a>

#### Phiên T3-BINH-08 — Thông báo khóa tài khoản

- **Thời gian** — 10/12/2026.
- **Tác giả chịu trách nhiệm** — Ngô Viết Thanh Bình (`24120269`).
- **Công cụ và mô hình** — OpenAI Codex, Render, API Clarune, Playwright.
- **Yêu cầu đã khử dữ liệu nhạy cảm** — Bình yêu cầu kiểm tra thông báo tại lần nhập sai thứ năm trên Render và đồng bộ giao diện theo API.
- **Phần AI hỗ trợ** — Đối chiếu mã phản hồi và nội dung hiển thị, bổ sung kiểm thử hồi quy.
- **Kiểm chứng và hiệu chỉnh** — Trên Render, lần nhập sai thứ năm trả HTTP 423. Bản sửa được đối chiếu bằng 12 ca kiểm thử phía máy chủ và 8 ca Playwright cục bộ. Bốn lần đầu API trả HTTP 401. Lần thứ năm trả HTTP 423. Bình yêu cầu để giao diện dùng câu báo lỗi từ API. Luồng sau sửa được kiểm tra cục bộ ở hai độ rộng màn hình.
- **Minh chứng** — [Nhật ký phiên](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/binh.md#L124)

<a id="t3-binh-09"></a>

#### Phiên T3-BINH-09 — Chuẩn bị môi trường triển khai

- **Thời gian** — 10/12/2026.
- **Tác giả chịu trách nhiệm** — Ngô Viết Thanh Bình (`24120269`).
- **Công cụ và mô hình** — OpenAI Codex, Docker, Render, Supabase, Git.
- **Yêu cầu đã khử dữ liệu nhạy cảm** — Bình yêu cầu bổ sung Dockerfile, kiểm tra bản đóng gói và dùng kết nối Supabase hiện tại cho triển khai Render.
- **Phần AI hỗ trợ** — Hỗ trợ cấu hình đóng gói ứng dụng, kết nối PostgreSQL và triển khai Render.
- **Kiểm chứng và hiệu chỉnh** — Bản đóng gói được chạy thử với PostgreSQL và pgvector. Nhóm kiểm tra đăng nhập, gia hạn phiên và tải tài liệu trước khi đối chiếu ứng dụng trên Render. Codex chạy thử bản Linux amd64 với PostgreSQL 16 và pgvector, kiểm tra tải giao diện, đăng nhập, gia hạn phiên và tải tài liệu.
- **Minh chứng** — [Nhật ký phiên](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/binh.md#L134)

### 2.2. Nguyễn Đức Lãm — 24120083

[Nhật ký cá nhân](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/lam.md) · [Hồ sơ bàn giao tại PR #56](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/pull/56)

| Mã phiên | Thời gian | Thành viên | Công cụ và mô hình | Nội dung công việc | Minh chứng |
| --- | --- | --- | --- | --- | --- |
| T3-LAM-01 | 07/12/2026 | Nguyễn Đức Lãm (`24120083`) | OpenAI Codex | Nghiệm thu tải lên và xử lý tài liệu (SCRUM-47) | [Nhật ký phiên](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/lam.md#L107) |
| T3-LAM-02 | 09/12/2026 | Nguyễn Đức Lãm (`24120083`) | OpenAI Codex | Kiểm thử tích hợp soạn bài và tra cứu (SCRUM-69) | [Nhật ký phiên](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/lam.md#L13) |
| T3-LAM-03 | 12/12/2026 | Nguyễn Đức Lãm (`24120083`) | OpenAI Codex, Playwright và API Clarune | SCRUM-73 · Tải lên, công bố, tra cứu và đánh giá tài liệu | [Nhật ký phiên](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/lam.md#L3) · [Đặc tả và ảnh của Lãm](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/commit/7eb340bf2946c60ce5f551d63e2940d05ca24b38) · [Tích hợp vào báo cáo](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/commit/c440fad547b0b65024f87f3661746cc168a977ac) |

<a id="t3-lam-01"></a>

#### Phiên T3-LAM-01 — Nghiệm thu tải lên và xử lý tài liệu (SCRUM-47)

- **Thời gian** — 07/12/2026.
- **Tác giả chịu trách nhiệm** — Nguyễn Đức Lãm (`24120083`).
- **Công cụ và mô hình** — OpenAI Codex.
- **Yêu cầu đã khử dữ liệu nhạy cảm** — Chạy bộ kiểm thử và tổng hợp bằng chứng cho TC-KB-01 đến TC-KB-07.
- **Phần AI hỗ trợ** — Codex lập ma trận điều kiện, kết quả và minh chứng, đồng thời làm rõ khác biệt giữa lỗi định dạng HTTP 415 và PDF ảnh quét được tiếp nhận rồi thất bại khi xử lý.
- **Kiểm chứng và hiệu chỉnh** — Codex đối chiếu 136/136 kiểm thử Maven trong 22 bộ và một ca Playwright với phản hồi 415 giả lập. Công cụ kiểm tra trên PostgreSQL và pgvector với mô hình nhúng mô phỏng.
- **Minh chứng** — [Nhật ký phiên](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/lam.md#L107)

<a id="t3-lam-02"></a>

#### Phiên T3-LAM-02 — Kiểm thử tích hợp soạn bài và tra cứu (SCRUM-69)

- **Thời gian** — 09/12/2026.
- **Tác giả chịu trách nhiệm** — Nguyễn Đức Lãm (`24120083`).
- **Công cụ và mô hình** — OpenAI Codex.
- **Yêu cầu đã khử dữ liệu nhạy cảm** — Đối chiếu bản ghép PR #36 với luồng kho tri thức và xác minh trên cơ sở dữ liệu riêng.
- **Phần AI hỗ trợ** — Codex chạy thử soạn bài, công bố, đánh giá, lịch sử và lưu trữ. Công cụ cũng bổ sung ca kiểm tra tab lịch sử đối với tài liệu tải lên.
- **Kiểm chứng và hiệu chỉnh** — Nhật ký ghi Maven verify 221/221 và ba luồng chạy giao diện với API thật đạt. Các lượt này dùng mô hình nhúng mô phỏng. Bản sửa ẩn tab lịch sử được đối chiếu bằng kiểm thử dùng dữ liệu giả lập, trong lượt riêng với ba luồng API.
- **Minh chứng** — [Nhật ký phiên](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/lam.md#L13)

<a id="t3-lam-03"></a>

#### Phiên T3-LAM-03 — SCRUM-73 · Tải lên, công bố, tra cứu và đánh giá tài liệu

- **Thời gian** — 12/12/2026.
- **Tác giả chịu trách nhiệm** — Nguyễn Đức Lãm (`24120083`).
- **Công cụ và mô hình** — OpenAI Codex, Playwright và API Clarune.
- **Yêu cầu đã khử dữ liệu nhạy cảm** — Rà soát 25 ca của kho tri thức, lưu minh chứng và chuyển hồ sơ sang Markdown.
- **Phần AI hỗ trợ** — AI hỗ trợ viết kịch bản trình duyệt và API, tạo ảnh đối chiếu HTTP, JSON và chuyển các bảng kết quả.
- **Kiểm chứng và hiệu chỉnh** — Lãm bàn giao đặc tả cùng ảnh của 25 ca qua PR #56. Khi tổng hợp, Bình gắn ảnh vào từng ca và bổ sung nhật ký SCRUM-73 qua PR #57. Ở ca 57, tệp vượt 10 MiB một byte trả HTTP 413 tại môi trường cục bộ. Trên Render, kết nối bị ngắt và kho vẫn có 60 tài liệu. Ca 69 xác nhận ba đoạn nội dung còn được lưu. Ca 72 đối chiếu từ khóa có dấu và không dấu. Ca 80 được chạy lại trên bài viết chưa có đánh giá. Hồ sơ ghi riêng điều kiện cục bộ và Render ở ca 57. Ca 69 kiểm tra ba đoạn vẫn được lưu sau khi lưu trữ tài liệu. Ca 80 được chạy lại trên bài viết chưa có lượt đánh giá.
- **Minh chứng** — [Nhật ký phiên](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/lam.md#L3) · [Đặc tả và ảnh của Lãm](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/commit/7eb340bf2946c60ce5f551d63e2940d05ca24b38) · [Tích hợp vào báo cáo](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/commit/c440fad547b0b65024f87f3661746cc168a977ac)

### 2.3. Phan Gia Phúc — 24120503

[Nhật ký cá nhân](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/gia-phuc.md) · [Hồ sơ bàn giao tại PR #55](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/pull/55)

| Mã phiên | Thời gian | Thành viên | Công cụ và mô hình | Nội dung công việc | Minh chứng |
| --- | --- | --- | --- | --- | --- |
| T3-GP-01 | 03/12/2026 | Phan Gia Phúc (`24120503`) | OpenAI Codex (GPT-6) | Triển khai và kiểm tra vòng đời phiếu (SCRUM-36) | [Nhật ký phiên](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/gia-phuc.md#L35) · [`dd417f9`](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/commit/dd417f90bf3d432947051e1b310f75607bcfbb60) · [`14514dc`](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/commit/14514dc07d9759063fb43c38b31ee9b27e37d7a9) |
| T3-GP-02 | 09/12/2026 | Phan Gia Phúc (`24120503`) | OpenAI Codex (GPT-6) | Kiểm tra chi tiết phiếu theo vai trò (SCRUM-36) | [Nhật ký phiên](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/gia-phuc.md#L65) · [`f441db5`](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/commit/f441db5c111f28350b77d528ebfae12833719bef) · [`b9cf819`](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/commit/b9cf819552d2e6a827de0b825c046e75b1badb27) · [`aecca18`](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/commit/aecca1806b11bcb59e63d082ee039fe32a4c0dd0) |
| T3-GP-03 | 09/12/2026 | Phan Gia Phúc (`24120503`) | OpenAI Codex (GPT-6) | Đối chiếu bản tích hợp phiếu và trợ lý AI | [Nhật ký phiên](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/gia-phuc.md#L25) · [`46c4e01`](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/commit/46c4e01de70554331985ede7cc52e3357f8a4e4e) |
| T3-GP-04 | 10–11/12/2026 | Phan Gia Phúc (`24120503`) | OpenAI Codex (GPT-6), PostgreSQL và trình duyệt | SCRUM-53 · Quyền nhận phiếu và hai nhân viên cùng nhận phiếu | [Nhật ký phiên](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/gia-phuc.md#L85) · [Kiểm tra quyền nhận phiếu](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/commit/381f9053e5dac61916d8663d577c4d58778ba781) |
| T3-GP-05 | 12/12/2026 | Phan Gia Phúc (`24120503`) | OpenAI Codex (GPT-6), trình duyệt và DevTools trên bản triển khai cục bộ | SCRUM-72 · Đối chiếu minh chứng ca 31–55 | [Nhật ký phiên](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/gia-phuc.md#L99) · [Kết quả ca 33](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/commit/c5e26e1b1c4dc1e717e90bf9692e51e676dad0e6) · [Đặc tả đã đồng bộ](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/commit/c440fad547b0b65024f87f3661746cc168a977ac) |

<a id="t3-gp-01"></a>

#### Phiên T3-GP-01 — Triển khai và kiểm tra vòng đời phiếu (SCRUM-36)

- **Thời gian** — 03/12/2026.
- **Tác giả chịu trách nhiệm** — Phan Gia Phúc (`24120503`).
- **Công cụ và mô hình** — OpenAI Codex (GPT-6).
- **Yêu cầu đã khử dữ liệu nhạy cảm** — Triển khai UC-05 đến UC-10 và kiểm tra xung đột phiên bản cùng quyền đọc ghi chú nội bộ.
- **Phần AI hỗ trợ** — Codex hỗ trợ xây dựng màn hình và dịch vụ tạo, nhận, phân công, trao đổi và chuyển trạng thái. Phần tạo phiếu lưu phiếu, tin công khai đầu tiên và sự kiện trong một giao dịch.
- **Kiểm chứng và hiệu chỉnh** — Nhật ký ghi việc giữ mức ưu tiên mặc định NORMAL, đối chiếu cập nhật cạnh tranh qua PostgreSQL và bổ sung ca HTTP 409.
- **Minh chứng** — [Nhật ký phiên](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/gia-phuc.md#L35) · [`dd417f9`](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/commit/dd417f90bf3d432947051e1b310f75607bcfbb60) · [`14514dc`](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/commit/14514dc07d9759063fb43c38b31ee9b27e37d7a9)

<a id="t3-gp-02"></a>

#### Phiên T3-GP-02 — Kiểm tra chi tiết phiếu theo vai trò (SCRUM-36)

- **Thời gian** — 09/12/2026.
- **Tác giả chịu trách nhiệm** — Phan Gia Phúc (`24120503`).
- **Công cụ và mô hình** — OpenAI Codex (GPT-6).
- **Yêu cầu đã khử dữ liệu nhạy cảm** — Đối chiếu góp ý với bản triển khai cục bộ và kiểm tra chức năng ở màn chi tiết phiếu.
- **Phần AI hỗ trợ** — Codex bổ sung quyền xác nhận đóng phiếu cho quản trị viên, câu hỏi khi yêu cầu thêm thông tin và mốc trạng thái xen giữa các tin nhắn.
- **Kiểm chứng và hiệu chỉnh** — Gia Phúc thử cổng khách và xác nhận thanh tiến trình tự cập nhật, đồng thời chỉ ra hội thoại thiếu mốc thời gian. Codex chạy 7/7 ca PostgreSQL và 3/3 ca Edge với API giả lập.
- **Minh chứng** — [Nhật ký phiên](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/gia-phuc.md#L65) · [`f441db5`](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/commit/f441db5c111f28350b77d528ebfae12833719bef) · [`b9cf819`](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/commit/b9cf819552d2e6a827de0b825c046e75b1badb27) · [`aecca18`](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/commit/aecca1806b11bcb59e63d082ee039fe32a4c0dd0)

<a id="t3-gp-03"></a>

#### Phiên T3-GP-03 — Đối chiếu bản tích hợp phiếu và trợ lý AI

- **Thời gian** — 09/12/2026.
- **Tác giả chịu trách nhiệm** — Phan Gia Phúc (`24120503`).
- **Công cụ và mô hình** — OpenAI Codex (GPT-6).
- **Yêu cầu đã khử dữ liệu nhạy cảm** — Đối chiếu phản hồi trên PR và ghép giao diện của PR #36 vào PR #41.
- **Phần AI hỗ trợ** — Codex hỗ trợ giới hạn lời gọi AI, kiểm tra quyền và nguồn còn công bố trước khi lưu kết quả, đồng thời giữ các thao tác quản lý phiếu đã có.
- **Kiểm chứng và hiệu chỉnh** — Nhật ký ghi 182/182 ca backend trên PostgreSQL và build giao diện đạt. Sau khi sửa cách chọn hộp thoại, ca kiểm tra trên Edge xác nhận gửi yêu cầu bổ sung thông tin với đúng phiên bản.
- **Minh chứng** — [Nhật ký phiên](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/gia-phuc.md#L25) · [`46c4e01`](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/commit/46c4e01de70554331985ede7cc52e3357f8a4e4e)

<a id="t3-gp-04"></a>

#### Phiên T3-GP-04 — SCRUM-53 · Quyền nhận phiếu và hai nhân viên cùng nhận phiếu

- **Thời gian** — 10–11/12/2026.
- **Tác giả chịu trách nhiệm** — Phan Gia Phúc (`24120503`).
- **Công cụ và mô hình** — OpenAI Codex (GPT-6), PostgreSQL và trình duyệt.
- **Yêu cầu đã khử dữ liệu nhạy cảm** — Đối chiếu quyền xem phiếu trước khi nhận và tái hiện hai nhân viên cùng mở một phiếu để nhận xử lý.
- **Phần AI hỗ trợ** — AI hỗ trợ sửa luồng nhận phiếu và bổ sung kiểm thử quyền truy cập, xung đột phiên bản.
- **Kiểm chứng và hiệu chỉnh** — Phiếu ngoài quyền và mã phiếu không tồn tại cùng trả HTTP 404. Trong lượt hai phiên cùng mở phiếu, một nhân viên nhận thành công, người còn lại thấy xung đột. Lịch sử chỉ ghi một sự kiện nhận. Nhật ký ghi 10/10 ca TicketPostgresTest đạt trong CI ban đầu. Lượt sau dùng hai phiên Edge với API và PostgreSQL cục bộ, thu được HTTP 200 và 409 sau khi bổ sung dữ liệu nhận phiếu, cùng đúng một sự kiện CLAIMED.
- **Minh chứng** — [Nhật ký phiên](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/gia-phuc.md#L85) · [Kiểm tra quyền nhận phiếu](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/commit/381f9053e5dac61916d8663d577c4d58778ba781)

<a id="t3-gp-05"></a>

#### Phiên T3-GP-05 — SCRUM-72 · Đối chiếu minh chứng ca 31–55

- **Thời gian** — 12/12/2026.
- **Tác giả chịu trách nhiệm** — Phan Gia Phúc (`24120503`).
- **Công cụ và mô hình** — OpenAI Codex (GPT-6), trình duyệt và DevTools trên bản triển khai cục bộ.
- **Yêu cầu đã khử dữ liệu nhạy cảm** — Chạy lại ca phiếu trên localhost, đối chiếu phần General trong Network với thao tác trên giao diện.
- **Phần AI hỗ trợ** — AI hỗ trợ thu thập ảnh giao diện và phản hồi mạng, bổ sung chú thích theo mã phiếu, vai trò và thao tác.
- **Kiểm chứng và hiệu chỉnh** — Ca 37 ghi nhận HTTP 200 và 409 trên cùng phiếu. Với ca 46, nhóm kiểm tra riêng yêu cầu tạo ghi chú nội bộ bằng tài khoản khách hàng. Ở ca 33, Gia Phúc cập nhật kết quả thành Passed. Bình đồng bộ đặc tả với kết quả đã xác minh: danh sách hiển thị đúng phiếu và tên khách hàng, còn phản hồi API xác nhận người phụ trách. Ca 37 dùng hai tài khoản nhân viên trên cùng phiếu. Ở ca 46, ảnh xem phiếu HTTP 200 được bổ sung bằng ảnh của chính yêu cầu tạo ghi chú nội bộ từ phiên khách hàng, trả HTTP 403.
- **Minh chứng** — [Nhật ký phiên](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/gia-phuc.md#L99) · [Kết quả ca 33](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/commit/c5e26e1b1c4dc1e717e90bf9692e51e676dad0e6) · [Đặc tả đã đồng bộ](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/commit/c440fad547b0b65024f87f3661746cc168a977ac)

### 2.4. Lê Quý Phúc — 24120121

[Nhật ký cá nhân](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/quy-phuc.md) · [Hồ sơ bàn giao tại PR #54](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/pull/54)

| Mã phiên | Thời gian | Thành viên | Công cụ và mô hình | Nội dung công việc | Minh chứng |
| --- | --- | --- | --- | --- | --- |
| T3-QP-01 | 01 và 08/12/2026 | Lê Quý Phúc (`24120121`) | Claude Code (Claude Opus 5.5) | SCRUM-48 · Đối chiếu tiêu chí nghiệm thu trợ lý AI | [Lập tiêu chí nghiệm thu](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/quy-phuc.md#L92) · [Đối chiếu sau tích hợp](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/quy-phuc.md#L243) |
| T3-QP-02 | 08/12/2026 | Lê Quý Phúc (`24120121`) | Claude Code (Claude Opus 5.5), Codex qua Orca | Chạy Copilot với Gemini thật (SCRUM-38) | [Nhật ký phiên](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/quy-phuc.md#L125) · [`3e3ca56`](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/commit/3e3ca569f89b7179cbd4a4d4c151160dc903439c) |
| T3-QP-03 | 08/12/2026 | Lê Quý Phúc (`24120121`) | Claude Code (Claude Opus 5.5) và Codex qua Orca | SCRUM-54 · Đánh giá câu trả lời có dẫn nguồn | [Nhật ký phiên](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/quy-phuc.md#L216) · [Kết quả đánh giá](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/reports/testing/ai-evaluation.md) |
| T3-QP-04 | 08/12/2026 | Lê Quý Phúc (`24120121`) | Claude Code (Claude Opus 5.5), Playwright và PostgreSQL | SCRUM-63 · Dẫn nguồn, lỗi dịch vụ và duyệt gợi ý | [Nhật ký phiên](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/quy-phuc.md#L230) · [Đặc tả bảy ca](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/docs/template3/members/quy-phuc/test-cases-ai.md) |
| T3-QP-05 | 10/12/2026 | Lê Quý Phúc (`24120121`) | Claude Code (Claude Sonnet 5.5), Codex qua Orca | Rà soát giao diện theo vai trò (SCRUM-63) | [Nhật ký phiên](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/quy-phuc.md#L279) · [`cdaa463`](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/commit/cdaa4631631d526e58823b0af6b35391b4e579e5) |
| T3-QP-06 | 10/12/2026 | Lê Quý Phúc (`24120121`) | Claude Code (Claude Sonnet 5.5), Codex qua Orca | SCRUM-63 · Kiểm thử hồi quy giao diện và luồng nghiệp vụ | [Nhật ký phiên](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/quy-phuc.md#L293) |
| T3-QP-07 | 11/12/2026 | Lê Quý Phúc (`24120121`) | Antigravity, Gemini, Playwright Chromium, Maven JUnit và PostgreSQL | SCRUM-74 · Bàn giao 31 ca kiểm thử | [Nhật ký phiên](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/quy-phuc.md#L322) · [Hồ sơ 31 ca](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/docs/template3/members/quy-phuc/test-cases-ticket-ai.md) |
| T3-QP-08 | 10/12/2026 | Lê Quý Phúc (`24120121`) | Claude Code (Claude Sonnet 5.5) | Hiệu chỉnh sau góp ý trên ba PR (SCRUM-63) | [Nhật ký phiên](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/quy-phuc.md#L309) · [`e7759c3`](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/commit/e7759c3f4b0d1dfff3a6826997a0ac558e88d4fe) · [`be202ba`](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/commit/be202ba7404753d6219135a1bbd7b60798501746) · [`84cdb56`](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/commit/84cdb56b3aa62c77daa92e045cd42235bb41c0bc) |

<a id="t3-qp-01"></a>

#### Phiên T3-QP-01 — SCRUM-48 · Đối chiếu tiêu chí nghiệm thu trợ lý AI

- **Thời gian** — 01 và 08/12/2026.
- **Tác giả chịu trách nhiệm** — Lê Quý Phúc (`24120121`).
- **Công cụ và mô hình** — Claude Code (Claude Opus 5.5).
- **Yêu cầu đã khử dữ liệu nhạy cảm** — Lập bảng nghiệm thu cố định rồi cập nhật bằng chứng sau khi ghép hệ thống.
- **Phần AI hỗ trợ** — Lập bảng nghiệm thu, bổ sung các tình huống về quyền, lịch sử gợi ý, áp dụng đồng thời và khôi phục giao dịch.
- **Kiểm chứng và hiệu chỉnh** — Lượt kiểm tra đầu ghi nhận 69 ca đạt trên môi trường PostgreSQL. Sau khi tích hợp, nhóm cập nhật bằng chứng đã chạy và kiểm tra lại quyền đọc lịch sử của người từng phụ trách phiếu. Nhật ký ghi 69 kiểm thử đạt ở lượt đầu và 162/162 ở lượt kiểm tra sau tích hợp. Hai phép kiểm tra từng được làm thất bại có chủ đích bằng cách bỏ giới hạn đồng thời và bỏ yêu cầu transaction, trước khi khôi phục.
- **Minh chứng** — [Lập tiêu chí nghiệm thu](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/quy-phuc.md#L92) · [Đối chiếu sau tích hợp](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/quy-phuc.md#L243)

<a id="t3-qp-02"></a>

#### Phiên T3-QP-02 — Chạy Copilot với Gemini thật (SCRUM-38)

- **Thời gian** — 08/12/2026.
- **Tác giả chịu trách nhiệm** — Lê Quý Phúc (`24120121`).
- **Công cụ và mô hình** — Claude Code (Claude Opus 5.5), Codex qua Orca.
- **Yêu cầu đã khử dữ liệu nhạy cảm** — Kiểm thử Copilot với Gemini làm nhà cung cấp mặc định.
- **Phần AI hỗ trợ** — AI đồng bộ cấu hình và điều chỉnh định dạng JSON cùng cách ánh xạ trích dẫn về từng đoạn nguồn. Dịch vụ được thử là `gemini-3.5-flash-lite` và `gemini-embedding-2`.
- **Kiểm chứng và hiệu chỉnh** — Quý Phúc chọn Gemini làm mặc định. Ở lượt cuối, nhật ký ghi một lần quá thời gian trên 15 lượt gọi, cả bảy câu có tài liệu đều nhận trả lời kèm nguồn. Nhật ký cũng ghi quan sát về chi tiết ngoài lời khách trong một câu trả lời.
- **Minh chứng** — [Nhật ký phiên](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/quy-phuc.md#L125) · [`3e3ca56`](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/commit/3e3ca569f89b7179cbd4a4d4c151160dc903439c)

<a id="t3-qp-03"></a>

#### Phiên T3-QP-03 — SCRUM-54 · Đánh giá câu trả lời có dẫn nguồn

- **Thời gian** — 08/12/2026.
- **Tác giả chịu trách nhiệm** — Lê Quý Phúc (`24120121`).
- **Công cụ và mô hình** — Claude Code (Claude Opus 5.5) và Codex qua Orca.
- **Yêu cầu đã khử dữ liệu nhạy cảm** — Đánh giá 39 câu qua API Gemini và đối chiếu điểm với tiêu chí trích dẫn, từ chối và chống chèn lệnh.
- **Phần AI hỗ trợ** — AI soạn câu hỏi, viết kịch bản và lập bản chấm nháp. Dịch vụ được đánh giá sử dụng gemini-3.5-flash-lite và gemini-embedding-2.
- **Kiểm chứng và hiệu chỉnh** — Quý Phúc xác nhận kết quả chấm của hai lượt. Sau khi sửa hai tài liệu nguồn, số câu trích dẫn đúng tăng từ 16/18 lên 17/18. Đây là phép đánh giá chất lượng câu trả lời riêng của dự án. Quý Phúc xác nhận hai bản chấm nháp. Lượt đầu đạt 16/18 câu trích dẫn đúng, 8/8 câu từ chối đúng và 4/4 câu chống chèn lệnh. Sau khi sửa hai tài liệu nguồn, lượt sau đạt 17/18 câu trích dẫn đúng.
- **Minh chứng** — [Nhật ký phiên](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/quy-phuc.md#L216) · [Kết quả đánh giá](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/reports/testing/ai-evaluation.md)

<a id="t3-qp-04"></a>

#### Phiên T3-QP-04 — SCRUM-63 · Dẫn nguồn, lỗi dịch vụ và duyệt gợi ý

- **Thời gian** — 08/12/2026.
- **Tác giả chịu trách nhiệm** — Lê Quý Phúc (`24120121`).
- **Công cụ và mô hình** — Claude Code (Claude Opus 5.5), Playwright và PostgreSQL.
- **Yêu cầu đã khử dữ liệu nhạy cảm** — Lập và chạy bảy ca Copilot theo Template 3, gồm tình huống sử dụng thông thường và lỗi dịch vụ.
- **Phần AI hỗ trợ** — AI hỗ trợ soạn bảy ca, viết kịch bản và tạo phản hồi lỗi có kiểm soát cho hai tình huống trích dẫn sai và quá thời gian chờ.
- **Kiểm chứng và hiệu chỉnh** — Lượt đầy đủ đạt 7/7. Quý Phúc thử lại thủ công hai luồng tạo và duyệt gợi ý. Mã lỗi trong tài liệu được đối chiếu với phản hồi thực tế của API. Nhật ký ghi hai lượt đầu gặp vấn đề về kịch bản và dữ liệu. Lượt đầy đủ đạt 7/7. Quý Phúc kiểm tra thủ công luồng tạo và duyệt gợi ý, còn AI đối chiếu cơ sở dữ liệu và chạy các ca còn lại.
- **Minh chứng** — [Nhật ký phiên](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/quy-phuc.md#L230) · [Đặc tả bảy ca](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/docs/template3/members/quy-phuc/test-cases-ai.md)

<a id="t3-qp-05"></a>

#### Phiên T3-QP-05 — Rà soát giao diện theo vai trò (SCRUM-63)

- **Thời gian** — 10/12/2026.
- **Tác giả chịu trách nhiệm** — Lê Quý Phúc (`24120121`).
- **Công cụ và mô hình** — Claude Code (Claude Sonnet 5.5), Codex qua Orca.
- **Yêu cầu đã khử dữ liệu nhạy cảm** — Rà các luồng khách hàng, nhân viên và kho tri thức, sau đó xử lý các lỗi đã xác định.
- **Phần AI hỗ trợ** — AI tổng hợp 31 lỗi khác nhau, sửa 30 lỗi giao diện và bổ sung quy tắc chỉ cho nhân viên trả lời công khai trên phiếu đã được phân công.
- **Kiểm chứng và hiệu chỉnh** — Quý Phúc xem tổng hợp và yêu cầu sửa. Trên bản đã ghép với AI giả lập, nhật ký ghi 138/138 ca Playwright, 289/289 ca backend và bốn luồng kiểm tra nhanh trong Chrome.
- **Minh chứng** — [Nhật ký phiên](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/quy-phuc.md#L279) · [`cdaa463`](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/commit/cdaa4631631d526e58823b0af6b35391b4e579e5)

<a id="t3-qp-06"></a>

#### Phiên T3-QP-06 — SCRUM-63 · Kiểm thử hồi quy giao diện và luồng nghiệp vụ

- **Thời gian** — 10/12/2026.
- **Tác giả chịu trách nhiệm** — Lê Quý Phúc (`24120121`).
- **Công cụ và mô hình** — Claude Code (Claude Sonnet 5.5), Codex qua Orca.
- **Yêu cầu đã khử dữ liệu nhạy cảm** — Tiếp tục rà soát với Codex, xem kết quả rồi sửa các lỗi đã xác định.
- **Phần AI hỗ trợ** — AI hỗ trợ kiểm thử trình duyệt, ghi nhận sai lệch và viết kiểm thử cho các bản sửa.
- **Kiểm chứng và hiệu chỉnh** — Quý Phúc xem kết quả rà soát và yêu cầu sửa lỗi hiển thị người yêu cầu ở lịch sử gợi ý. Với ca 33, nhóm đối chiếu giao diện và phản hồi API để xác định cách kiểm tra người phụ trách. AI bổ sung test Playwright và PostgreSQL cho các bản sửa, trong đó có trường người yêu cầu trong lịch sử gợi ý và xử lý bản nháp. Trên nhánh đã gộp với AI giả lập, 159/159 test Playwright và 289/289 test backend đạt.
- **Minh chứng** — [Nhật ký phiên](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/quy-phuc.md#L293)

<a id="t3-qp-07"></a>

#### Phiên T3-QP-07 — SCRUM-74 · Bàn giao 31 ca kiểm thử

- **Thời gian** — 11/12/2026.
- **Tác giả chịu trách nhiệm** — Lê Quý Phúc (`24120121`).
- **Công cụ và mô hình** — Antigravity, Gemini, Playwright Chromium, Maven JUnit và PostgreSQL.
- **Yêu cầu đã khử dữ liệu nhạy cảm** — Hoàn thành SCRUM-74 và mở rộng kiểm thử đến ca 106.
- **Phần AI hỗ trợ** — AI hỗ trợ thực hiện các kịch bản, chuẩn bị 31 ảnh có chú thích và lập hồ sơ Markdown.
- **Kiểm chứng và hiệu chỉnh** — Hồ sơ ghi nhận 31/31 ca đạt. Nhật ký ghi 25 ca được kiểm tra qua trình duyệt hoặc API trên hệ thống cục bộ có kết nối Gemini và 7 lượt kiểm thử tích hợp bằng Maven JUnit với PostgreSQL. Một ca có thể dùng nhiều cách kiểm tra. Chẳng hạn, ở ca 84, nhóm chủ động tạo lỗi quá thời gian để kiểm tra cả thông báo trên giao diện lẫn cách xử lý ở máy chủ. Nhật ký ghi rà toàn bộ 31 ảnh, chạy xuất lại sau khi phát hiện tám ảnh mờ trong hiệu ứng giao diện và sửa nhãn trường `body` ở ca 91.
- **Minh chứng** — [Nhật ký phiên](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/quy-phuc.md#L322) · [Hồ sơ 31 ca](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/docs/template3/members/quy-phuc/test-cases-ticket-ai.md)

<a id="t3-qp-08"></a>

#### Phiên T3-QP-08 — Hiệu chỉnh sau góp ý trên ba PR (SCRUM-63)

- **Thời gian** — 10/12/2026.
- **Tác giả chịu trách nhiệm** — Lê Quý Phúc (`24120121`).
- **Công cụ và mô hình** — Claude Code (Claude Sonnet 5.5).
- **Yêu cầu đã khử dữ liệu nhạy cảm** — Đối chiếu góp ý của Bình về đặc tả và hai bản sửa giao diện.
- **Phần AI hỗ trợ** — AI chỉnh kịch bản phụ UC-22, tách yêu cầu đếm nhân viên và bảo vệ thao tác Web Storage của chức năng đăng xuất.
- **Kiểm chứng và hiệu chỉnh** — Bình phát hiện ba điểm cần sửa. AI xác nhận hai test mới thất bại trên phiên bản cũ và đạt sau khi sửa. Playwright ghi 108/108 ca cho PR #51 và 161/161 ca cho PR #52.
- **Minh chứng** — [Nhật ký phiên](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/quy-phuc.md#L309) · [`e7759c3`](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/commit/e7759c3f4b0d1dfff3a6826997a0ac558e88d4fe) · [`be202ba`](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/commit/be202ba7404753d6219135a1bbd7b60798501746) · [`84cdb56`](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/commit/84cdb56b3aa62c77daa92e045cd42235bb41c0bc)

### 2.5. Tổng hợp bài nộp — Ngô Viết Thanh Bình



| Mã phiên | Thời gian | Thành viên | Công cụ và mô hình | Nội dung công việc | Minh chứng |
| --- | --- | --- | --- | --- | --- |
| T3-BINH-10 | 12/12/2026 | Ngô Viết Thanh Bình (`24120269`) | OpenAI Codex, Google Docs và Git | Đối chiếu báo cáo và đóng gói tài liệu | [Báo cáo kiểm thử trên Google Docs](https://docs.google.com/document/d/1xczx2-ZIpk1optPVunAbMWxj3WDv2yXIVjYA6P-iWA4/edit) · [Bản PDF](../report/Report.pdf) · [Tích hợp đặc tả và minh chứng](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/commit/c440fad547b0b65024f87f3661746cc168a977ac) |

<a id="t3-binh-10"></a>

#### Phiên T3-BINH-10 — Đối chiếu báo cáo và đóng gói tài liệu

- **Thời gian** — 12/12/2026.
- **Tác giả chịu trách nhiệm** — Ngô Viết Thanh Bình (`24120269`).
- **Công cụ và mô hình** — OpenAI Codex, Google Docs và Git.
- **Yêu cầu đã khử dữ liệu nhạy cảm** — Bình yêu cầu trình bày kết quả cuối cùng ở mục 2.6, giữ chi tiết lượt chạy trong AI-usage và bổ sung tên ca trong mục lục.
- **Phần AI hỗ trợ** — AI hỗ trợ đồng bộ ca 33, gắn ảnh ca 56–80, hoàn thiện nhật ký SCRUM-73, căn lề tiêu đề và kiểm tra mục lục. Ở bước đóng gói, AI trích ảnh từ bản Markdown xuất qua Google Docs, tổng hợp lịch sử Git và tạo hai bản HTML.
- **Kiểm chứng và hiệu chỉnh** — Bình yêu cầu mục 2.6 chỉ trình bày kết quả cuối cùng và chuyển diễn biến các lượt chạy sang báo cáo sử dụng AI. Codex đối chiếu 106 bảng đặc tả với Google Docs, 117 mục trong mục lục với số trang PDF và số liệu đóng góp với lịch sử Git. Codex đối chiếu đặc tả và ảnh giữa các bản xuất, lấy tên ca từ mục 3.1 rồi kiểm tra số trang trong mục lục. Bình yêu cầu mở rộng báo cáo sử dụng AI theo bố cục Template 2.
- **Minh chứng** — [Báo cáo kiểm thử trên Google Docs](https://docs.google.com/document/d/1xczx2-ZIpk1optPVunAbMWxj3WDv2yXIVjYA6P-iWA4/edit) · [Bản PDF](../report/Report.pdf) · [Tích hợp đặc tả và minh chứng](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/commit/c440fad547b0b65024f87f3661746cc168a977ac)

#### Kết quả các lượt đối chiếu

Bộ hồi quy 25 ca dùng dịch vụ AI mô phỏng. Lượt đầu đạt 24/25 ca: thao tác nhận một phiếu ngoài quyền truy cập hoặc không tồn tại trả HTTP 409. Sau khi sửa phần kiểm tra quyền, cả hai tình huống trả HTTP 404 và lượt chạy lại đạt 25/25 ca. [Lượt đầu](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/docs/template3/release/regression-c2c7f81.json) · [Lượt kiểm tra lại](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/docs/template3/release/regression-2034666.json)

Hai lượt đánh giá bộ 106 ca đều ghi nhận 105/106. Lượt đầu phát hiện ca 92 thiếu tên người yêu cầu trong lịch sử gợi ý. Lượt sau xác nhận ca 92 đạt và ghi nhận khác biệt ở tiêu chí hiển thị của ca 33. Khi chốt báo cáo, nhóm xác minh người phụ trách qua API và đối chiếu mã phiếu, tên khách hàng trên giao diện. [Nhật ký hai lượt đánh giá](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/quy-phuc.md#L293) · [Đặc tả cuối cùng của ca 33](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/commit/c440fad547b0b65024f87f3661746cc168a977ac)

Kết quả tổng hợp gồm 25/25 ca tài khoản và phiên làm việc, 25/25 ca quản lý phiếu, 25/25 ca kho tri thức và 31/31 ca tạo phiếu, trợ lý AI cùng các tình huống bổ sung. [Ca 1–25](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/docs/template3/members/binh/test-cases-identity.md) · [Ca 31–55](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/docs/template3/members/gia-phuc/test-cases-ticket.md) · [Ca 56–80](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/docs/template3/members/lam/lam.md) · [Ca 26–30 và 81–106](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/docs/template3/members/quy-phuc/test-cases-ticket-ai.md)

## 3. Cam kết đạo đức học thuật

Nhóm 04 chịu trách nhiệm về nội dung báo cáo kiểm thử và việc ghi nhận đóng góp cá nhân. Các kết quả trình bày có thể đối chiếu với đặc tả, ảnh minh chứng và lịch sử thay đổi của dự án. Nhật ký phân biệt thao tác của thành viên, phần có công cụ hỗ trợ và điều kiện thực hiện của từng lượt kiểm thử.

[Báo cáo kiểm thử](../report/report.md) · [Lịch sử Git và đóng góp cá nhân](../git-contributions/git-contributions.md)

## Phụ lục. Danh mục phiên trong bốn nhật ký cá nhân

Các bảng dưới đây dẫn đến từng mục trong nhật ký phát triển và kiểm thử MVP của Clarune. Cột nguồn dẫn đến nhật ký hoặc tài liệu minh chứng tương ứng.

### Ngô Viết Thanh Bình

| Ngày ghi nhận | Phiên làm việc | Nguồn |
| --- | --- | --- |
| 21/11/2026 | Phiên 01 — Khởi tạo Spring Boot 3 Foundation, Supabase Config & ErrorEnvelope (21/11/2026) | [Nhật ký](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/binh.md#L8) |
| 10/12/2026 | Phiên T3-BINH-01 — Đối chiếu và hoàn thiện Template 3 | [Nhật ký](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/binh.md#L54) |
| 10/12/2026 | Phiên T3-BINH-02 — Phân công rà soát và chụp minh chứng | [Nhật ký](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/binh.md#L64) |
| 11/12/2026 | Phiên T3-BINH-03 — Đăng ký, đăng nhập và cập nhật hồ sơ | [Nhật ký](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/binh.md#L74) |
| 11/12/2026 | Phiên T3-BINH-04 — Quyền người dùng, nhân viên và đổi mật khẩu | [Nhật ký](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/binh.md#L84) |
| 11/12/2026 | Phiên T3-BINH-05 — Gia hạn, hết hạn và gián đoạn phiên | [Nhật ký](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/binh.md#L94) |
| 11/12/2026 | Phiên T3-BINH-06 — Đưa minh chứng vào báo cáo và soát bố cục | [Nhật ký](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/binh.md#L104) |
| 11/12/2026 | Phiên T3-BINH-07 — Đối chiếu bản Markdown và minh chứng trước khi bàn giao | [Nhật ký](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/binh.md#L114) |
| 10/12/2026 | Phiên T3-BINH-08 — Xác minh và sửa thông báo khóa trên bản triển khai | [Nhật ký](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/binh.md#L124) |
| 10/12/2026 | Phiên T3-BINH-09 — Chuẩn bị triển khai Clarune trên Render | [Nhật ký](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/binh.md#L134) |
| 12/12/2026 | T3-BINH-10 — Tổng hợp và đối chiếu hồ sơ kiểm thử | [Báo cáo kiểm thử](../report/Report.pdf) |

### Nguyễn Đức Lãm

| Ngày ghi nhận | Phiên làm việc | Nguồn |
| --- | --- | --- |
| 12/12/2026 | SCRUM-73 · Kiểm thử kho tri thức và bàn giao Template 3 | [Nhật ký](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/lam.md#L3) |
| 09/12/2026 | SCRUM-69 · Phiên 8 · Phase 8, tích hợp tạm và hồ sơ bàn giao | [Nhật ký](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/lam.md#L13) |
| 09/12/2026 | SCRUM-69 · Phiên 7 · Phase 7, public hybrid search | [Nhật ký](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/lam.md#L23) |
| 09/12/2026 | SCRUM-69 · Phiên 6 · Phase 6, feedback theo tài khoản và chống cộng dồn | [Nhật ký](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/lam.md#L33) |
| 09/12/2026 | SCRUM-69 · Phiên 5 · Phase 5, quyền đọc và lượt xem | [Nhật ký](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/lam.md#L43) |
| 09/12/2026 | SCRUM-69 · Phiên 4 · Phase 4, worker phiên bản và bảo toàn citation | [Nhật ký](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/lam.md#L53) |
| 09/12/2026 | SCRUM-69 · Phiên 3 · Phase 3, authoring API và lịch sử phiên bản | [Nhật ký](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/lam.md#L63) |
| 09/12/2026 | SCRUM-69 · Phiên 2 · Phase 2, V7 và mapping dữ liệu | [Nhật ký](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/lam.md#L73) |
| 09/12/2026 | SCRUM-69 · Phiên 1 · Phase 1, baseline và contract authoring/hybrid | [Nhật ký](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/lam.md#L83) |
| 07/12/2026 | SCRUM-47 · Phiên 8 · Đối chiếu nhật ký, kết quả kiểm thử và khả năng tích hợp | [Nhật ký](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/lam.md#L95) |
| 07/12/2026 | SCRUM-47 · Phiên 7 · Phase 6, full verify và hồ sơ kiểm thử | [Nhật ký](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/lam.md#L107) |
| 07/12/2026 | SCRUM-47 · Phiên 6 · Phase 5, publish/archive/snapshot | [Nhật ký](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/lam.md#L117) |
| 07/12/2026 | SCRUM-47 · Phiên 5 · Phase 4, retry/backoff/PDF scan | [Nhật ký](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/lam.md#L127) |
| 07/12/2026 | SCRUM-47 · Phiên 4 · Phase 3, lease/crash/stale worker | [Nhật ký](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/lam.md#L137) |
| 07/12/2026 | SCRUM-47 · Phiên 3 · Phase 2, upload/sanitize/private storage | [Nhật ký](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/lam.md#L147) |
| 07/12/2026 | SCRUM-47 · Phiên 2 · Phase 1, baseline và môi trường kiểm thử | [Nhật ký](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/lam.md#L157) |
| 07/12/2026 | SCRUM-47 · Phiên 1 · Chuẩn hóa HTTP upload 415/413 | [Nhật ký](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/lam.md#L167) |
| 03/12/2026 | SCRUM-51 · Phiên 1 · Crawler và corpus Đồ điện tử | [Nhật ký](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/lam.md#L180) |
| 03/12/2026 | SCRUM-51 · Phiên 2 · EmbeddingProvider và kiểm thử bàn giao | [Nhật ký](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/lam.md#L190) |
| 06/12/2026 | SCRUM-37 · Phase 2 · Entity, private storage và upload 202 | [Nhật ký](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/lam.md#L211) |
| 06/12/2026 | SCRUM-37 · Phase 3 · Parser, chia đoạn và worker có lease | [Nhật ký](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/lam.md#L221) |
| 06/12/2026 | SCRUM-37 · Phase 4 · Công bố, lưu trữ, retry và tìm kiếm | [Nhật ký](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/lam.md#L231) |
| 06/12/2026 | SCRUM-37 · Phase 5 · Giao diện Knowledge nối API | [Nhật ký](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/lam.md#L241) |
| 06–07/12/2026 | SCRUM-37 · Phase 6 · Nghiệm thu cục bộ và hồ sơ bàn giao | [Nhật ký](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/lam.md#L251) |

### Phan Gia Phúc

| Ngày ghi nhận | Phiên làm việc | Nguồn |
| --- | --- | --- |
| 09/12/2026 | Phiên V8 — Phân loại, gợi ý nhân viên và tóm tắt phiếu | [Nhật ký](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/gia-phuc.md#L6) |
| 09/12/2026 | Phiên tích hợp — Kiểm tra luồng phiếu giữa PR #36, #38 và #41 (SCRUM-36, SCRUM-70) | [Nhật ký](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/gia-phuc.md#L25) |
| 03/12/2026 | Phiên 1 — Cài đặt và kiểm thử vòng đời ticket (SCRUM-36) | [Nhật ký](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/gia-phuc.md#L35) |
| 04/12/2026 | Phiên 2 — Điều phối giao dịch áp dụng và bỏ gợi ý (SCRUM-56) | [Nhật ký](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/gia-phuc.md#L45) |
| 04/12/2026 | Phiên 3 — Nối Copilot vào App.tsx theo phản hồi của reviewer (SCRUM-56) | [Nhật ký](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/gia-phuc.md#L55) |
| 09/12/2026 | Phiên 4 — Sửa màn chi tiết phiếu sau khi chạy thử (SCRUM-36) | [Nhật ký](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/gia-phuc.md#L65) |
| 10–11/12/2026 | Phiên 5 — Sửa lỗi quyền truy cập khi Agent nhận phiếu (SCRUM-53) | [Nhật ký](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/gia-phuc.md#L85) |
| 12/12/2026 | Phiên 6 — Bổ sung minh chứng kiểm thử phiếu cho Template 3 (SCRUM-72) | [Nhật ký](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/gia-phuc.md#L99) |

### Lê Quý Phúc

| Ngày ghi nhận | Phiên làm việc | Nguồn |
| --- | --- | --- |
| 01/12/2026 | Phiên 1 — Đối chiếu phạm vi công việc và khả năng tích hợp với kiến trúc chung | [Nhật ký](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/quy-phuc.md#L6) |
| 01/12/2026 | Phiên 2 — Chuyển backend AI Copilot sang bộ khung (`SCRUM-38`, `SCRUM-48`) | [Nhật ký](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/quy-phuc.md#L22) |
| 01/12/2026 | Phiên 3 — Nối panel Copilot ở frontend (`SCRUM-38`) | [Nhật ký](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/quy-phuc.md#L41) |
| 01/12/2026 | Phiên 4 — Mở PR và chia commit để review | [Nhật ký](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/quy-phuc.md#L55) |
| 01/12/2026 | Phiên 5 — Rà soát lại phần việc trước khi review (`SCRUM-38`, `SCRUM-48`) | [Nhật ký](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/quy-phuc.md#L67) |
| 01/12/2026 | Phiên 6 — Bảng nghiệm thu module AI (`SCRUM-48`, `SCRUM-63`) | [Nhật ký](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/quy-phuc.md#L92) |
| 08/12/2026 | Phiên 7 — Chạy thử app, sửa panel AI và khung giao diện (`SCRUM-38`) | [Nhật ký](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/quy-phuc.md#L109) |
| 08/12/2026 | Phiên 8 — Chạy Copilot với Gemini thật (`SCRUM-38`) | [Nhật ký](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/quy-phuc.md#L125) |
| 08/12/2026 | Phiên 12 — Đưa giao diện về Figma v3 và sửa lỗi sử dụng (`SCRUM-36`, `SCRUM-38`) | [Nhật ký](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/quy-phuc.md#L143) |
| 08–09/12/2026 | Phiên 14 — Giao diện cho các tính năng bổ sung (`SCRUM-67`) | [Nhật ký](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/quy-phuc.md#L160) |
| 08/12/2026 | Phiên 9 — Mở PR và chia nhỏ commit (`SCRUM-38`) | [Nhật ký](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/quy-phuc.md#L204) |
| 08/12/2026 | Phiên 10 — Đánh giá chất lượng AI trên 39 câu hỏi (`SCRUM-54`) | [Nhật ký](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/quy-phuc.md#L216) |
| 08/12/2026 | Phiên 11 — Ca kiểm thử AI Copilot cho Template 3 (`SCRUM-63`) | [Nhật ký](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/quy-phuc.md#L230) |
| 08/12/2026 | Phiên 13 — Cập nhật bảng nghiệm thu AI sau khi ghép hệ thống (`SCRUM-48`) | [Nhật ký](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/quy-phuc.md#L243) |
| 10/12/2026 | Phiên 15 — Đặc tả UC-20 đến UC-22 trong SRS (`SCRUM-63`) | [Nhật ký](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/quy-phuc.md#L255) |
| 10/12/2026 | Phiên 16 — Rà soát và sửa giao diện (`SCRUM-63`) | [Nhật ký](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/quy-phuc.md#L267) |
| 10/12/2026 | Phiên 17 — Rà soát toàn diện UI/UX và sửa các lỗi tìm được (`SCRUM-63`) | [Nhật ký](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/quy-phuc.md#L279) |
| 10/12/2026 | Phiên 18 — Rà soát lần hai, chạy lại 106 ca kiểm thử và sửa 13 lỗi (`SCRUM-63`) | [Nhật ký](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/quy-phuc.md#L293) |
| 10/12/2026 | Phiên 19 — Sửa ba nhận xét review trên PR #50, #51, #52 (`SCRUM-63`) | [Nhật ký](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/quy-phuc.md#L309) |
| 11/12/2026 | Phiên 20 — Rà soát và bổ sung ảnh minh chứng kiểm thử ca 26–30 và 81–106 (`SCRUM-74`) | [Nhật ký](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/blob/472af053b52121f138875d545f37d8e3fd1741f8/ai-usage/mvp-template3/quy-phuc.md#L322) |
