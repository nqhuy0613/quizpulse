# Kiểm thử backend QuizPulse

Khởi động Spring Boot và MySQL theo [hướng dẫn backend](../source/server/README.md). Dùng [hợp đồng REST](API_CONTRACT.md) cho request HTTP và [giao thức WebSocket](WEBSOCKET_PROTOCOL.md) cho STOMP.

| Luồng | Cách kiểm tra | Kết quả mong đợi |
|---|---|---|
| Sức khỏe ứng dụng | Gọi `GET /actuator/health` và `GET /api/time` | Ứng dụng báo `UP` và trả thời gian máy chủ. |
| Phòng và điểm số | Chủ phòng bắt đầu trận. Gửi một đáp án hợp lệ, rồi gửi lại trong cùng vòng. | Điểm và đáp án được tính một lần. Trận tiến qua các trạng thái cho tới `FINISHED`. |
| Kết nối lại | Guest kết nối cùng danh tính trên hai phiên WebSocket. Đóng một phiên, sau đó đóng phiên còn lại và kết nối lại trước khi hết 15 giây. | Việc đóng một phiên vẫn giữ Guest online. Khi kết nối lại kịp thời, Guest giữ danh tính và trạng thái trong phòng. |
| Hết thời gian chờ | Chủ phòng và Guest mất kết nối trong phòng vẫn còn người chơi hợp lệ. Đợi quá 15 giây. | Guest hết hạn và chủ phòng được chuyển cho người chơi đang online đủ điều kiện. |
| Lưu trận đấu | Chơi đến hết trận, lấy `historyId` từ snapshot và gọi API chi tiết trận tương ứng. | Trận, người tham gia, điểm và đáp án khớp với diễn biến trận. |
| Phân quyền lịch sử | So sánh API cá nhân của người tham gia và tài khoản ngoài trận, sau đó gọi API tương ứng bằng Admin. | Người tham gia xem được lịch sử của mình. Tài khoản ngoài trận nhận `404` ở API chi tiết cá nhân. Admin xem được lịch sử chung. |
| Thống kê | Kiểm tra nhóm endpoint `/api/me/stats` và `/api/admin/stats` trước và sau trận. | Tổng số trận, điểm và lượt trả lời cập nhật theo phạm vi cá nhân hoặc toàn hệ thống. |

Workflow `Backend verification` chạy build và kiểm thử Maven trên GitHub Actions. Thực hiện các kịch bản REST/STOMP với MySQL khi kiểm tra tích hợp. Kiểm thử thao tác trên trình duyệt thuộc bước tích hợp frontend.
