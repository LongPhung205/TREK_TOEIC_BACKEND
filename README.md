<div align="center">

# TREK TOEIC · Backend

API services for a TOEIC learning and practice platform.

[🌐 Mở bản demo](http://18.139.161.127:8081/)

</div>

## Tổng quan

Backend cung cấp API cho học viên, giáo viên và quản trị viên trong quá trình học, luyện thi và vận hành lớp học.

| Khu vực | Chức năng |
| --- | --- |
| Học tập | Khóa học, lớp học, đăng ký và kế hoạch ôn tập |
| Luyện thi | Đề TOEIC, lượt làm bài, tiến độ và kết quả |
| Lớp học | Lịch học, điểm danh và lớp học trực tuyến |
| Quản trị | Tài khoản, khóa học, đề thi, thanh toán và báo cáo |
| Trợ lý học tập | Hỏi đáp dựa trên tài liệu và nội dung TOEIC |

## Công nghệ

- Java 17 và Spring Boot
- Spring Security, Spring Data JPA và Flyway
- PostgreSQL, Redis và MinIO
- LiveKit cho lớp học trực tuyến

## Chạy local

### Yêu cầu

- JDK 17
- Docker và Docker Compose
- Cấu hình môi trường local theo `.env.example`

### Khởi động dịch vụ phụ trợ

Từ thư mục Backend, khởi động các dịch vụ cần thiết:

```bash
docker compose up -d postgres redis livekit-server
```

Cấu hình các biến môi trường cần thiết trong IDE hoặc terminal, sau đó chạy ứng dụng:

```powershell
.\mvnw.cmd spring-boot:run
```

API local mặc định chạy tại `http://localhost:8080`. Các dịch vụ bổ sung như MinIO cần được cấu hình riêng cho môi trường local.

## Kiểm tra và build

```powershell
.\mvnw.cmd clean verify
```

## Tổ chức mã nguồn

Mã nguồn được chia theo các miền chức năng như `account`, `course`, `enrollment`, `exam`, `question`, `attendance`, `live`, `payment` và `ai`. Schema cơ sở dữ liệu được quản lý bằng migration Flyway.

## Cấu hình an toàn

Dùng `.env.example` làm tài liệu tham khảo cho cấu hình local. Hãy đặt thông tin xác thực trong biến môi trường hoặc cấu hình local riêng; không đưa mật khẩu, token, khóa API hay file `.env` lên Git.