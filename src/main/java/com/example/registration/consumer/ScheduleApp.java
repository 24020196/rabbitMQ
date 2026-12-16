package com.example.registration.consumer;

import com.example.registration.common.RabbitConfig;
import com.example.registration.common.RegistrationMessage;
import com.rabbitmq.client.Channel;
import com.rabbitmq.client.Connection;
import com.rabbitmq.client.DeliverCallback;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;

/**
 * [CT 4] Chương trình Thời khóa biểu (Consumer).
 * Lắng nghe queue_schedule, lưu môn học theo sinh viên và in danh sách môn hiện tại.
 */
public class ScheduleApp {

    public static void main(String[] args) throws Exception {
        RabbitConfig.configureUtf8Console();

        Map<String, List<String>> studentSchedules = new ConcurrentHashMap<>();

        try (Connection connection = RabbitConfig.createConnection();
             Channel channel = connection.createChannel()) {

            RabbitConfig.declareAndBindQueue(channel, RabbitConfig.QUEUE_SCHEDULE);

            CountDownLatch latch = new CountDownLatch(1);
            Runtime.getRuntime().addShutdownHook(new Thread(latch::countDown));

            DeliverCallback deliverCallback = (consumerTag, delivery) -> {
                long deliveryTag = delivery.getEnvelope().getDeliveryTag();
                try {
                    RegistrationMessage msg = RabbitConfig.OBJECT_MAPPER.readValue(
                            delivery.getBody(), RegistrationMessage.class);

                    String courseEntry = String.format("%s (%d TC)", msg.courseId(), msg.credits());
                    List<String> courses = studentSchedules.computeIfAbsent(
                            msg.studentId(),
                            ignored -> Collections.synchronizedList(new ArrayList<>())
                    );
                    String snapshot;
                    synchronized (courses) {
                        courses.add(courseEntry);
                        snapshot = String.join(", ", courses);
                    }

                    System.out.printf(
                            "[messageId=%s] Đã thêm %s vào TKB của SV %s -> Danh sách môn: [%s]%n",
                            msg.messageId(), courseEntry, msg.studentId(), snapshot
                    );
                    channel.basicAck(deliveryTag, false);
                } catch (Exception e) {
                    System.err.printf("Lỗi xử lý message tại ScheduleApp: %s%n", e.getMessage());
                    channel.basicNack(deliveryTag, false, false);
                }
            };

            channel.basicConsume(RabbitConfig.QUEUE_SCHEDULE, false, deliverCallback, consumerTag -> {});
            System.out.printf("=== CHƯƠNG TRÌNH 4: THỜI KHÓA BIỂU đang lắng nghe [%s] ===%n",
                    RabbitConfig.QUEUE_SCHEDULE);

            latch.await();
        }
    }
}
