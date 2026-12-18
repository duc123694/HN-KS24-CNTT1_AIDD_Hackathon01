# Đặc tả Nghiệp vụ & Kỹ thuật (`SPEC.md`)

## 1. Quy tắc nền tảng của hệ thống
- **Ngày hệ thống (`TODAY`):** Đọc từ `cateringbox.today` (`CATERINGBOX_TODAY` trong `.env`, mẫu là `2026-12-16`).
- **Trạng thái giữ suất:**
  - Giữ suất: `PENDING`, `CONFIRMED`, `DELIVERED`.
  - Không giữ suất: `CANCELLED`.
- **Công thức số suất còn lại (`remaining`) của món `M` trong ngày giao `D`:**
  `remaining(M, D) = M.dailyLimit - SUM(order.quantity)` với mọi `order` có `menuItemId = M.id`, `deliveryDate = D`, và `status IN (PENDING, CONFIRMED, DELIVERED)`.
  Số suất còn lại không bao giờ được âm (`remaining >= 0`).

---

## 2. Chi tiết Yêu cầu Nghiệp vụ & Trường hợp biên

### 2.1. Mục 4.1 – Sửa lỗi tạo đơn, lọc theo ngày giao và xác nhận đơn

#### A. Sửa lỗi tạo đơn (`POST /api/orders`)
- **Giữ nguyên kiểm tra cũ:** `companyName` không rỗng (`400`), `menuItemId` bắt buộc (`400`) và tồn tại (`404`), `deliveryDate` đúng `YYYY-MM-DD` và `deliveryDate > TODAY` (`400`), `quantity >= 5` (`400`).
- **Bổ sung kiểm tra suất còn lại:**
  - Tính `remaining` của `menuItemId` tại `deliveryDate`.
  - Biên lỗi: `quantity > remaining` → trả `409 Conflict` (`{ "error": "..." }`), không lưu đơn.
  - Biên thành công: `quantity == remaining` (và `>= 5`) → vẫn tạo thành công, trả `201 Created`.

#### B. Lọc đơn theo ngày giao kết hợp trạng thái (`GET /api/orders`)
- **Tham số query (tuỳ chọn):** `status` và `date` (`YYYY-MM-DD`).
- **Xử lý & Trường hợp biên:**
  - Nếu `date` rỗng hoặc không truyền: không lọc theo ngày.
  - Nếu `date` có truyền nhưng sai định dạng hoặc ngày không hợp lệ (VD `2026-13-01`, `2026-02-30`, `abc`): trả `400 Bad Request`.
  - Nếu truyền cả `status` và `date`: trả các đơn thoả đồng thời cả 2 điều kiện, sắp xếp `id` tăng dần.
- **Giao diện:** Có ô chọn ngày giao (`date`) hoạt động đồng thời với ô chọn trạng thái (`status`) và nút xoá bộ lọc ngày.

#### C. Xác nhận đơn (`POST /api/orders/{id}/confirm`)
- **Mục đích:** Chuyển trạng thái đơn từ `PENDING` sang `CONFIRMED`.
- **Trường hợp biên:**
  - Đơn `id` không tồn tại → `404 Not Found`.
  - `status != PENDING` (đã `CONFIRMED`, `DELIVERED`, hoặc `CANCELLED`) → `409 Conflict`.
  - `deliveryDate < TODAY` (ngày giao đã qua) → `409 Conflict`.
  - Biên hợp lệ: `status == PENDING` và `deliveryDate == TODAY` (đúng hôm nay) hoặc `deliveryDate > TODAY` → cập nhật `status = CONFIRMED`, trả `200 OK` kèm đối tượng đơn.
- **Giao diện:** Hiển thị nút **Xác nhận** cho đơn đang `PENDING` (hoặc xử lý báo lỗi rõ ràng).

---

### 2.2. Mục 4.2 – Tăng số suất có tính phí và lưu lịch sử

#### A. Thiết kế bảng lịch sử (`meal_order_modifications`)
Khai báo JPA Entity `OrderModification` ánh xạ bảng `meal_order_modifications`:
- `id` (`BIGINT`, PK, auto increment)
- `order_id` (`BIGINT`, FK tới `meal_orders.id`, `NOT NULL`)
- `old_quantity` (`INT`, `NOT NULL`)
- `new_quantity` (`INT`, `NOT NULL`)
- `added_quantity` (`INT`, `NOT NULL`)
- `fee` (`INT`, `NOT NULL`)
- `modified_date` (`DATE`, `NOT NULL` – lưu `TODAY`)

#### B. API Tăng suất (`POST /api/orders/{id}/increase`)
- **Input:** `{ "newQuantity": <integer> }`
- **Thứ tự kiểm tra & Trường hợp biên:**
  1. Đơn không tồn tại → `404 Not Found`.
  2. `status` là `DELIVERED` hoặc `CANCELLED` (không thuộc `PENDING`, `CONFIRMED`) → `409 Conflict`.
  3. `newQuantity` thiếu (`null`), không phải số nguyên, `newQuantity <= order.quantity`, hoặc `addedQuantity = newQuantity - order.quantity > 30` → `400 Bad Request` (biên `addedQuantity == 30` hợp lệ, `31` → `400`).
  4. Ngày giao đã tới hoặc đã qua (`deliveryDate <= TODAY`) → `409 Conflict`.
  5. Ngày giao là ngày mai (`deliveryDate == TODAY + 1`, đã qua giờ chốt bếp): chặn trả `409 Conflict` theo **Mục 3 (Quy tắc tự quyết)** bên dưới.
  6. Số lần tăng suất `order.modifyCount >= 2` (đã tăng đủ 2 lần) → `409 Conflict`.
  7. Kiểm tra suất còn lại: tính `remaining` hiện tại của món trong `deliveryDate` (lưu ý `remaining` đã trừ `order.quantity` hiện tại và không tính đơn `CANCELLED`).
     - Nếu `addedQuantity > remaining` → `409 Conflict`, đơn giữ nguyên không đổi.
     - Biên hợp lệ: `addedQuantity == remaining` → cho phép tăng.
- **Công thức phí tăng suất (`fee`) cho mỗi lần tăng (tính theo `order.unitPrice`):**
  - Đặt `added = newQuantity - order.quantity`.
  - Nếu `added <= 10`: `fee = added * unitPrice`.
  - Nếu `added > 10`: `fee = 10 * unitPrice + ((added - 10) * unitPrice * 90) / 100` (lưu ý đơn giá VND chẵn chục/nghìn; nếu có lẻ dùng làm tròn số nguyên chuẩn).
- **Cập nhật khi thành công:**
  - `order.quantity = newQuantity`
  - `order.modifyCount = order.modifyCount + 1`
  - `order.addedAmount = order.addedAmount + fee`
  - Lưu bản ghi mới vào `meal_order_modifications`.
  - Trả `200 OK` gồm: `{ "order": <MealOrder>, "fee": <int>, "history": [<OrderModification>, ...] }`.

#### C. API Xem lịch sử tăng suất (`GET /api/orders/{id}/history`)
- Đơn không tồn tại → `404 Not Found`.
- Trả danh sách lịch sử tăng suất của đơn `id` từ MySQL sắp xếp theo `id` tăng dần (`200 OK`).
- **Giao diện:** Có nút **Tăng suất** và nút/khung xem **Lịch sử tăng suất** cho từng đơn; tải lại trang (F5) vẫn hiển thị đầy đủ lịch sử từ MySQL.

---

### 2.3. Mục 4.3 – Giao đơn, tính phí dịch vụ, VAT và báo cáo

#### A. API Giao đơn (`POST /api/orders/{id}/deliver`)
- **Input:** Body JSON tuỳ chọn `{ "lateMinutes": <integer> }` (nếu body rỗng hoặc `lateMinutes` là `null` → mặc định `0`).
- **Trường hợp biên:**
  1. Đơn không tồn tại → `404 Not Found`.
  2. `status != CONFIRMED` (VD `PENDING`, `DELIVERED`, `CANCELLED`) → `409 Conflict`.
  3. `deliveryDate != TODAY` (chưa tới ngày giao hoặc đã qua ngày giao) → `409 Conflict`.
  4. `lateMinutes < 0` hoặc sai kiểu số nguyên (chuỗi chữ, số thập phân) → `400 Bad Request`.
- **Công thức tính tiền (dùng toán số nguyên `long`):**
  - `subtotal = baseAmount + addedAmount`
  - `serviceFee`:
    - Nếu `lateMinutes >= 30`: `serviceFee = 0` (biên `lateMinutes == 29` vẫn tính phí bình thường; `lateMinutes == 30` miễn phí).
    - Nếu `lateMinutes < 30`: `5%` của `subtotal` làm tròn **lên** đến hàng nghìn, trần tối đa `150_000`:
      - Tính `rawFivePercent = subtotal * 5L` (tức `subtotal * 5% * 100`).
      - Làm tròn lên hàng nghìn (`1000` tương ứng `100_000` ở thang `*100`):
        `roundedUpFee = ((subtotal * 5L + 99_999L) / 100_000L) * 1000L`.
        *(Kiểm chứng: `subtotal = 1_350_000` → `67_500` → `68_000`; `subtotal = 1_224_000` → `61_200` → `62_000`; `subtotal = 1_200_000` → `60_000` → `60_000`).*
      - Áp trần: `serviceFee = Math.min(150_000L, roundedUpFee)`.
  - `vatAmount`:
    - `8%` của `(subtotal + serviceFee)` làm tròn đến hàng nghìn **gần nhất** (phần lẻ từ `500` trở lên làm tròn lên):
      - `taxable = subtotal + serviceFee`.
      - `vatAmount = ((taxable * 8L + 50_000L) / 100_000L) * 1000L`.
      - *(Kiểm chứng: `taxable = 1_418_000` → `8% = 113_440` → `113_000`; nếu phần lẻ là `500` → `500 * 100 = 50_000` + `50_000` = `100_000` → làm tròn lên `1_000`).*
  - `totalAmount = subtotal + serviceFee + vatAmount`.
- **Cập nhật khi thành công:**
  - Lưu `lateMinutes`, `serviceFee`, `vatAmount`, `totalAmount`, `status = DELIVERED`, `deliveredDate = TODAY`.
  - Trả `200 OK` là đơn đã cập nhật.
  - Sau khi `DELIVERED`, mọi thao tác gọi lại `confirm`, `increase`, hoặc `deliver` trên đơn đó đều bị chặn `409 Conflict`.

#### B. API Báo cáo theo ngày giao (`GET /api/reports/daily?date=YYYY-MM-DD`)
- **Trường hợp biên:** Thiếu `date`, `date` rỗng hoặc sai định dạng/ngày không tồn tại → `400 Bad Request`.
- **Chỉ tiêu tính toán (chỉ tính các đơn `status == DELIVERED` có `deliveryDate == date`):**
  - `date`: ngày báo cáo (`YYYY-MM-DD`).
  - `deliveredOrders`: số lượng đơn `DELIVERED` trong ngày `date`.
  - `deliveredServings`: tổng `quantity` của các đơn đó (nếu không có đơn nào → `0`).
  - `totalDailyLimit`: tổng `dailyLimit` của tất cả các món trong `menu_items`.
  - `occupancyRate` (%): `deliveredServings * 100 / totalDailyLimit`, làm tròn đến số nguyên gần nhất (`0,5` làm tròn lên):
    - Nếu `totalDailyLimit == 0` → `0`.
    - Công thức nguyên không sai số: `(deliveredServings * 100L * 2L + totalDailyLimit) / (2L * totalDailyLimit)`.
    - *(Kiểm chứng: `100` suất / `250` → `40%`; `90` suất / `240` = `37.5%` → `(90*200 + 240)/480 = 18240/480 = 38%`).*
  - `revenue`: tổng `totalAmount` của các đơn `DELIVERED` trong ngày `date`.
- **Giao diện:** Có khu vực chọn ngày xem báo cáo và hiển thị rõ 4 chỉ số trên.

---

## 3. Quy tắc tự quyết (Mục 4.3 – Tăng suất cho đơn giao ngày mai sau giờ chốt bếp)

- **Câu hỏi nghiệp vụ:** Đề bài quy định bếp chốt số suất của ngày giao `D` lúc 15:00 ngày `D - 1`, và vì hệ thống chỉ lưu ngày (không lưu giờ) nên mọi đơn giao ngày mai (`deliveryDate == TODAY + 1`) đều coi là đã qua giờ chốt bếp. Vậy hệ thống **có cho phép tăng suất cho đơn giao ngày mai (`TODAY + 1`) hay không?**
- **Quyết định:** **KHÔNG cho phép tăng suất** đối với đơn có `deliveryDate == TODAY + 1`. Cụ thể, API tăng suất sẽ chặn mọi đơn có `deliveryDate <= TODAY + 1` và trả về mã lỗi **`409 Conflict`** với thông báo rõ ràng (ví dụ: `"Cannot increase quantity after kitchen cutoff time (deliveryDate must be at least 2 days after today)"`).
- **Lý do:**
  1. Bếp ăn công nghiệp phải chốt định lượng nguyên liệu tươi sống với nhà cung cấp từ 15:00 chiều hôm trước; nhận tăng suất sau giờ chốt bếp dễ gây thiếu hụt nguyên liệu hoặc trễ giờ giao hàng loạt (trễ ≥ 30 phút còn bị phạt miễn phí dịch vụ).
  2. Hệ thống không lưu giờ thực tế nên việc chặn dứt khoát tại mốc `TODAY + 1` đảm bảo an toàn vận hành và nhất quán dữ liệu.
- **Ca kiểm chứng (Test case):**
  - Giả định `TODAY = 2026-12-16` (theo `.env`), xét đơn mẫu `#3` trong `init.sql` (`menu_item_id = 3`, `delivery_date = 2026-12-17` tức `TODAY + 1`, `quantity = 25`, `status = CONFIRMED`).
  - Đầu vào: `POST /api/orders/3/increase` với body `{"newQuantity": 28}`.
  - Kết quả kỳ vọng: HTTP `409 Conflict`, JSON `{"error": "..."}`, số suất đơn `#3` trong CSDL giữ nguyên là `25` và `modifyCount` giữ nguyên `0`.

---

## 4. Phạm vi không làm (Out of Scope)
Để giữ kho mã sạch, đúng yêu cầu đề thi và không sửa lan ngoài phạm vi:
1. **Không** xây dựng chức năng đăng nhập, xác thực hay phân quyền người dùng (Authentication/Authorization).
2. **Không** làm các API thêm/sửa/xoá món ăn trong thực đơn (`menu_items`).
3. **Không** làm chức năng huỷ đơn (`CANCELLED`), xoá đơn, hoặc giảm số suất ăn của đơn đã đặt.
4. **Không** thay đổi các quy tắc tạo đơn gốc đã đúng sẵn (tối thiểu `5` suất, `deliveryDate > TODAY`).
5. **Không** thêm thư viện UI nặng nề ngoài bộ React + CSS hiện có của dự án.
