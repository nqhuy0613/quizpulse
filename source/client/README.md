# QuizPulse Web Client

Client sử dụng HTML/CSS/JavaScript ES modules. Tất cả style nằm trong một file `style.css`; không dùng React/Vue.

## Cấu trúc

| Tệp hoặc thư mục | Mục đích |
|---|---|
| `index.html` | Shell, menu theo role, dialog và vùng nội dung |
| `style.css` | Toàn bộ layout, component và responsive CSS |
| `js/main.js` | Điều hướng, sự kiện, quản lý phiên phòng và tích hợp các module |
| `js/core/api.js` | REST client cùng origin, CSRF header, xử lý lỗi HTTP |
| `js/core/state.js` | Trạng thái hiện tại của ứng dụng |
| `js/core/ui.js` | Escape HTML, định dạng và các UI helper |
| `js/services/room-socket.js` | STOMP kết nối lại, subscribe/sending message |
| `js/pages/` | Các trang Home, Auth, Room, History, Admin, Statistics |
| `js/components/feedback.js` | Toast thông báo và confirm dialog |
| `nginx/default.conf` | Static hosting và reverse proxy `/api`, `/ws` |

## Vòng đời phiên

Client luôn gọi `/api/auth/session` để lấy trạng thái đăng nhập và CSRF token, sau đó `/api/rooms/current` để hỏi Server xem có phòng đang tham gia không. Client không lưu `playerToken` vào Web Storage; token được sử dụng trong bộ nhớ và khôi phục lại từ API khi mở tab hoặc F5. Guest cookie `QP_GUEST` được đặt `HttpOnly` và các tab cùng trình duyệt dùng chung. Khi socket mất kết nối, STOMP.js reconnect và Client tải snapshot mới nhất để tránh dùng trạng thái cũ.

## Chạy

Từ repository root, chạy `docker compose up --build` rồi truy cập `http://localhost:8080`. Nginx phân phối HTML/CSS/JS và các thư viện frontend nội bộ, đồng thời chuyển tiếp REST/STOMP đến Spring Boot.
