# Task Code MVP & Template 3 — Ngô Viết Thanh Bình (`24120269`)

> **Luồng 2:** Triển khai mã nguồn Code MVP P0 & Template 3 (Demo App)  
> **Phạm vi:** Module 1 — Identity & Access Management + Scaffolding/Docker/Release  
> **Tham chiếu thiết kế chuẩn:** [`reports/template2/report/report.md`](../../reports/template2/report/report.md) (Mục 3.3.1, Bảng 4.1–4.2, Mục 5.2.1 & 5.2.6.2)

---

## 1. Danh mục công việc & Mốc thời gian (Đã đồng bộ Jira Cloud)
- [x] **`SCRUM-26` (`T1-DEV-01`)**: Khởi tạo Spring Boot 3, Docker pgvector, Error Envelope & Principal *(Đã merge PR [#14](https://github.com/thanhbinh55/AI-Powered-Helpdesk-Knowledge-Base/pull/14) & nâng cấp bộ khung Shared tại commit `c9f1eb9`)*
- [ ] **`SCRUM-35` (`T1-DEV-02`)**: Code Identity API (JWT, Refresh Rotation, RBAC) & Giao diện Identity (Figma ver3) *(Hạn chót: **04/12/2026**)*
- [ ] **`SCRUM-45` (`T1-TST-ID`)**: Unit & Integration Test bảo mật Identity, JWT & RBAC (`TC-ID-01..06`) *(Hạn chót: **07/12/2026**)*
- [ ] **`SCRUM-63` *(Phần Identity)***: Đặc tả 6–7 ca kiểm thử chức năng Identity & điền `Actual Output` cho Template 3 *(Hạn chót: **09/12 – 10/12/2026**)*
- [ ] **`SCRUM-64` (`T3-RELEASE-01`)**: Phối hợp tổng hợp Báo cáo Template 3, kịch bản Demo App & Nộp bài *(Hạn tổng hợp: **11/12/2026**; Hạn trường: **12/12/2026**)*

---

## 2. Bộ khung đã có sẵn trên `main` (Import trực tiếp, KHÔNG tạo lại)
1. **Flyway Schema (Bảng `users` & `auth_sessions`):**
   - [`backend/src/main/resources/db/migration/V1__init_identity.sql`](../../backend/src/main/resources/db/migration/V1__init_identity.sql)
2. **Public Port & Security Context (Backend):**
   - [`UserPrincipalPort.java`](../../backend/src/main/java/vn/edu/hcmus/helpdesk/identity/port/UserPrincipalPort.java) (`ActorPrincipal loadActiveActor(UUID userId)`)
   - [`ActorPrincipal.java`](../../backend/src/main/java/vn/edu/hcmus/helpdesk/common/security/ActorPrincipal.java), [`UserRole.java`](../../backend/src/main/java/vn/edu/hcmus/helpdesk/common/security/UserRole.java), [`@CurrentActor`](../../backend/src/main/java/vn/edu/hcmus/helpdesk/common/security/CurrentActor.java), [`ActorContext.java`](../../backend/src/main/java/vn/edu/hcmus/helpdesk/common/security/ActorContext.java)
   - [`AppException.java`](../../backend/src/main/java/vn/edu/hcmus/helpdesk/common/error/AppException.java), [`ErrorCode.java`](../../backend/src/main/java/vn/edu/hcmus/helpdesk/common/error/ErrorCode.java), [`ApiResponse.java`](../../backend/src/main/java/vn/edu/hcmus/helpdesk/common/api/ApiResponse.java), [`PageResponse.java`](../../backend/src/main/java/vn/edu/hcmus/helpdesk/common/api/PageResponse.java)
3. **Frontend API Client & Service (Đã viết sẵn 100% hàm gọi API):**
   - [`frontend/src/types/api.ts`](../../frontend/src/types/api.ts) (`UserProfileDto`, `RegisterRequest`, `LoginRequest`, `AuthTokenResponse`, `AgentSummaryDto`...)
   - [`frontend/src/services/identityApi.ts`](../../frontend/src/services/identityApi.ts) (`identityApi.register`, `login`, `refresh`, `logout`, `getMyProfile`, `updateMyProfile`, `changeMyPassword`, `listAgents`, `createAgent`, `setAgentEnabled`)

---

## 3. Vị trí thư mục & Danh sách File cần code (`SCRUM-35` & `SCRUM-45`)

### 3.1. Backend (`backend/src/main/java/vn/edu/hcmus/helpdesk/identity/`)
- **`domain/`**:
  - `User.java` (JPA Entity ánh xạ bảng `users` — có các factory/domain methods theo Mục 3.3.1: `createCustomer`, `createAgent`, `updateProfile`, `changePasswordHash`, `setEnabled`)
  - `AuthSession.java` (JPA Entity ánh xạ bảng `auth_sessions` — lưu `refreshTokenHash` SHA-256, `isActive(now)`, `revoke(now)`)
- **`infrastructure/`**:
  - `UserRepository.java` (`findByEmailIgnoreCase`, `existsByEmailIgnoreCase`, `findAgentsByStatus`)
  - `AuthSessionRepository.java` (`findByRefreshTokenHash`, `revokeAllActiveByUserId`)
  - `JwtTokenProvider.java` & `JwtAuthenticationFilter.java` (Verify Access JWT 15 phút $\to$ gọi `UserPrincipalPort.loadActiveActor(userId)` $\to$ đặt vào `ActorContext.set(actor, request)`).
- **`application/`**:
  - `AuthApplicationService.java` (`register`, `login`, `rotateRefreshSession`, `logout`)
  - `UserApplicationService.java` (implements `UserPrincipalPort` + `getProfile`, `updateProfile`, `changePassword`, `listAgents`, `createAgent`, `setEnabled`)
- **`api/`**:
  - `AuthController.java` (`/api/v1/auth`: `POST /register`, `POST /login`, `POST /refresh`, `POST /logout`)
  - `UserController.java` (`/api/v1/users`: `GET /me`, `PATCH /me`, `PUT /me/password`)
  - `AdminAgentController.java` (`/api/v1/admin/agents`: `GET`, `POST`, `PATCH /{id}/enabled`)

### 3.2. Frontend (`frontend/src/features/`)
- **Màn hình Định danh & Hồ sơ (`frontend/src/features/identity/`):**
  - `LoginView.tsx` (Màn hình **`I01` / `I05`** — gọi `identityApi.login`)
  - `RegisterView.tsx` (Màn hình **`I02`** — kiểm tra `password === confirmPassword`, gọi `identityApi.register`)
  - `ProfileView.tsx` (Màn hình **`I03` / `I04`** — sửa `fullName`, đổi mật khẩu, nút Đăng xuất)
- **Màn hình Quản trị nhân viên (`frontend/src/features/admin/AdminUserView.tsx`):**
  - Cập nhật màn hình **`D02`, `D02-Thêm`, `D02-Vô hiệu hóa`** kết nối với `identityApi.listAgents`, `createAgent`, `setAgentEnabled`.

### 3.3. Kiểm thử tự động (`backend/src/test/java/vn/edu/hcmus/helpdesk/identity/` — `SCRUM-45`)
- `TC-ID-01`: Đăng ký tài khoản mới luôn gán `role = CUSTOMER` (chặn leo thang đặc quyền) và báo lỗi `409 EMAIL_ALREADY_EXISTS` nếu trùng email (không phân biệt hoa/thường).
- `TC-ID-02`: Đăng nhập đúng trả Access Token + `HttpOnly` Refresh Cookie; sai mật khẩu trả `401 INVALID_CREDENTIALS`.
- `TC-ID-03`: Refresh Token Rotation (`POST /api/v1/auth/refresh`) thu hồi phiên cũ và cấp phiên mới nguyên tử; dùng lại Refresh Token cũ bị từ chối `401 REFRESH_TOKEN_REVOKED`.
- `TC-ID-04`: Người dùng cập nhật hồ sơ (`PATCH /users/me`) và đổi mật khẩu (`PUT /users/me/password`) thành công.
- `TC-ID-05`: RBAC chặn `CUSTOMER` hoặc `AGENT` gọi `/api/v1/admin/agents/**` với `403 FORBIDDEN`.
- `TC-ID-06` (`BR-16`): Khi Admin vô hiệu hóa Agent (`PATCH /api/v1/admin/agents/{id}/enabled` với `enabled = false`), mọi `AuthSession` của Agent bị thu hồi ngay và request kế tiếp bằng Access JWT còn hạn bị chặn ngay với `403 ACCOUNT_DISABLED`.
