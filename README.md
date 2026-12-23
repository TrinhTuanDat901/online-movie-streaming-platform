# Phim Bụi — Online Movie Streaming Platform

Nền tảng xem phim trực tuyến 4K không quảng cáo **Phim Bụi (*Phim nét không bụi*)**, xây dựng đầy đủ theo tài liệu **Software Requirements & Design Specification (RDS)** và sơ đồ thiết kế tại `D:\movie_web`.

## Kiến trúc hệ thống
- **Frontend SPA (`frontend/`)**: React 19 + TypeScript 5 + Vite 6 + Tailwind CSS 4 + React Router 7 + TanStack Query + Zustand + HLS.js.
  - Bộ nhận diện **Phim Bụi** chuẩn RDS (`#191B24`, `#202330`, `#272B3B`, `#F5C542`, font `Inter`, logo cột đèn + chong chóng SVG).
  - Đầy đủ 3 phân hệ: **Khách vãng lai / Công khai (`/phimhay`)**, **Thành viên (`/tai-khoan`)**, **Quản trị Staff (`/staff/dashboard`)**.
- **Backend API (`backend/`)**: Java 21 LTS + Spring Boot 3.4 + Spring Security 6 (Stateless OAuth2 Resource Server) + Spring Data JPA + OpenFeign + MapStruct + SpringDoc OpenAPI.
  - 24 bảng CSDL khớp 100% `movie_platform_postgresql.sql` + 20 cấu hình `system_settings`.
  - Đầy đủ `SecurityConfig`, `CustomAuthoritiesConverter`, `RateLimitFilter`, `AccountStatusFilter`, `IdentityClient`, `RedisCacheClient`, `ObjectStorageClient`, `SearchEngineClient`.
- **Hạ tầng Docker Polyglot (`docker-compose.yml`, `infra/`)**: PostgreSQL 16 (2 DB tách biệt `movie_platform` & `keycloak`), Redis 7, MinIO S3 Object Storage, Meilisearch 1.12, Keycloak 26 IAM (realm `movie-platform` + giao diện tối `phimbui`), MailHog SMTP.

---

## Cách chạy dự án

### Cách 1: Chạy trực tiếp trên máy (Local Dev — Không cần Docker)
Backend mặc định sử dụng profile `local` (H2 chế độ PostgreSQL, bộ nhớ đệm & lưu trữ cục bộ, cấp JWT RS256 tương thích đầy đủ với `SecurityFilterChain`).

1. **Khởi chạy Backend (cổng `8080`)**:
```powershell
cd D:\phim-bui\backend
mvn spring-boot:run
```
Swagger UI: `http://localhost:8080/swagger-ui.html`

2. **Khởi chạy Frontend (cổng `5173`)**:
```powershell
cd D:\phim-bui\frontend
npm install
npm run dev
```
Truy cập website tại: **http://localhost:5173/phimhay**

### Cách 2: Chạy đầy đủ hạ tầng Docker Compose (PostgreSQL 16 + Keycloak 26 + Redis + MinIO + Meilisearch)
```powershell
cd D:\phim-bui
copy .env.example .env
docker compose up -d --build
```
- Website: `http://localhost:5173/phimhay`
- Backend API / Swagger: `http://localhost:8080/swagger-ui.html`
- Keycloak Admin (`admin` / `admin123`): `http://localhost:8180`
- MinIO Console (`phimbuiadmin` / `phimbuiadmin123`): `http://localhost:9001`
- MailHog SMTP UI: `http://localhost:8025`

---

## Tài khoản kiểm thử có sẵn
| Vai trò | Email | Mật khẩu |
|---|---|---|
| **Quản trị viên (STAFF)** | `staff@phimbui.vn` | `Staff@123` |
| **Thành viên (CUSTOMER)** | `customer@phimbui.vn` | `Customer@123` |
| **Thành viên 2 (CUSTOMER)** | `linh.pham@phimbui.vn` | `Customer@123` |
