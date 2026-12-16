# Hệ Thống Thông Báo Đăng Ký Môn Học (RabbitMQ Publisher–Subscriber)

Bài tập minh họa mẫu thiết kế **Publisher–Subscriber** dùng Java 21 và RabbitMQ (`exchange_registration` kiểu `fanout`).

## Cấu trúc dự án

```text
.
├── docker-compose.yml                # Chạy RabbitMQ 4 + Management UI (cổng 5672, 15672)
├── pom.xml                           # Cấu hình Maven (Java 21, amqp-client, jackson-databind)
├── QA.md                             # Trả lời 5 câu hỏi bài tập kèm ảnh bằng chứng
├── evidence/                         # Ảnh chụp RabbitMQ UI và log chạy thực tế cho 5 câu hỏi
├── Bonus_ Publisher-Subscriber - Design pattern.pdf   # Slide đề bài
└── src/
    └── main/
        └── java/
            └── com/example/registration/
                ├── common/
                │   ├── RabbitConfig.java          # Hằng số Exchange/Queue, tạo Connection, declare/bind
                │   └── RegistrationMessage.java   # Record thông báo: messageId, studentId, courseId, credits
                ├── producer/
                │   └── RegistrationApp.java       # [CT 1] Menu console đăng ký mới & gửi lại thông báo cũ
                └── consumer/
                    ├── EmailApp.java              # [CT 2] Lắng nghe queue_email, in xác nhận gửi email
                    ├── TuitionApp.java            # [CT 3] Lắng nghe queue_tuition, cộng dồn tín chỉ × đơn giá
                    └── ScheduleApp.java           # [CT 4] Lắng nghe queue_schedule, lưu & in thời khóa biểu
```

## Cách chạy nhanh

1. Khởi động RabbitMQ (Web UI tại `http://localhost:15672`, tài khoản `guest` / `guest`):

```bash
docker compose up -d
```

2. Biên dịch dự án:

```bash
mvn compile
```

3. Mở 4 terminal riêng biệt để chạy 4 chương trình:

```bash
mvn exec:java -Dexec.mainClass=com.example.registration.consumer.EmailApp
mvn exec:java -Dexec.mainClass=com.example.registration.consumer.TuitionApp
mvn exec:java -Dexec.mainClass=com.example.registration.consumer.ScheduleApp
mvn exec:java -Dexec.mainClass=com.example.registration.producer.RegistrationApp
```

## Kết quả 5 câu hỏi thực nghiệm

Xem chi tiết câu trả lời và ảnh bằng chứng tại [QA.md](QA.md).
