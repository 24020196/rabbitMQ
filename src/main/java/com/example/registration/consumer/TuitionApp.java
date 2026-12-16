package com.example.registration.consumer;

import com.example.registration.common.RabbitConfig;
import com.example.registration.common.RegistrationMessage;
import com.rabbitmq.client.Channel;
import com.rabbitmq.client.Connection;
import com.rabbitmq.client.DeliverCallback;

import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;

/**
 * [CT 3] Chương trình Học phí (Consumer).
 * Lắng nghe queue_tuition, cộng dồn số tín chỉ × đơn giá cho từng sinh viên và in tổng tiền.
 */
public class TuitionApp {

    private static final long PRICE_PER_CREDIT = 500_000L;

    public static void main(String[] args) throws Exception {
        RabbitConfig.configureUtf8Console();

        Map<String, Integer> studentCredits = new ConcurrentHashMap<>();

        try (Connection connection = RabbitConfig.createConnection();
             Channel channel = connection.createChannel()) {

            RabbitConfig.declareAndBindQueue(channel, RabbitConfig.QUEUE_TUITION);

            CountDownLatch latch = new CountDownLatch(1);
            Runtime.getRuntime().addShutdownHook(new Thread(latch::countDown));

            DeliverCallback deliverCallback = (consumerTag, delivery) -> {
                long deliveryTag = delivery.getEnvelope().getDeliveryTag();
                try {
                    RegistrationMessage msg = RabbitConfig.OBJECT_MAPPER.readValue(
                            delivery.getBody(), RegistrationMessage.class);

                    int totalCredits = studentCredits.merge(msg.studentId(), msg.credits(), Integer::sum);
                    long courseFee = msg.credits() * PRICE_PER_CREDIT;
                    long totalFee = totalCredits * PRICE_PER_CREDIT;

                    System.out.printf(
                            "[messageId=%s] SV %s đăng ký %s (%d TC = %s VND) -> Tổng: %d TC × %s = %s VND%n",
                            msg.messageId(),
                            msg.studentId(),
                            msg.courseId(),
                            msg.credits(),
                            formatVnd(courseFee),
                            totalCredits,
                            formatVnd(PRICE_PER_CREDIT),
                            formatVnd(totalFee)
                    );
                    channel.basicAck(deliveryTag, false);
                } catch (Exception e) {
                    System.err.printf("Lỗi xử lý message tại TuitionApp: %s%n", e.getMessage());
                    channel.basicNack(deliveryTag, false, false);
                }
            };

            channel.basicConsume(RabbitConfig.QUEUE_TUITION, false, deliverCallback, consumerTag -> {});
            System.out.printf("=== CHƯƠNG TRÌNH 3: HỌC PHÍ đang lắng nghe [%s] (đơn giá %s VND/TC) ===%n",
                    RabbitConfig.QUEUE_TUITION, formatVnd(PRICE_PER_CREDIT));

            latch.await();
        }
    }

    private static String formatVnd(long amount) {
        return String.format(Locale.US, "%,d", amount);
    }
}
