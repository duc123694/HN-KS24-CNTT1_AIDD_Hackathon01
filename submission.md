# PHIẾU NỘP BÀI – HACKATHON 01

- **Mã đề:** 05
- **Họ và tên:**
- **Lớp:**
- **Link repository GitHub:**
- **Hệ điều hành:** (Windows / macOS)
- **Phiên bản Java, Node.js:**

---

## 1. Tài liệu chuẩn bị trước khi giao việc cho agent (mục 4.5)

Ghi đường dẫn các tệp quy ước dự án, đặc tả và kế hoạch trong repository (giảng viên chấm trực tiếp trên các tệp này). Ghi rõ tệp và mục chứa quyết định của bạn về trường hợp tăng suất sau giờ chốt bếp (mục 4.3):

```text
- Quy ước dự án cho agent: AGENTS.md
- Đặc tả nghiệp vụ & trường hợp biên: SPEC.md
  + Quyết định trường hợp tăng suất sau giờ chốt bếp (mục 4.3): xem SPEC.md -> "Mục 3. Quy tắc tự quyết (Mục 4.3 – Tăng suất cho đơn giao ngày mai sau giờ chốt bếp)" (Quyết định: KHÔNG cho phép tăng suất khi deliveryDate <= TODAY + 1, trả HTTP 409).
  + Phạm vi không làm: xem SPEC.md -> "Mục 4. Phạm vi không làm (Out of Scope)".
- Kế hoạch chia bước & kiểm chứng: PLAN.md
```

---

## 2. Bằng chứng chạy thật – mục 4.1 (Sửa lỗi tạo đơn, lọc theo ngày giao, xác nhận đơn)

Ghi đầu vào và kết quả chạy thật: ca thành công và ca lỗi (VD: tạo đơn vượt số suất còn lại, tạo đơn bằng đúng số suất còn lại, lọc ngày `2026-12-18` kèm trạng thái, ngày sai, xác nhận đơn đã qua ngày giao, xác nhận đơn không tồn tại).

```shell
# Ca 1: Tạo đơn vượt số suất còn lại (Món 4 giới hạn 30, ngày 2026-12-19 đơn #4 giữ 25 -> còn 5; đặt 10 -> 409)
'{"companyName":"Cong ty Test","menuItemId":4,"deliveryDate":"2026-12-19","quantity":10}' | curl.exe --noproxy "*" -s -i -X POST http://127.0.0.1:8080/api/orders -H "Content-Type: application/json" --data-binary "@-"

# Ca 2: Tạo đơn bằng đúng số suất còn lại (đặt đúng 5 suất -> 201 Created)
'{"companyName":"Cong ty Test","menuItemId":4,"deliveryDate":"2026-12-19","quantity":5}' | curl.exe --noproxy "*" -s -i -X POST http://127.0.0.1:8080/api/orders -H "Content-Type: application/json" --data-binary "@-"

# Ca 3: Tạo tiếp khi suất còn lại đã về 0 (-> 409)
'{"companyName":"Cong ty Test 2","menuItemId":4,"deliveryDate":"2026-12-19","quantity":5}' | curl.exe --noproxy "*" -s -i -X POST http://127.0.0.1:8080/api/orders -H "Content-Type: application/json" --data-binary "@-"

# Ca 4: Lọc theo ngày giao 2026-12-18 (-> 200, trả #5, #6, #7, #8)
curl.exe -s -i "http://localhost:8080/api/orders?date=2026-12-18"

# Ca 5: Lọc kết hợp date=2026-12-18 và status=PENDING (-> 200, trả #5, #7)
curl.exe -s -i "http://localhost:8080/api/orders?date=2026-12-18&status=PENDING"

# Ca 6: Lọc với ngày không hợp lệ 2026-13-01 (-> 400)
curl.exe -s -i "http://localhost:8080/api/orders?date=2026-13-01"

# Ca 7: Xác nhận đơn PENDING đúng ngày giao hôm nay #2 (deliveryDate = 2026-12-16 == TODAY -> 200, CONFIRMED)
curl.exe -s -i -X POST http://localhost:8080/api/orders/2/confirm

# Ca 8: Xác nhận lại đơn #2 đã CONFIRMED (-> 409) & đơn ngày đã qua #12 (-> 409)
curl.exe -s -i -X POST http://localhost:8080/api/orders/2/confirm
curl.exe -s -i -X POST http://localhost:8080/api/orders/12/confirm

# Ca 9: Xác nhận đơn không tồn tại #999 (-> 404)
curl.exe -s -i -X POST http://localhost:8080/api/orders/999/confirm
```

```text
# Kết quả Ca 1 (409 Conflict):
HTTP/1.1 409
Content-Type: application/json
{"error":"Requested quantity exceeds remaining servings (5 left)"}

# Kết quả Ca 2 (201 Created):
HTTP/1.1 201
Content-Type: application/json
{"order":{"id":23,"menuItem":{"id":4,"name":"Com chay thap cam","unitPrice":40000,"dailyLimit":30},"companyName":"Cong ty Test","deliveryDate":"2026-12-19","quantity":5,"unitPrice":40000,"baseAmount":200000,"status":"PENDING","modifyCount":0,"addedAmount":0,"lateMinutes":0,"serviceFee":0,"vatAmount":0,"totalAmount":0,"deliveredDate":null}}

# Kết quả Ca 3 (409 Conflict):
HTTP/1.1 409
Content-Type: application/json
{"error":"Requested quantity exceeds remaining servings (0 left)"}

# Kết quả Ca 4 (200 OK - trả 4 đơn #5, #6, #7, #8):
HTTP/1.1 200
Content-Type: application/json
{"orders":[{"id":5,"menuItem":{"id":1,"name":"Com ga xoi mo","unitPrice":45000,"dailyLimit":60},"companyName":"Cong ty Tan Tien","deliveryDate":"2026-12-18","quantity":40,"unitPrice":45000,"baseAmount":1800000,"status":"PENDING","modifyCount":0,"addedAmount":0,"lateMinutes":0,"serviceFee":0,"vatAmount":0,"totalAmount":0,"deliveredDate":null},{"id":6,"menuItem":{"id":1,"name":"Com ga xoi mo","unitPrice":45000,"dailyLimit":60},"companyName":"Cong ty Dai Duong","deliveryDate":"2026-12-18","quantity":15,"unitPrice":45000,"baseAmount":675000,"status":"CONFIRMED","modifyCount":0,"addedAmount":0,"lateMinutes":0,"serviceFee":0,"vatAmount":0,"totalAmount":0,"deliveredDate":null},{"id":7,"menuItem":{"id":5,"name":"Mi Quang tom thit","unitPrice":48000,"dailyLimit":40},"companyName":"Cong ty Nam Son","deliveryDate":"2026-12-18","quantity":20,"unitPrice":48000,"baseAmount":960000,"status":"PENDING","modifyCount":0,"addedAmount":0,"lateMinutes":0,"serviceFee":0,"vatAmount":0,"totalAmount":0,"deliveredDate":null},{"id":8,"menuItem":{"id":2,"name":"Com suon nuong","unitPrice":50000,"dailyLimit":50},"companyName":"Cong ty Bac Ha","deliveryDate":"2026-12-18","quantity":12,"unitPrice":50000,"baseAmount":600000,"status":"CANCELLED","modifyCount":0,"addedAmount":0,"lateMinutes":0,"serviceFee":0,"vatAmount":0,"totalAmount":0,"deliveredDate":null}]}

# Kết quả Ca 5 (200 OK - trả 2 đơn #5, #7):
HTTP/1.1 200
Content-Type: application/json
{"orders":[{"id":5,"menuItem":{"id":1,"name":"Com ga xoi mo","unitPrice":45000,"dailyLimit":60},"companyName":"Cong ty Tan Tien","deliveryDate":"2026-12-18","quantity":40,"unitPrice":45000,"baseAmount":1800000,"status":"PENDING","modifyCount":0,"addedAmount":0,"lateMinutes":0,"serviceFee":0,"vatAmount":0,"totalAmount":0,"deliveredDate":null},{"id":7,"menuItem":{"id":5,"name":"Mi Quang tom thit","unitPrice":48000,"dailyLimit":40},"companyName":"Cong ty Nam Son","deliveryDate":"2026-12-18","quantity":20,"unitPrice":48000,"baseAmount":960000,"status":"PENDING","modifyCount":0,"addedAmount":0,"lateMinutes":0,"serviceFee":0,"vatAmount":0,"totalAmount":0,"deliveredDate":null}]}

# Kết quả Ca 6 (400 Bad Request):
HTTP/1.1 400
Content-Type: application/json
{"error":"date is not a valid calendar date"}

# Kết quả Ca 7 (200 OK - đơn #2 chuyển sang CONFIRMED):
HTTP/1.1 200
Content-Type: application/json
{"order":{"id":2,"menuItem":{"id":2,"name":"Com suon nuong","unitPrice":50000,"dailyLimit":50},"companyName":"Cong ty Minh Long","deliveryDate":"2026-12-16","quantity":20,"unitPrice":50000,"baseAmount":1000000,"status":"CONFIRMED","modifyCount":0,"addedAmount":0,"lateMinutes":0,"serviceFee":0,"vatAmount":0,"totalAmount":0,"deliveredDate":null}}

# Kết quả Ca 8 (409 Conflict):
HTTP/1.1 409
Content-Type: application/json
{"error":"Only PENDING orders can be confirmed"}

# Kết quả Ca 9 (404 Not Found):
HTTP/1.1 404
Content-Type: application/json
{"error":"Order not found"}
```

---

## 3. Bằng chứng chạy thật – mục 4.2 (Tăng suất và lịch sử)

Ghi các ca: thêm 1–10 suất, thêm từ 11 suất, thêm vượt số suất còn lại, tăng suất lần 3, số suất mới sai, đơn đã tới ngày giao, xem lịch sử.

```shell
(Lệnh hoặc thao tác đã chạy)
```

```text
(Kết quả)
```

---

## 4. Bằng chứng chạy thật – mục 4.3 (Giao đơn và báo cáo)

Ghi các ca: giao đúng giờ, phí dịch vụ chạm trần, giao trễ từ 30 phút, số phút trễ sai, giao đơn chưa xác nhận hoặc chưa tới ngày giao, tăng suất sau giờ chốt bếp (theo quyết định của bạn), báo cáo một ngày, báo cáo sai tham số.

```shell
(Lệnh hoặc thao tác đã chạy)
```

```text
(Kết quả)
```

---

## 5. Phản biện mã agent – mục 4.4 (`sample-agent.diff`)

| STT | Đoạn mã lỗi | Hậu quả khi chạy thật (ví dụ bằng dữ liệu mẫu) | Cách sửa đúng |
|---|---|---|---|
| 1 | | | |
| 2 | | | |
| 3 | | | |

---

## 6. Git, phạm vi sửa và build (mục 4.5)

Dán kết quả `git log --oneline`, `git diff --stat <commit đầu> HEAD`, `git status` và `npm run build` (trong `frontend/`). Ghi 1–2 câu nhận xét: có tệp nào bị sửa ngoài phạm vi không.

```text
(Dán kết quả tại đây)
```
