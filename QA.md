# Trả Lời 5 Câu Hỏi Thực Hành RabbitMQ (Publisher–Subscriber)

Tài liệu tổng hợp kết quả trả lời 5 câu hỏi thực nghiệm trên hệ thống 4 chương trình Java (`RegistrationApp`, `EmailApp`, `TuitionApp`, `ScheduleApp`) kết nối qua RabbitMQ (`rabbitmq:4-management`).

---

## Câu 1: Đăng ký 1 môn: Email, Học phí, Thời khóa biểu có đều nhận được thông báo không?

**Trả lời:**  
**Có, cả 3 chương trình đều nhận được đầy đủ thông báo.** Vì `RegistrationApp` gửi sự kiện vào exchange `exchange_registration` kiểu **`fanout`**, RabbitMQ tự động nhân bản (copy) mỗi thông báo tới **toàn bộ các hàng đợi riêng đang gắn (bind) với exchange đó** (`queue_email`, `queue_tuition`, `queue_schedule`). Trong thực nghiệm gửi 1 môn (`SV001`, `CS101`, `3` tín chỉ, `messageId=MSG-033B9FC0`), cả `EmailApp`, `TuitionApp` và `ScheduleApp` đều nhận và xử lý cùng thông báo `MSG-033B9FC0`.

**Bằng chứng:**

![Exchange fanout và 3 binding trên RabbitMQ Management UI](evidence/q1_rabbitmq.png)

*Lý do chọn ảnh RabbitMQ UI:* Ảnh trang chi tiết Exchange `exchange_registration` chứng minh exchange dùng kiểu `fanout` (`durable: true`) và bảng **Bindings** đang gắn đồng thời tới 3 hàng đợi riêng (`queue_email`, `queue_tuition`, `queue_schedule`), giải thích cơ chế broker nhân bản thông báo cho cả 3 chương trình.

![Log chạy thực tế Câu 1 của cả 4 chương trình](evidence/q1_console.png)

---

## Câu 2: Nếu cả 3 chương trình cùng đọc một hàng đợi thì chuyện gì xảy ra? Vì sao?

**Trả lời:**  
Khi cả 3 chương trình cùng lắng nghe chung một hàng đợi (`queue_shared`), **mỗi thông báo chỉ được giao cho đúng 1 chương trình duy nhất** (luân phiên kiểu **Round-Robin** — mô hình *Competing Consumers / Work Queue*), nên các chương trình còn lại sẽ **bị mất thông báo đó**. Trong thực nghiệm gửi liên tiếp 3 môn (`CS101`, `CS102`, `CS103`): `Email` chỉ nhận `CS101`, `Học phí` chỉ nhận `CS102`, và `Thời khóa biểu` chỉ nhận `CS103`. Vì trong RabbitMQ, mỗi message trong 1 queue chỉ được phân phát cho một consumer và bị xóa khỏi hàng đợi ngay sau khi consumer đó `ack`.

**Bằng chứng:**

![Queue dùng chung có 3 consumers trên RabbitMQ Management UI](evidence/q2_rabbitmq.png)

*Lý do chọn ảnh RabbitMQ UI:* Ảnh trang chi tiết `queue_shared` (mở rộng mục **Consumers (3)**) chứng minh cả 3 chương trình đang gắn chung vào duy nhất 1 hàng đợi với 3 consumer hoạt động song song, dẫn đến cơ chế chia tải Round-Robin thay vì gửi trùng bản sao cho từng chương trình.

![Log chạy thực tế Câu 2 — mỗi consumer chỉ nhận 1/3 số môn](evidence/q2_console.png)

---

## Câu 3: Tắt Học phí, đăng ký 5 môn rồi bật lại: Học phí có nhận đủ 5 không? Nếu mất thì sửa thế nào?

**Trả lời:**  
**Có, `TuitionApp` nhận đủ cả 5 thông báo sau khi bật lại** (5 môn `CS201`–`CS205` của `SV002`, tổng `14` tín chỉ × `500,000` = `7,000,000 VND`), với điều kiện queue `queue_tuition` đã được khai báo và gắn vào exchange trước đó. Trong lúc `TuitionApp` tắt, 5 message được RabbitMQ giữ chờ sẵn trong `queue_tuition` (`Ready = 5`).  

**Nếu trường hợp bị mất message** (ví dụ mất khi RabbitMQ restart hoặc consumer vừa nhận đã crash trước khi xử lý xong), cần cấu hình đủ 3 cơ chế:
1. **`queue durable = true`** khi khai báo queue để định nghĩa hàng đợi tồn tại qua lần khởi động lại broker.
2. **`message persistent`** (`MessageProperties.PERSISTENT_TEXT_PLAIN`, `deliveryMode = 2`) khi producer gửi để RabbitMQ ghi message xuống đĩa.
3. **`ack` thủ công (`autoAck = false`, gọi `channel.basicAck`)** để broker chỉ xóa message sau khi consumer xử lý thành công.

**Bằng chứng:**

![queue_tuition giữ 5 message Ready khi TuitionApp đang tắt](evidence/q3_rabbitmq_offline.png)

*Lý do chọn ảnh RabbitMQ UI:* Ảnh bảng **Queues** chụp đúng lúc `TuitionApp` đang tắt sau khi đăng ký 5 môn, chứng minh trực quan `queue_tuition` (`Features: D`, `Consumers: 0`) vẫn tồn tại và lưu giữ đủ `Ready = 5` message chờ sẵn, trong khi `queue_email` và `queue_schedule` (`Consumers: 1`) đã tiêu thụ xong (`Ready = 0`).

![Log chạy thực tế Câu 3 — TuitionApp bật lại nhận đủ 5/5 môn](evidence/q3_console.png)

---

## Câu 4: Muốn thêm chương trình Thống kê sĩ số từng môn, có phải sửa chương trình Đăng ký không?

**Trả lời:**  
**Không cần sửa bất kỳ dòng mã nào của chương trình Đăng ký (`RegistrationApp`).** Đây là ưu điểm cốt lõi (tính tách rời / *loose coupling*) của mẫu **Publisher–Subscriber**: `RegistrationApp` chỉ publish sự kiện vào `exchange_registration` mà không cần biết có bao nhiêu subscriber đang nghe. Chỉ cần viết thêm chương trình mới (`EnrollmentStatsApp`), tạo queue riêng (`queue_stats`) và bind vào `exchange_registration`; RabbitMQ sẽ tự động chép thông báo sang cả `queue_stats` lẫn 3 queue cũ. Trong thực nghiệm gửi đăng ký `SV001` và `SV002` cho môn `CS101`, `EnrollmentStatsApp` đếm đúng sĩ số `2 SV [SV001, SV002]` trong khi `EmailApp`, `TuitionApp`, `ScheduleApp` vẫn hoạt động bình thường.

**Bằng chứng:**

![exchange_registration có 4 binding sau khi thêm queue_stats](evidence/q4_rabbitmq_bindings.png)

*Lý do chọn ảnh RabbitMQ UI:* Ảnh bảng **Bindings** của `exchange_registration` cho thấy hàng đợi thứ 4 (`queue_stats`) được gắn thêm trực tiếp vào cùng exchange cùng với 3 queue cũ, chứng minh mở rộng subscriber mới hoàn toàn ở phía broker/subscriber mà không cần sửa `RegistrationApp`.

![Log chạy thực tế Câu 4 — 4 subscriber cùng nhận thông báo từ RegistrationApp gốc](evidence/q4_console.png)

---

## Câu 5: Một thông báo bị gửi 2 lần: học phí có bị cộng 2 lần không? Sửa thế nào?

**Trả lời:**  
**Có, học phí bị cộng 2 lần nếu không kiểm tra trùng.** Ở bản `TuitionApp` ban đầu, khi dùng chức năng *"Gửi lại thông báo cũ"* gửi lại `MSG-8F719382` (`SV005`, `CS301`, `3` tín chỉ), tổng học phí của `SV005` bị cộng dồn từ `1,500,000 VND` (`3` TC) lên thành `3,000,000 VND` (`6` TC).  

**Cách sửa (làm cho consumer có tính *Idempotent*):**  
Mỗi thông báo đều mang sẵn mã định danh duy nhất `messageId`. Tại `TuitionApp`, lưu danh sách các `messageId` đã xử lý (ví dụ `Set<String> processedMessageIds`, hoặc bảng/cột unique trong cơ sở dữ liệu ở hệ thống thực tế). Trước khi cộng tiền, kiểm tra: nếu `messageId` đã tồn tại thì **bỏ qua không cộng lại**, vẫn gọi `basicAck` để xóa thông báo trùng khỏi hàng đợi. Kết quả sau khi sửa (`MSG-F2816918` gửi 2 lần): lần 2 bị bỏ qua và tổng học phí giữ nguyên `1,500,000 VND` (`3` TC).

**Bằng chứng:**

![So sánh trước và sau khi sửa chống cộng trùng theo messageId](evidence/q5_console_before_after.png)
