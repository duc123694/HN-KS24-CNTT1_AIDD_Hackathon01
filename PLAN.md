# Kế hoạch Triển khai & Kiểm chứng (`PLAN.md`)

Dự án được chia thành 4 bước nhỏ độc lập, mỗi bước hoàn thành cả Backend, MySQL (JPA) và React, được kiểm chứng bằng chạy thật trước khi `git commit`.

---

## Bước 1: Triển khai Mục 4.1 (Sửa lỗi tạo đơn, lọc ngày giao, xác nhận đơn)

### Phạm vi tệp dự kiến sửa/thêm
- **Backend:**
  - `MealOrderRepository.java`: thêm truy vấn/hàm hỗ trợ tính tổng suất giữ chỗ theo món & ngày giao.
  - `MealOrderService.java`: bổ sung kiểm tra `remaining` trong `createOrder`, thêm lọc `date` trong `listOrders`, thêm `confirmOrder(Long id)`.
  - `MealOrderController.java`: thêm query param `date` vào `GET /api/orders`, thêm endpoint `POST /api/orders/{id}/confirm`.
- **Frontend:**
  - `src/api/ordersApi.js`: cập nhật hàm lấy danh sách đơn có `date`, thêm hàm `confirmOrder(id)`.
  - `src/App.jsx`, `src/styles.css`: thêm ô chọn ngày giao lọc kết hợp trạng thái, thêm nút **Xác nhận** trên bảng đơn.

### Cách kiểm chứng
1. **Tạo đơn vượt suất còn lại (kỳ vọng `409`) & đúng bằng suất còn lại (kỳ vọng `201`):**
   - Món 4 (`dailyLimit = 30`), ngày `2026-12-19` đơn `#4` giữ `25` suất (còn `5` suất):
   - `curl.exe -i -X POST http://localhost:8080/api/orders -H "Content-Type: application/json" -d "{\"companyName\":\"Test Co\",\"menuItemId\":4,\"deliveryDate\":\"2026-12-19\",\"quantity\":10}"` → `409`.
   - Đổi `"quantity":5` → `201`.
2. **Lọc ngày giao & trạng thái:**
   - `curl.exe -i "http://localhost:8080/api/orders?date=2026-12-18"` → trả `#5, #6, #7, #8`.
   - `curl.exe -i "http://localhost:8080/api/orders?date=2026-12-18&status=PENDING"` → trả `#5, #7`.
   - `curl.exe -i "http://localhost:8080/api/orders?date=2026-13-01"` → `400`.
3. **Xác nhận đơn:**
   - `curl.exe -i -X POST http://localhost:8080/api/orders/2/confirm` (đơn `#2` `PENDING`, ngày `2026-12-16` == `TODAY`) → `200`, trạng thái `CONFIRMED`.
   - Gọi lại lần nữa trên `#2` → `409`; gọi trên `#999` → `404`.
4. **UI & Build:** Thao tác lọc ngày + bấm Xác nhận trên trình duyệt; chạy `npm run build` xanh. Commit Bước 1.

---

## Bước 2: Triển khai Mục 4.2 (Tăng số suất có tính phí và lưu lịch sử)

### Phạm vi tệp dự kiến sửa/thêm
- **Backend:**
  - `model/OrderModification.java`: JPA Entity bảng `meal_order_modifications`.
  - `repository/OrderModificationRepository.java`: truy vấn lịch sử theo `orderId`.
  - `dto/IncreaseOrderRequest.java`, `dto/IncreaseOrderResponse.java`: DTO request/response tăng suất.
  - `service/MealOrderService.java`: thêm `increaseOrderQuantity(Long id, IncreaseOrderRequest req)` (bao gồm quy tắc tự quyết chặn `deliveryDate <= TODAY + 1`) và `getOrderHistory(Long id)`.
  - `controller/MealOrderController.java`: thêm `POST /api/orders/{id}/increase` và `GET /api/orders/{id}/history`.
- **Frontend:**
  - `src/api/ordersApi.js`: thêm `increaseOrder(id, newQuantity)` và `fetchOrderHistory(id)`.
  - `src/App.jsx`, `src/styles.css`: thêm form/modal **Tăng suất** và khu vực xem **Lịch sử tăng suất** của từng đơn.

### Cách kiểm chứng
1. **Tăng 1–10 suất & từ 11 suất trở lên:**
   - Đơn `#21` (món 4, ngày `2026-12-23`, `10` suất, `unitPrice = 40000`, còn lại `20` suất):
   - Tăng lên `15` (+5 suất): `fee = 5 * 40000 = 200000` → `200`.
   - Đơn `#10` (món 3, ngày `2026-12-21`, `20` suất, `unitPrice = 55000`, còn lại `20` suất): tăng lên `35` (+15 suất) → `fee = 10*55000 + 5*49500 = 797500` → `200`.
2. **Các ca chặn lỗi:**
   - Vượt suất còn lại: Đơn `#5` (món 1, ngày `2026-12-18`, `#5+#6 = 55/60`, còn `5` suất), tăng từ `40` lên `46` → `409`.
   - Quá 2 lần: Đơn `#9` (`modify_count = 2`), gọi tăng suất → `409`.
   - Qua giờ chốt bếp (Quy tắc tự quyết): Đơn `#3` (ngày `2026-12-17` = `TODAY + 1`), gọi tăng suất → `409`.
   - Đã tới ngày giao: Đơn `#1` (ngày `2026-12-16` = `TODAY`) → `409`.
   - Sai `newQuantity` (nhỏ hơn/bằng cũ hoặc thêm `> 30`) → `400`.
3. **Lưu trữ bền vững:** Gọi `GET /api/orders/{id}/history` và F5 trình duyệt kiểm tra lịch sử vẫn còn. Commit Bước 2.

---

## Bước 3: Triển khai Mục 4.3 (Giao đơn, tính phí dịch vụ, VAT và báo cáo)

### Phạm vi tệp dự kiến sửa/thêm
- **Backend:**
  - `dto/DeliverOrderRequest.java`, `dto/DailyReportResponse.java`.
  - `service/MealOrderService.java`: thêm `deliverOrder(Long id, DeliverOrderRequest req)` và `getDailyReport(String rawDate)`.
  - `controller/MealOrderController.java` (hoặc `ReportController.java`): thêm `POST /api/orders/{id}/deliver` và `GET /api/reports/daily`.
- **Frontend:**
  - `src/api/ordersApi.js`: thêm `deliverOrder(id, lateMinutes)` và `fetchDailyReport(date)`.
  - `src/App.jsx`, `src/styles.css`: thêm thao tác **Giao đơn** (nhập phút trễ) và thẻ **Báo cáo theo ngày giao**.

### Cách kiểm chứng
1. **Giao đơn đúng giờ & làm tròn phí/VAT:**
   - Đơn `#1` (`CONFIRMED`, ngày `2026-12-16`, `baseAmount = 1350000`, `addedAmount = 0`):
   - `curl.exe -i -X POST http://localhost:8080/api/orders/1/deliver -H "Content-Type: application/json" -d "{\"lateMinutes\":0}"` → `200`, `serviceFee = 68000`, `vatAmount = 113000`, `totalAmount = 1531000`, `status = DELIVERED`.
   - Gọi tăng suất hoặc xác nhận lại đơn `#1` sau khi `DELIVERED` → `409`.
2. **Giao trễ ≥ 30 phút & các ca lỗi:**
   - Xác nhận đơn `#2` rồi giao với `{"lateMinutes": 30}` → `serviceFee = 0`, `vatAmount = 80000`, `totalAmount = 1080000`.
   - `lateMinutes = -5` → `400`; giao đơn chưa `CONFIRMED` hoặc ngày giao `!= TODAY` (VD `#10`) → `409`.
3. **Báo cáo ngày giao:**
   - `curl.exe -i "http://localhost:8080/api/reports/daily?date=2026-12-15"` → `4` đơn, `100` suất, lấp đầy `40%`, doanh thu `5338000`.
   - `curl.exe -i "http://localhost:8080/api/reports/daily?date=invalid"` → `400`.
4. **UI & Build:** Kiểm tra giao đơn và xem báo cáo trên trình duyệt, `npm run build` không lỗi. Commit Bước 3.

---

## Bước 4: Phản biện `sample-agent.diff`, Kiểm thử tổng thể & Hoàn thiện `submission.md`

### Công việc thực hiện
1. Phân tích `sample-agent.diff` (giữ nguyên tệp không sửa), xác định 3 lỗi nghiệp vụ, điền bảng Mục 5 trong `submission.md`.
2. Dừng Backend, nạp lại `database/init.sql` gốc, chạy lại Backend để xác nhận bảng lịch sử tự tạo đúng và mọi luồng 4.1–4.3 chạy trơn tru trên giao diện (Console không có lỗi đỏ).
3. Chạy bộ ca kiểm thử thật trên `init.sql` gốc, dán lệnh và output thật vào Mục 2, 3, 4 của `submission.md`.
4. Chạy `npm run build`, `git log --oneline`, `git diff --stat <commit-đầu> HEAD`, `git status`, điền Mục 1 & Mục 6 của `submission.md` và tạo commit hoàn thiện cuối cùng.
