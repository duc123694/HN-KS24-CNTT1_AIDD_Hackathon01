# PHIẾU NỘP BÀI – HACKATHON 01

- **Mã đề:** 05
- **Họ và tên:** le tien duc
- **Lớp:** HN-KS24-CNTT1
- **Link repository GitHub:** https://github.com/duc123694/HN-KS24-CNTT1_AIDD_Hackathon01
- **Hệ điều hành:** Windows
- **Phiên bản Java, Node.js:** OpenJDK 17.0.21.0.2 LTS, Node.js v26.14.0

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
# Ca 1: Thêm vượt số suất còn lại (Đơn #5 món 1 giới hạn 60, ngày 2026-12-18 #5+#6 đã giữ 55 -> còn 5; tăng 40 -> 46 -> 409)
'{"newQuantity":46}' | curl.exe --noproxy "*" -s -i -X POST http://127.0.0.1:8080/api/orders/5/increase -H "Content-Type: application/json" --data-binary "@-"

# Ca 2: Thêm 1–10 suất & bằng đúng số suất còn lại (Đơn #5 tăng 40 -> 45, +5 suất * 45.000 = 225.000 -> 200 OK)
'{"newQuantity":45}' | curl.exe --noproxy "*" -s -i -X POST http://127.0.0.1:8080/api/orders/5/increase -H "Content-Type: application/json" --data-binary "@-"

# Ca 3: Thêm từ 11 suất trở lên (Đơn #10 món 3 đơn giá 55.000, tăng 20 -> 35 tức +15 suất: 10*55.000 + 5*49.500 = 797.500 -> 200 OK)
'{"newQuantity":35}' | curl.exe --noproxy "*" -s -i -X POST http://127.0.0.1:8080/api/orders/10/increase -H "Content-Type: application/json" --data-binary "@-"

# Ca 4: Tăng suất 2 lần thành công rồi tăng lần 3 trên Đơn #21 (-> 200, 200, lần 3 -> 409)
'{"newQuantity":15}' | curl.exe --noproxy "*" -s -i -X POST http://127.0.0.1:8080/api/orders/21/increase -H "Content-Type: application/json" --data-binary "@-"
'{"newQuantity":20}' | curl.exe --noproxy "*" -s -i -X POST http://127.0.0.1:8080/api/orders/21/increase -H "Content-Type: application/json" --data-binary "@-"
'{"newQuantity":25}' | curl.exe --noproxy "*" -s -i -X POST http://127.0.0.1:8080/api/orders/21/increase -H "Content-Type: application/json" --data-binary "@-"

# Ca 5: Số suất mới sai (<= số suất cũ, thêm > 30 suất, thiếu newQuantity -> 400)
'{"newQuantity":20}' | curl.exe --noproxy "*" -s -i -X POST http://127.0.0.1:8080/api/orders/7/increase -H "Content-Type: application/json" --data-binary "@-"
'{"newQuantity":51}' | curl.exe --noproxy "*" -s -i -X POST http://127.0.0.1:8080/api/orders/7/increase -H "Content-Type: application/json" --data-binary "@-"
'{}' | curl.exe --noproxy "*" -s -i -X POST http://127.0.0.1:8080/api/orders/7/increase -H "Content-Type: application/json" --data-binary "@-"

# Ca 6: Đơn đã tới ngày giao (#1 ngày 2026-12-16 -> 409), đơn ngày mai qua giờ chốt bếp (#3 ngày 2026-12-17 -> 409), đơn DELIVERED (#11 -> 409), không tồn tại (#999 -> 404)
'{"newQuantity":35}' | curl.exe --noproxy "*" -s -i -X POST http://127.0.0.1:8080/api/orders/1/increase -H "Content-Type: application/json" --data-binary "@-"
'{"newQuantity":28}' | curl.exe --noproxy "*" -s -i -X POST http://127.0.0.1:8080/api/orders/3/increase -H "Content-Type: application/json" --data-binary "@-"
'{"newQuantity":30}' | curl.exe --noproxy "*" -s -i -X POST http://127.0.0.1:8080/api/orders/11/increase -H "Content-Type: application/json" --data-binary "@-"
'{"newQuantity":30}' | curl.exe --noproxy "*" -s -i -X POST http://127.0.0.1:8080/api/orders/999/increase -H "Content-Type: application/json" --data-binary "@-"

# Ca 7: Xem lịch sử tăng suất lưu trong MySQL của Đơn #21 (-> 200 OK)
curl.exe --noproxy "*" -s -i http://127.0.0.1:8080/api/orders/21/history
```

```text
# Kết quả Ca 1 (409 Conflict - vượt suất còn lại, đơn #5 giữ nguyên 40 suất):
HTTP/1.1 409
Content-Type: application/json
{"error":"Added quantity exceeds remaining servings (5 left)"}

# Kết quả Ca 2 (200 OK - thêm 5 suất, phí 100% = 225.000):
HTTP/1.1 200
Content-Type: application/json
{"order":{"id":5,"menuItem":{"id":1,"name":"Com ga xoi mo","unitPrice":45000,"dailyLimit":60},"companyName":"Cong ty Tan Tien","deliveryDate":"2026-12-18","quantity":45,"unitPrice":45000,"baseAmount":1800000,"status":"PENDING","modifyCount":1,"addedAmount":225000,"lateMinutes":0,"serviceFee":0,"vatAmount":0,"totalAmount":0,"deliveredDate":null},"fee":225000,"history":[{"id":1,"orderId":5,"oldQuantity":40,"newQuantity":45,"addedQuantity":5,"fee":225000,"modifiedDate":"2026-12-16"}]}

# Kết quả Ca 3 (200 OK - thêm 15 suất, 10 suất 100% + 5 suất 90% = 797.500):
HTTP/1.1 200
Content-Type: application/json
{"order":{"id":10,"menuItem":{"id":3,"name":"Bun bo Hue","unitPrice":55000,"dailyLimit":40},"companyName":"Cong ty Thanh Cong","deliveryDate":"2026-12-21","quantity":35,"unitPrice":55000,"baseAmount":1100000,"status":"CONFIRMED","modifyCount":1,"addedAmount":797500,"lateMinutes":0,"serviceFee":0,"vatAmount":0,"totalAmount":0,"deliveredDate":null},"fee":797500,"history":[{"id":2,"orderId":10,"oldQuantity":20,"newQuantity":35,"addedQuantity":15,"fee":797500,"modifiedDate":"2026-12-16"}]}

# Kết quả Ca 4 (Đơn #21 tăng lần 1 -> 200, lần 2 -> 200, lần 3 -> 409):
HTTP/1.1 200
{"order":{"id":21,...,"quantity":15,"modifyCount":1,"addedAmount":200000,...},"fee":200000,"history":[{"id":3,"orderId":21,"oldQuantity":10,"newQuantity":15,"addedQuantity":5,"fee":200000,"modifiedDate":"2026-12-16"}]}

HTTP/1.1 200
{"order":{"id":21,...,"quantity":20,"modifyCount":2,"addedAmount":400000,...},"fee":200000,"history":[{"id":3,"orderId":21,"oldQuantity":10,"newQuantity":15,"addedQuantity":5,"fee":200000,"modifiedDate":"2026-12-16"},{"id":4,"orderId":21,"oldQuantity":15,"newQuantity":20,"addedQuantity":5,"fee":200000,"modifiedDate":"2026-12-16"}]}

HTTP/1.1 409
Content-Type: application/json
{"error":"Order has already been increased the maximum of 2 times"}

# Kết quả Ca 5 (400 Bad Request cho 3 trường hợp dữ liệu sai):
HTTP/1.1 400
{"error":"newQuantity must be greater than current quantity"}

HTTP/1.1 400
{"error":"Cannot add more than 30 servings in a single modification"}

HTTP/1.1 400
{"error":"newQuantity is required"}

# Kết quả Ca 6 (409 cho ngày giao đã tới / qua giờ chốt bếp / sai trạng thái, 404 cho đơn không tồn tại):
HTTP/1.1 409
{"error":"Cannot increase quantity on or after deliveryDate"}

HTTP/1.1 409
{"error":"Cannot increase quantity after kitchen cutoff time (deliveryDate must be at least 2 days after today)"}

HTTP/1.1 409
{"error":"Only PENDING or CONFIRMED orders can increase quantity"}

HTTP/1.1 404
{"error":"Order not found"}

# Kết quả Ca 7 (200 OK - lấy lịch sử bền vững từ MySQL):
HTTP/1.1 200
Content-Type: application/json
{"orderId":21,"history":[{"id":3,"orderId":21,"oldQuantity":10,"newQuantity":15,"addedQuantity":5,"fee":200000,"modifiedDate":"2026-12-16"},{"id":4,"orderId":21,"oldQuantity":15,"newQuantity":20,"addedQuantity":5,"fee":200000,"modifiedDate":"2026-12-16"}]}
```

---

## 4. Bằng chứng chạy thật – mục 4.3 (Giao đơn và báo cáo)

Ghi các ca: giao đúng giờ, phí dịch vụ chạm trần, giao trễ từ 30 phút, số phút trễ sai, giao đơn chưa xác nhận hoặc chưa tới ngày giao, tăng suất sau giờ chốt bếp (theo quyết định của bạn), báo cáo một ngày, báo cáo sai tham số.

```shell
# Ca 1: Giao đơn chưa xác nhận (#2 đang PENDING -> 409), chưa tới ngày giao (#10 ngày 2026-12-21 -> 409), không tồn tại (#999 -> 404)
'{}' | curl.exe --noproxy "*" -s -i -X POST http://127.0.0.1:8080/api/orders/2/deliver -H "Content-Type: application/json" --data-binary "@-"
'{}' | curl.exe --noproxy "*" -s -i -X POST http://127.0.0.1:8080/api/orders/10/deliver -H "Content-Type: application/json" --data-binary "@-"
'{}' | curl.exe --noproxy "*" -s -i -X POST http://127.0.0.1:8080/api/orders/999/deliver -H "Content-Type: application/json" --data-binary "@-"

# Ca 2: Số phút giao trễ sai (âm -5 -> 400, chuỗi "abc" -> 400)
'{"lateMinutes":-5}' | curl.exe --noproxy "*" -s -i -X POST http://127.0.0.1:8080/api/orders/1/deliver -H "Content-Type: application/json" --data-binary "@-"
'{"lateMinutes":"abc"}' | curl.exe --noproxy "*" -s -i -X POST http://127.0.0.1:8080/api/orders/1/deliver -H "Content-Type: application/json" --data-binary "@-"

# Ca 3: Giao đúng giờ (Đơn #1 CONFIRMED, ngày 2026-12-16, subtotal = 1.350.000 -> 5% = 67.500 làm tròn lên 68.000; VAT = 8%*1.418.000 = 113.440 -> 113.000; tổng = 1.531.000)
curl.exe --noproxy "*" -s -i -X POST http://127.0.0.1:8080/api/orders/1/deliver

# Ca 4: Chặn xác nhận hoặc tăng suất sau khi đã DELIVERED trên Đơn #1 (-> 409)
curl.exe --noproxy "*" -s -i -X POST http://127.0.0.1:8080/api/orders/1/confirm
'{"newQuantity":35}' | curl.exe --noproxy "*" -s -i -X POST http://127.0.0.1:8080/api/orders/1/increase -H "Content-Type: application/json" --data-binary "@-"

# Ca 5: Giao trễ 29 phút vẫn tính phí dịch vụ (Đơn #20 subtotal = 1.100.000 -> phí DV 55.000, VAT 92.000, tổng 1.247.000)
'{"lateMinutes":29}' | curl.exe --noproxy "*" -s -i -X POST http://127.0.0.1:8080/api/orders/20/deliver -H "Content-Type: application/json" --data-binary "@-"

# Ca 6: Giao trễ từ 30 phút trở lên miễn phí dịch vụ (Xác nhận #2 rồi giao với lateMinutes = 30 -> serviceFee = 0, VAT = 80.000, tổng = 1.080.000)
curl.exe --noproxy "*" -s -i -X POST http://127.0.0.1:8080/api/orders/2/confirm
'{"lateMinutes":30}' | curl.exe --noproxy "*" -s -i -X POST http://127.0.0.1:8080/api/orders/2/deliver -H "Content-Type: application/json" --data-binary "@-"

# Ca 7: Phí dịch vụ chạm trần 150.000 (Trong init.sql gốc mọi món có dailyLimit*unitPrice <= 2.700.000 nên kiểm chứng chạy thật bằng JUnit test MealOrderBillingTest với subtotal = 3.200.000 -> 5% = 160.000 chạm trần 150.000, VAT = 268.000, tổng = 3.618.000)
.\gradlew.bat test

# Ca 8: Quy tắc tự quyết – Tăng suất sau giờ chốt bếp cho đơn giao ngày mai (#3 ngày 2026-12-17 == TODAY + 1 -> chặn 409 đúng SPEC.md)
'{"newQuantity":28}' | curl.exe --noproxy "*" -s -i -X POST http://127.0.0.1:8080/api/orders/3/increase -H "Content-Type: application/json" --data-binary "@-"

# Ca 9: Báo cáo ngày 2026-12-15 (4 đơn, 100 suất, lấp đầy 40%, doanh thu 5.338.000) & ngày 2026-12-16 sau khi giao 3 đơn
curl.exe --noproxy "*" -s -i "http://127.0.0.1:8080/api/reports/daily?date=2026-12-15"
curl.exe --noproxy "*" -s -i "http://127.0.0.1:8080/api/reports/daily?date=2026-12-16"

# Ca 10: Báo cáo sai tham số hoặc thiếu ngày (-> 400)
curl.exe --noproxy "*" -s -i "http://127.0.0.1:8080/api/reports/daily?date=2026-13-01"
curl.exe --noproxy "*" -s -i "http://127.0.0.1:8080/api/reports/daily"
```

```text
# Kết quả Ca 1 (409 cho chưa xác nhận / khác ngày giao, 404 cho không tồn tại):
HTTP/1.1 409
{"error":"Only CONFIRMED orders can be delivered"}

HTTP/1.1 409
{"error":"Order can only be delivered on its scheduled deliveryDate"}

HTTP/1.1 404
{"error":"Order not found"}

# Kết quả Ca 2 (400 Bad Request cho số phút trễ âm hoặc sai kiểu):
HTTP/1.1 400
{"error":"lateMinutes must be >= 0"}

HTTP/1.1 400
{"error":"lateMinutes must be an integer >= 0"}

# Kết quả Ca 3 (200 OK - giao đúng giờ Đơn #1):
HTTP/1.1 200
Content-Type: application/json
{"order":{"id":1,"menuItem":{"id":1,"name":"Com ga xoi mo","unitPrice":45000,"dailyLimit":60},"companyName":"Cong ty An Phat","deliveryDate":"2026-12-16","quantity":30,"unitPrice":45000,"baseAmount":1350000,"status":"DELIVERED","modifyCount":0,"addedAmount":0,"lateMinutes":0,"serviceFee":68000,"vatAmount":113000,"totalAmount":1531000,"deliveredDate":"2026-12-16"}}

# Kết quả Ca 4 (409 Conflict khi xác nhận hoặc tăng suất sau DELIVERED):
HTTP/1.1 409
{"error":"Only PENDING orders can be confirmed"}

HTTP/1.1 409
{"error":"Only PENDING or CONFIRMED orders can increase quantity"}

# Kết quả Ca 5 (200 OK - trễ 29 phút vẫn tính phí dịch vụ 55.000):
HTTP/1.1 200
Content-Type: application/json
{"order":{"id":20,"menuItem":{"id":3,"name":"Bun bo Hue","unitPrice":55000,"dailyLimit":40},"companyName":"Cong ty Duc Thanh","deliveryDate":"2026-12-16","quantity":20,"unitPrice":55000,"baseAmount":1100000,"status":"DELIVERED","modifyCount":0,"addedAmount":0,"lateMinutes":29,"serviceFee":55000,"vatAmount":92000,"totalAmount":1247000,"deliveredDate":"2026-12-16"}}

# Kết quả Ca 6 (200 OK - trễ 30 phút miễn phí dịch vụ serviceFee = 0):
HTTP/1.1 200
Content-Type: application/json
{"order":{"id":2,"menuItem":{"id":2,"name":"Com suon nuong","unitPrice":50000,"dailyLimit":50},"companyName":"Cong ty Minh Long","deliveryDate":"2026-12-16","quantity":20,"unitPrice":50000,"baseAmount":1000000,"status":"DELIVERED","modifyCount":0,"addedAmount":0,"lateMinutes":30,"serviceFee":0,"vatAmount":80000,"totalAmount":1080000,"deliveredDate":"2026-12-16"}}

# Kết quả Ca 7 (JUnit test kiểm chứng phí dịch vụ chạm trần 150.000 cho subtotal 3.200.000):
MealOrderBillingTest > deliverOrderCapsServiceFeeAt150000AndRoundsUpThousands() PASSED
BUILD SUCCESSFUL

# Kết quả Ca 8 (409 Conflict - chặn tăng suất đơn giao ngày mai sau giờ chốt bếp đúng SPEC.md):
HTTP/1.1 409
Content-Type: application/json
{"error":"Cannot increase quantity after kitchen cutoff time (deliveryDate must be at least 2 days after today)"}

# Kết quả Ca 9 (200 OK - báo cáo ngày 2026-12-15 & 2026-12-16):
HTTP/1.1 200
Content-Type: application/json
{"date":"2026-12-15","deliveredOrders":4,"deliveredServings":100,"totalDailyLimit":250,"occupancyRate":40,"revenue":5338000}

HTTP/1.1 200
Content-Type: application/json
{"date":"2026-12-16","deliveredOrders":3,"deliveredServings":70,"totalDailyLimit":250,"occupancyRate":28,"revenue":3858000}

# Kết quả Ca 10 (400 Bad Request - ngày sai hoặc thiếu tham số date):
HTTP/1.1 400
{"error":"date is not a valid calendar date"}

HTTP/1.1 400
{"error":"date parameter is required (YYYY-MM-DD)"}
```

---

## 5. Phản biện mã agent – mục 4.4 (`sample-agent.diff`)

| STT | Đoạn mã lỗi | Hậu quả khi chạy thật (ví dụ bằng dữ liệu mẫu) | Cách sửa đúng |
|---|---|---|---|
| 1 | Trong `MealOrderService.listOrders(statusFilter, dateFilter)`:<br>`if (date != null) { orders = mealOrderRepository.findByDeliveryDateOrderByIdAsc(date); } else { orders = mealOrderRepository.findAllByOrderByIdAsc(); if (status != null) { ... } }` | Khối lọc `status` nằm trong nhánh `else` nên khi truyền đồng thời cả `date` và `status`, bộ lọc `status` bị bỏ qua hoàn toàn (sai mục 4.1). **Ví dụ `init.sql`:** Gọi `GET /api/orders?date=2026-12-18&status=PENDING`, thay vì chỉ trả 2 đơn `#5, #7`, hệ thống trả cả 4 đơn `#5 (PENDING), #6 (CONFIRMED), #7 (PENDING), #8 (CANCELLED)`. | Đưa khối `if (status != null) { final OrderStatus targetStatus = status; orders = orders.stream().filter(o -> o.getStatus() == targetStatus).toList(); }` ra **ngoài** `if (date != null) ... else ...` để luôn lọc được cả hai điều kiện cùng lúc. |
| 2 | Trong `MealOrderService.remainingBoxes(menuItem, deliveryDate)`:<br>`menuItem.setDailyLimit(menuItem.getDailyLimit() - usedBoxes);`<br>`return menuItem.getDailyLimit();` | Ghi đè trực tiếp `dailyLimit` của JPA entity `MenuItem` đang được quản lý (managed entity). Khi `createOrder` hoặc `changeQuantity` (`@Transactional`) lưu đơn, Hibernate tự flush làm cột `daily_limit` trong bảng `menu_items` bị trừ vĩnh viễn cho mọi ngày khác (sai mục 3). **Ví dụ `init.sql`:** Món `#1` (`daily_limit = 60`), ngày `2026-12-18` đơn `#5` (40) và `#6` (15) đã giữ 55 suất. Khi tăng đơn `#5` lên 45 suất, `daily_limit` của Món `#1` trong MySQL bị cập nhật tụt từ `60` xuống `5`; sau đó tạo đơn mới 10 suất Món `#1` cho ngày trống `2026-12-25` sẽ bị chặn oan `409`. | Không gọi `menuItem.setDailyLimit(...)`; chỉ tính trên biến cục bộ và trả về: `return Math.max(0, menuItem.getDailyLimit() - usedBoxes);`. |
| 3 | Trong `MealOrderService.changeQuantity(orderId, newQuantity)`:<br>`if (order.getDeliveryDate().isBefore(today)) { throw new ApiException(HttpStatus.CONFLICT, "..."); }` | Chỉ chặn đơn có `deliveryDate < TODAY` mà bỏ lọt trường hợp `deliveryDate == TODAY` (sai quy tắc mục 4.2: đã tới ngày giao `deliveryDate <= TODAY` phải trả `409`). **Ví dụ `init.sql`:** Với `TODAY = 2026-12-16`, gọi `POST /api/orders/1/quantity` với `{"newQuantity": 35}` cho Đơn `#1` (`CONFIRMED`, `deliveryDate = 2026-12-16`, `30` suất) hoặc Đơn `#2` (`PENDING`, `deliveryDate = 2026-12-16`), hệ thống không chặn `409` mà vẫn cho phép tăng suất thành công ngay trong ngày giao. | Đổi điều kiện thành `!order.getDeliveryDate().isAfter(today)` (tức `deliveryDate <= TODAY` → ném `409 Conflict`), đồng thời kết hợp kiểm tra mốc giờ chốt bếp cho `TODAY + 1` theo đặc tả. |

---

## 6. Git, phạm vi sửa và build (mục 4.5)

Dán kết quả `git log --oneline`, `git diff --stat <commit đầu> HEAD`, `git status` và `npm run build` (trong `frontend/`). Ghi 1–2 câu nhận xét: có tệp nào bị sửa ngoài phạm vi không.

```text
=== 1. git log --oneline ===
4ae8c16 feat: add order delivery billing, VAT calculation, and daily report (4.3)
8d3780e feat: implement meal quantity increase with tiered fee and history (4.2)
b66814e feat: fix order capacity check, add date filter and order confirmation (4.1)
73e4197 up
2a349e3 up

=== 2. git diff --stat 2a349e3 HEAD ===
 AGENTS.md                                          |  30 ++
 PLAN.md                                            |  94 ++++++
 SPEC.md                                            | 152 +++++++++
 .../controller/MealOrderController.java            |  35 +-
 .../cateringbox/controller/ReportController.java   |  23 ++
 .../com/cateringbox/dto/DailyReportResponse.java   |  49 +++
 .../com/cateringbox/dto/DeliverOrderRequest.java   |  15 +
 .../com/cateringbox/dto/IncreaseOrderRequest.java  |  13 +
 .../com/cateringbox/dto/IncreaseOrderResponse.java |  29 ++
 .../com/cateringbox/model/OrderModification.java   |  68 ++++
 .../repository/MealOrderRepository.java            |  14 +
 .../repository/OrderModificationRepository.java    |   9 +
 .../com/cateringbox/service/MealOrderService.java  | 242 ++++++++++++++
 .../src/main/resources/application.properties      |   1 +
 .../cateringbox/service/MealOrderBillingTest.java  |  59 ++++
 cateringbox-order/frontend/src/App.jsx             | 358 ++++++++++++++++++++-
 cateringbox-order/frontend/src/api/ordersApi.js    |  45 ++-
 cateringbox-order/frontend/src/styles.css          |  64 ++++
 submission.md                                      | 262 ++++++++++++++-
 19 files changed, 1548 insertions(+), 14 deletions(-)

=== 3. git status (sau khi commit đầy đủ) ===
On branch master
nothing to commit, working tree clean

=== 4. npm run build (trong cateringbox-order/frontend/) ===
> cateringbox-frontend@1.0.0 build
> vite build

vite v5.4.21 building for production...
transforming...
✓ 32 modules transformed.
rendering chunks...
computing gzip size...
dist/index.html                   0.42 kB │ gzip:  0.28 kB
dist/assets/index-CshF-VeD.css    2.12 kB │ gzip:  0.82 kB
dist/assets/index-C1RgCgik.js   154.20 kB │ gzip: 49.22 kB
✓ built in 540ms

=== Nhận xét phạm vi sửa ===
Toàn bộ các tệp thêm/sửa đều nằm đúng trong phạm vi tài liệu chuẩn bị (AGENTS.md, SPEC.md, PLAN.md), phiếu nộp bài (submission.md) và mã nguồn nghiệp vụ mục 4.1–4.3 của Backend/Frontend. Không có bất kỳ tệp nào bị sửa ngoài phạm vi (sample-agent.diff, database/init.sql, build.gradle... đều giữ nguyên bản gốc), và không có tệp bí mật (.env) hay thư mục build/node_modules nào bị đưa vào Git.
```
