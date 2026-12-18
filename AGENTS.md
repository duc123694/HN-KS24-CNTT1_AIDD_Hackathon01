# Project Conventions for AI Agents (`AGENTS.md`)

Tài liệu này quy định các nguyên tắc bắt buộc và có thể kiểm chứng trực tiếp trên mã nguồn khi AI Agent phát triển dự án `cateringbox-order`.

## 1. Kiến trúc & Công nghệ
- **Backend:** Java 17, Spring Boot 3, Spring Data JPA (`spring.jpa.hibernate.ddl-auto=update`), MySQL 8, chạy ở cổng `8080` bằng `.\gradlew.bat bootRun` (đứng từ thư mục `cateringbox-order/backend/` để nạp `../.env`).
- **Frontend:** React + Vite, chạy ở cổng `5173` (`npm run dev`), build kiểm chứng bằng `npm run build` tại `cateringbox-order/frontend/`.
- **Tự động tạo bảng mới:** Mọi bảng mới (như bảng lịch sử tăng suất `meal_order_modifications`) **bắt buộc** khai báo bằng JPA `@Entity` để Hibernate tự tạo lại bảng ngay cả khi CSDL bị reset bằng `database/init.sql` gốc hoặc bộ dữ liệu chấm thi khác.

## 2. Quy ước đặt tên & Kiểu dữ liệu (Kiểm chứng được)
- **Ngôn ngữ định danh:** 100% tên tệp, lớp, phương thức, biến, bảng, cột mới phải đặt bằng **tiếng Anh có nghĩa** (`camelCase` trong Java/JS, `snake_case` cho bảng/cột MySQL).
- **Tiền tệ & Số lượng:**
  - Mọi giá trị tiền tệ (`unitPrice`, `baseAmount`, `addedAmount`, `fee`, `serviceFee`, `vatAmount`, `totalAmount`, `revenue`) là **số nguyên VND** (`int`/`long`), tuyệt đối không lưu hay trả về số thực (`float`/`double`).
  - Các phép nhân tỷ lệ phần trăm/làm tròn tiền tệ và tỷ lệ lấp đầy phải thực hiện bằng số học nguyên `long` (hoặc `BigDecimal` với `RoundingMode`) để không bị sai số dấu phẩy động hoặc tràn số `int`.
- **Thời gian hệ thống (`TODAY`):**
  - Luôn lấy ngày hiện tại qua `MealOrderService.getToday()` (đọc cấu hình `cateringbox.today` từ `CATERINGBOX_TODAY` trong `.env`, mặc định `2026-12-16`).
  - **Cấm** dùng `LocalDate.now()`, `new Date()` hay `CURDATE()` cho logic nghiệp vụ ngày giao.
  - **Cấm** hardcode `id`, tên công ty, ngày cụ thể hoặc số tiền của dữ liệu mẫu `init.sql` vào logic xử lý.

## 3. Quy ước API & Xử lý lỗi
- **Định dạng lỗi thống nhất:** Mọi lỗi trả về JSON `{ "error": "<thông báo rõ ràng>" }` thông qua `ApiException` và `GlobalExceptionHandler` có sẵn.
- **Mã trạng thái HTTP chuẩn:**
  - `200 OK` / `201 Created`: Thành công.
  - `400 Bad Request`: Tham số thiếu, sai kiểu dữ liệu, sai định dạng ngày `YYYY-MM-DD` (dùng `parseStrictDate`), hoặc giá trị ngoài miền hợp lệ (VD: `lateMinutes < 0`, `newQuantity <= quantity`, thêm `> 30` suất).
  - `404 Not Found`: Không tìm thấy đơn đặt suất ăn hoặc món ăn theo `id`.
  - `409 Conflict`: Vi phạm trạng thái đơn, vi phạm quy tắc ngày giao/giờ chốt bếp, vượt quá số lần tăng suất tối đa, hoặc vượt số suất còn lại trong ngày.

## 4. An toàn kho mã & Phạm vi tệp
- **Không chạm vào tệp cấm sửa:** Tuyệt đối không sửa `sample-agent.diff`, không thay đổi giá trị `CATERINGBOX_TODAY=2026-12-16` trong `.env`, không làm hỏng các API và chức năng UI có sẵn (`GET /api/menu-items`, `GET /api/orders`, `POST /api/orders` tối thiểu 5 suất).
- **Không đưa rác/bí mật vào Git:** Kiểm tra `git status` trước mỗi commit; tuyệt đối không commit `.env`, `backend/build/`, `backend/.gradle/`, `frontend/node_modules/`, `frontend/dist/`.
