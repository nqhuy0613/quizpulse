# BÀI TẬP LỚN: LẬP TRÌNH MẠNG

## QuizPulse — Trò chơi trắc nghiệm nhiều người chơi thời gian thực

**Đề tài:** Thiết kế và xây dựng hệ thống trò chơi trắc nghiệm nhiều người chơi sử dụng WebSocket, hỗ trợ đồng bộ trạng thái, xử lý đồng thời và khôi phục kết nối.

## 1. Thông tin nhóm

| STT | Họ và tên | MSSV | Email | Phần đảm nhiệm |
|---|---|---|---|---|
| 1 | *(bổ sung)* | *(bổ sung)* | *(bổ sung)* | Người A phụ trách backend, thiết kế REST API và giao thức WebSocket |
| 2 | *(bổ sung)* | *(bổ sung)* | *(bổ sung)* | Người B phụ trách frontend và kiểm thử tích hợp, review Phase 01 |

**Tên nhóm:** *(bổ sung)*

**Chủ đề đã đăng ký:** Quiz Multiplayer thời gian thực sử dụng WebSocket.

## 2. Mô tả hệ thống

QuizPulse là ứng dụng web cho phép nhiều người cùng chơi trắc nghiệm theo phòng. Người chơi nhập mã phòng, gửi đáp án theo thời gian thực và theo dõi bảng xếp hạng. Máy chủ Spring Boot giữ trạng thái trò chơi trong bộ nhớ, thực hiện chấm điểm và kiểm soát mọi chuyển trạng thái; trình duyệt không tự quyết định thời hạn, đáp án hợp lệ hay điểm số.

Phân quyền:

| Chức năng | Khách | User | Admin |
|---|:---:|:---:|:---:|
| Tham gia phòng và chơi | Có | Có | Có |
| Khôi phục phiên khi rớt mạng | Có | Có | Có |
| Tạo phòng, làm Host | Không | Có | Có |
| Xem lịch sử và thống kê cá nhân | Không | Có | Có |
| Quản lý bộ câu hỏi và đáp án | Không | Không | Có |
| Xem thống kê toàn hệ thống | Không | Không | Có |

Khách được nhận diện bằng cookie phiên do máy chủ cấp, dùng chung giữa các tab của cùng một trình duyệt. Khi mọi kết nối WebSocket của khách bị ngắt, hệ thống cho phép khôi phục trong **15 giây tính từ lúc máy chủ phát hiện ngắt kết nối**. Sau thời hạn đó, phiên khách hết quyền tham gia trận cũ. Cookie phiên có thể được trình duyệt khôi phục khi mở lại, nhưng danh tính khách trên Server vẫn tuân theo thời hạn nêu trên. Người chơi đã đăng nhập có thể tiếp tục dùng tài khoản của mình trong suốt thời gian phòng còn tồn tại.

Hệ thống không yêu cầu đăng nhập để chơi bằng mã phòng. User đăng ký bằng tên đăng nhập và mật khẩu; Admin được cấp quyền quản trị riêng và đồng thời có tất cả quyền của User. Các trận đã chơi với tư cách Guest không được gắn ngược vào tài khoản đăng ký sau đó.

### 2.1. Kiến trúc

![Kiến trúc QuizPulse](./statics/diagram.svg)

```text
Chrome / Firefox / Edge
    | HTTPS/HTTP, STOMP over WebSocket
    v
Nginx (static HTML/CSS/JS, /api + /ws reverse proxy)
    |
    +--> Spring Boot
          |-- Spring Security (session, BCrypt, CSRF, RBAC)
          |-- Auth / User / Guest session
          |-- Room Service + Game Engine + Room State Factory
          |-- STOMP gateway (room-scoped identity, private destinations)
          |-- Catalog and Match Repositories (Spring Data JPA)
          |
          +--> MySQL (users, quiz_sets, questions, game_sessions, game_players, game_answers)
```

### 2.2. Vòng đời phòng chơi

```text
LOBBY --> COUNTDOWN --> QUESTION_OPEN --> ANSWER_REVEAL
                                ^                |
                                |                v
                                +-- LEADERBOARD -+
                                             |
                                           FINISHED
```

- `LOBBY`: Host chờ ít nhất hai người chơi và tất cả đã sẵn sàng.
- `COUNTDOWN`: đếm ngược ba giây do Server điều khiển.
- `QUESTION_OPEN`: chỉ ghi nhận câu trả lời tới trước `deadlineAt`; tối đa một đáp án hợp lệ cho mỗi người mỗi vòng.
- `ANSWER_REVEAL`: công bố đáp án và điểm sau khi Server đóng câu hỏi.
- `LEADERBOARD`: bảng xếp hạng của vòng; chuyển câu tiếp theo tự động.
- `FINISHED`: lưu kết quả vào MySQL; nếu lưu thất bại tạm thời, Server thử ghi lại khi phòng còn tồn tại.

Các thay đổi trạng thái của từng phòng được tuần tự hóa bằng `synchronized(room)`. `roundId`, `requestId` và `stateVersion` giúp xử lý trả lời trùng và sự kiện đến muộn. Người chơi nhận dữ liệu qua kênh cá nhân, không subscribe một topic công khai của phòng.

**Giới hạn:** Có một Spring Boot Server, không có cơ chế multi-server. Phòng đang chơi được lưu trong RAM; Server restart sẽ làm mất trận đang diễn ra. Tài khoản, ngân hàng câu hỏi và lịch sử trận đã hoàn thành được lưu trong MySQL.

## 3. Công nghệ sử dụng

| Thành phần | Công nghệ |
|---|---|
| Server | Java 17, Spring Boot 3.5.6 |
| Xác thực, phân quyền | Spring Security, HttpOnly session cookie, BCrypt, CSRF token |
| Truyền thời gian thực | Spring WebSocket, STOMP.js 7.2.1 |
| Database | MySQL 8.4, Spring Data JPA, Flyway |
| Client | HTML, CSS (một file `style.css`), JavaScript ES modules |
| Thư viện giao diện | Chart.js 4.5.1, Bootstrap Icons 1.13.1 |
| Web server | Nginx reverse proxy |
| Tích hợp | Docker Compose |
| Kiểm thử | JUnit 5, Mockito, Spring Test, kiểm thử thủ công nhiều trình duyệt |

## 4. Hướng dẫn chạy dự án

Cần Docker Desktop có Compose V2, hoặc Docker Engine kèm Compose plugin. Cổng mặc định của giao diện là `8080`.

Mở PowerShell tại thư mục chứa `compose.yaml`, bật Docker Desktop và chạy các lệnh sau. Lệnh đầu tạo `.env` nếu chưa có.

```powershell
if (-not (Test-Path -LiteralPath '.env')) {
    Copy-Item -LiteralPath '.env.example' -Destination '.env'
}
docker compose up --build
```

Docker build Spring Boot và frontend, sau đó khởi động MySQL, Spring Boot và Nginx. Flyway tạo schema qua các migration `V1`, `V2`, `V3` và nạp sẵn ba bộ đề. Khi `server` đã khởi động, mở **http://localhost:8080**. Nếu cổng đã được dùng, đổi `WEB_PORT` trong `.env` và mở địa chỉ theo cổng mới.

Để chạy nền và đợi các dịch vụ sẵn sàng, dùng `docker compose up --build -d --wait`. Xem trạng thái và log bằng `docker compose ps` và `docker compose logs -f server client`.

### 4.1. Tài khoản

Đăng ký User trực tiếp trên website. Tài khoản Admin đầu tiên được tạo từ các giá trị trong `.env`. Bản mẫu dùng thông tin sau cho demo local.

```dotenv
ADMIN_USERNAME=admin
ADMIN_PASSWORD=change_this_password_for_local_demo_123
```

Nếu muốn dùng mật khẩu Admin riêng, sửa `ADMIN_PASSWORD` trước lần khởi động đầu tiên. Với cơ sở dữ liệu đã có tài khoản Admin, cần dùng mật khẩu đã thiết lập khi tạo tài khoản đó.

Database và tài khoản được lưu trên volume `mysql_data`. Để kết thúc:

```bash
docker compose down
```

Lệnh trên giữ dữ liệu. Chỉ dùng `docker compose down -v` khi muốn xóa toàn bộ dữ liệu MySQL và khởi tạo lại từ đầu.

### 4.2. Build và kiểm thử riêng backend

Khi có Java 17 và Maven 3.9 trên máy phát triển:

```bash
cd source/server
mvn test
mvn package
```

Xem [kiểm thử backend](./docs/TESTING.md) và các bước tự kiểm thử trên trình duyệt trong mục 7.

## 5. Giao tiếp và giao thức

Xem thêm [hợp đồng REST API](./docs/API_CONTRACT.md) và [giao thức WebSocket](./docs/WEBSOCKET_PROTOCOL.md).

Nginx sử dụng chung một origin cho REST và WebSocket. Các lệnh `POST`, `PUT`, `DELETE` dùng `X-CSRF-TOKEN` lấy từ `GET /api/auth/session`. Browser tự gửi cookie `JSESSIONID` và `QP_GUEST`; JavaScript **không lưu mật khẩu hay Guest token trong localStorage**.

### 5.1. REST API

| Endpoint | Method | Quyền | Mục đích |
|---|---|---|---|
| `/api/auth/session` | GET | Mọi người | Vai trò, tên đăng nhập và CSRF token; cấp cookie Guest nếu cần |
| `/api/auth/register` | POST | Khách | Đăng ký username/password và đăng nhập |
| `/api/auth/login` | POST | Khách | Đăng nhập |
| `/api/auth/logout` | POST | User/Admin | Đăng xuất (phải rời phòng trước) |
| `/api/quizzes` | GET | Mọi người | Danh sách bộ đề đã xuất bản |
| `/api/rooms/current` | GET | Mọi người | Khôi phục phòng đang tham gia theo danh tính cookie/account |
| `/api/rooms` | POST | User/Admin | Tạo phòng |
| `/api/rooms/{code}/join` | POST | Mọi người | Tham gia phòng ở trạng thái Lobby |
| `/api/rooms/{code}/state` | GET | Thành viên phòng | Snapshot trạng thái và thông tin cá nhân |
| `/api/rooms/{code}/ready` | POST | Thành viên phòng | Cập nhật sẵn sàng |
| `/api/rooms/{code}/start` | POST | Host | Bắt đầu trận |
| `/api/rooms/{code}/kick` | POST | Host | Loại người chơi khỏi Lobby |
| `/api/rooms/{code}/leave` | POST | Thành viên phòng | Chủ động rời phòng, vô hiệu hóa phiên cũ |
| `/api/rooms/{code}/close` | POST | Host | Đóng phòng |
| `/api/me/history` | GET | User/Admin | Các trận của tài khoản hiện tại |
| `/api/me/history/{id}` | GET | User/Admin | Chi tiết trận của tài khoản hiện tại |
| `/api/me/stats` | GET | User/Admin | Điểm và thống kê cá nhân |
| `/api/me/stats/daily` | GET | User/Admin | Hoạt động cá nhân trong 14 ngày |
| `/api/admin/quizzes` và `/api/admin/quizzes/{id}` | GET/POST/PUT/DELETE | Admin | Quản lý bộ đề |
| `/api/admin/quizzes/{id}/questions` | GET/POST | Admin | Liệt kê và thêm câu hỏi |
| `/api/admin/questions/{id}` | PUT/DELETE | Admin | Sửa và xóa câu hỏi |
| `/api/admin/stats`, `/api/admin/stats/daily` | GET | Admin | Thống kê hệ thống |
| `/api/admin/history`, `/api/admin/history/{id}` | GET | Admin | Tra cứu lịch sử toàn hệ thống |
| `/api/time` | GET | Mọi người | Đồng bộ đồng hồ Client |

Sau `POST /api/auth/login` hoặc `/register`, frontend lấy lại CSRF token qua `GET /api/auth/session` vì phiên HTTP được thay mới. REST điều khiển phòng yêu cầu `X-Player-Token` **và** cookie danh tính khớp với người chơi; token đơn lẻ không đủ.

### 5.2. STOMP/WebSocket

- Handshake: `GET /ws` (HTTP upgrade). Same-origin; thông tin cookie được gắn với WebSocket session.
- `CONNECT`: `roomCode`, `playerToken` trong native headers. Server xác thực cả token lẫn danh tính từ HTTP handshake.
- `SUBSCRIBE /user/queue/room`: nhận sự kiện `ROOM_STATE` có `stateVersion`, `roundId`, `deadlineAt`, người chơi và nội dung câu hỏi.
- `SUBSCRIBE /user/queue/acks`: nhận `ANSWER_ACK`, `REMOVED`, `ROOM_CLOSED`.
- `SEND /app/rooms/{code}/answer`: gửi `{ "roundId": "...", "requestId": "...", "option": 0 }`.

`option` có giá trị `0..3`. Server chỉ trả `correctOption` khi câu hỏi đã đóng. Khi reconnect, Client subscribe lại và gọi REST snapshot để bù các sự kiện bị bỏ lỡ.

### 5.3. Chấm điểm và xử lý đồng thời

Đáp án đúng được điểm cơ bản và thưởng thêm theo tốc độ (`ScoreCalculator`). Thời gian nhận hợp lệ được tính tại Server. Với các câu trả lời trùng trong một vòng, lựa chọn đầu tiên được giữ nguyên. Mỗi phòng có khóa đồng bộ riêng, vì vậy các phòng không chặn nhau khi xử lý đáp án.

## 6. Cấu trúc repository

```text
quiz-multiplayer/
├── README.md
├── INSTRUCTION.md                 # Giữ nguyên file giảng viên
├── .env.example
├── compose.yaml
├── docs/
│   ├── API_CONTRACT.md
│   ├── TESTING.md
│   └── WEBSOCKET_PROTOCOL.md
├── statics/
│   └── diagram.svg
└── source/
    ├── .gitignore
    ├── client/
    │   ├── README.md
    │   ├── index.html
    │   ├── style.css             # Một file CSS duy nhất
    │   ├── js/
    │   │   ├── core/            # API, trạng thái, tiện ích giao diện
    │   │   ├── services/        # WebSocket client
    │   │   ├── pages/           # Home, Room, Auth, History, Admin, Statistics
    │   │   ├── components/      # Thông báo và xác nhận
    │   │   └── main.js
    │   ├── nginx/
    │   └── Dockerfile
    └── server/
        ├── README.md
        ├── pom.xml
        ├── Dockerfile
        └── src/
            ├── main/java/vn/edu/ptit/quizpulse/
            │   ├── api/         # Exception và định dạng lỗi API
            │   ├── auth/        # Đăng ký, đăng nhập, khởi tạo Admin
            │   ├── security/    # Spring Security, Guest, session, rate limiter
            │   ├── user/        # User model/repository
            │   ├── catalog/     # Quản lý bộ đề: controller/service/repository
            │   ├── room/        # Room controller, Game Engine, Room Service
            │   ├── history/     # Controller, service và repository của lịch sử
            │   └── socket/      # WebSocket/STOMP transport và authorization
            ├── main/resources/db/migration/
            └── test/
```

## 7. Tự kiểm thử trên trình duyệt

1. Mở Chrome và Edge hoặc dùng hai hồ sơ trình duyệt độc lập. Đăng ký và đăng nhập User ở trình duyệt thứ nhất. Kiểm tra bộ đề có sẵn ở trang chủ.
2. Dùng User tạo phòng và sao chép mã. Mở trình duyệt thứ hai ở chế độ Guest, nhập mã cùng biệt danh rồi bấm **Tôi đã sẵn sàng**. Ở cửa sổ Host, bấm **Bắt đầu trò chơi**.
3. Trả lời một câu ở cả hai trình duyệt và kiểm tra đồng hồ, đáp án và bảng xếp hạng. Thử bấm đáp án lần nữa và để một câu khác hết giờ.
4. Nhấn F5 trong khi đang chơi để kiểm tra khôi phục phòng. Mở thêm một tab Guest trong cùng hồ sơ trình duyệt rồi đóng tab đó. Danh sách người chơi vẫn chỉ có một Guest.
5. Chơi đến hết trận và mở **Lịch sử của tôi** bằng User. Đăng nhập Admin ở một hồ sơ khác để kiểm tra **Thống kê hệ thống** và thử tạo, sửa, xóa bộ đề và câu hỏi trong **Ngân hàng câu hỏi**.
6. Dừng bằng `docker compose down` rồi chạy lại. Đăng nhập cùng tài khoản để kiểm tra lịch sử vẫn còn.

Để kiểm tra chuyển chủ phòng, cho hai tài khoản đã đăng nhập cùng vào phòng chờ, sau đó đóng toàn bộ tab của Host. Khi máy chủ đã nhận ra mất kết nối và hết thời gian chờ, User còn online được chuyển quyền Host.

Để kiểm tra Guest hết hạn sau khi đổi phòng, cho Guest vào phòng A, để Host đóng phòng A, rồi dùng cùng phiên Guest để vào phòng B. Đóng mọi tab của Guest và đợi quá 15 giây kể từ lúc máy chủ ghi nhận ngắt kết nối. Guest sẽ biến mất khỏi danh sách người chơi của phòng B.

## 8. Hướng phát triển thêm

- Khôi phục trận đang diễn ra khi Server khởi động lại.
- Nhiều instance Server với session/game-state store dùng chung.
- Trang quản lý tài khoản nâng cao, reset mật khẩu qua email.
- Load test WebSocket và giám sát độ trễ ở nhiều mức tải.

## 9. Tài liệu tham khảo

- [Spring WebSocket STOMP](https://docs.spring.io/spring-framework/reference/web/websocket/stomp.html)
- [Spring Security](https://docs.spring.io/spring-security/reference/)
- [Docker Compose](https://docs.docker.com/compose/)
- [Flyway](https://documentation.red-gate.com/flyway)
- [STOMP.js](https://stomp-js.github.io/)

`INSTRUCTION.md` do giảng viên cung cấp được giữ nguyên nội dung.
