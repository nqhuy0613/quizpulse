# QuizPulse

**Đề tài đã đăng ký:** Quiz Multiplayer thời gian thực sử dụng WebSocket.

QuizPulse là dự án bài tập lớn môn Lập trình mạng. Mục tiêu của dự án là cho phép nhiều người cùng chơi trắc nghiệm theo phòng, gửi đáp án theo thời gian thực và xem bảng xếp hạng. Máy chủ quản lý trạng thái phòng, thời hạn trả lời và điểm số.

## Thông tin nhóm

**Tên nhóm:** [Điền tên nhóm]

| Thành viên | Họ và tên | MSSV | Email | Phần đảm nhiệm |
|---|---|---|---|---|
| Người A | [Họ tên] | [MSSV] | [Email] | Khởi tạo repository và soạn hợp đồng giao tiếp. Phát triển backend và kiểm thử backend. |
| Người B | [Họ tên] | [MSSV] | [Email] | Review Phase 01. Phát triển frontend và kiểm thử tích hợp. |

## Kiến trúc

Spring Boot cung cấp REST API qua HTTP và trao đổi sự kiện thời gian thực qua STOMP trên WebSocket. MySQL lưu tài khoản, bộ câu hỏi và kết quả trận đấu. Khi tích hợp frontend, Nginx sẽ phục vụ giao diện và chuyển tiếp yêu cầu tới Spring Boot.

Xem [sơ đồ kiến trúc QuizPulse](statics/diagram.svg).

## Cấu trúc repository

- `source/client/` chứa phần giao diện trình duyệt.
- `source/server/` chứa phần backend.
- `docs/` chứa hợp đồng giao tiếp và hướng dẫn kiểm thử.
- `statics/` chứa sơ đồ và tài nguyên minh họa.
- `INSTRUCTION.md` chứa hướng dẫn của giảng viên.

## Quy trình Git

1. Tạo nhánh công việc từ `develop`.
2. Commit các thay đổi có cùng mục đích và chạy kiểm thử.
3. Merge nhánh công việc vào `develop` bằng `--no-ff` với thông điệp mô tả phần đã hoàn tất.
4. Khi toàn bộ dự án sẵn sàng, mở Pull Request từ `develop` vào `main`.

## Chạy và kiểm tra backend

Xem [hướng dẫn chạy Spring Boot và MySQL](source/server/README.md) và [kịch bản kiểm thử backend](docs/TESTING.md).

Frontend tích hợp theo [hợp đồng REST API](docs/API_CONTRACT.md) và [giao thức WebSocket](docs/WEBSOCKET_PROTOCOL.md).
