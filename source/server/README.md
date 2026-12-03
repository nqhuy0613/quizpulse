# QuizPulse Backend

Backend sử dụng Java 17, Spring Boot, Spring Data JPA và MySQL. Flyway tạo và nâng cấp schema khi ứng dụng khởi động.

## Chạy bằng Docker Compose

Từ thư mục gốc của repository, tạo `.env` ở lần chạy đầu nếu muốn cấu hình riêng tài khoản MySQL và Admin.

```powershell
if (-not (Test-Path -LiteralPath '.env')) {
    Copy-Item -LiteralPath '.env.example' -Destination '.env'
}
docker compose up -d --build --wait server
docker compose ps
```

Docker Compose chạy hai dịch vụ `server` và `mysql`. Cổng Spring Boot và MySQL nằm trong mạng nội bộ của Compose. Kiểm tra backend từ trong container.

```powershell
docker compose exec -T server wget -q -O - http://127.0.0.1:8080/actuator/health
docker compose exec -T server wget -q -O - http://127.0.0.1:8080/api/time
```

Khi làm xong, chạy `docker compose down`. Dữ liệu MySQL được giữ trong volume cho lần chạy sau.

## Chạy kiểm thử Maven

Chạy lệnh sau từ thư mục gốc với JDK 17 và Maven đã được cài đặt.

```powershell
mvn -B --no-transfer-progress -f source/server/pom.xml clean verify
```

## Đọc luồng xử lý

- REST controller nhận request và kiểm tra dữ liệu đầu vào. Service xử lý nghiệp vụ và gọi Spring Data JPA khi cần truy cập MySQL.
- `RoomService` quản lý phòng và kết nối. `GameEngine` điều phối vòng chơi, nhận đáp án, tính điểm và gửi trạng thái qua WebSocket.
- Khi trận kết thúc, `MatchArchiveService` lưu trận, người chơi và đáp án trong cùng một giao dịch. `MatchHistoryService` đọc dữ liệu này để trả lịch sử và thống kê.

Xem [kịch bản kiểm thử backend](../../docs/TESTING.md) để chạy qua các luồng chính.
