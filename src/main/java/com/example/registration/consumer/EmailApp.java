package com.example.registration.consumer;

import com.example.registration.common.RabbitConfig;
import com.example.registration.common.RegistrationMessage;
import com.rabbitmq.client.Channel;
import com.rabbitmq.client.Connection;
import com.rabbitmq.client.DeliverCallback;

import java.util.concurrent.CountDownLatch;

/**
 * [CT 2] Chương trình Email (Consumer).
 * Lắng nghe queue_email và in thông báo đã gửi email xác nhận cho sinh viên.
 */
public class EmailApp {

    public static void main(String[] args) throws Exception {
        RabbitConfig.configureUtf8Console();

        try (Connection connection = RabbitConfig.createConnection();
             Channel channel = connection.createChannel()) {

            RabbitConfig.declareAndBindQueue(channel, RabbitConfig.QUEUE_EMAIL);

            CountDownLatch latch = new CountDownLatch(1);
            Runtime.getRuntime().addShutdownHook(new Thread(latch::countDown));

            DeliverCallback deliverCallback = (consumerTag, delivery) -> {
                long deliveryTag = delivery.getEnvelope().getDeliveryTag();
                try {
                    RegistrationMessage msg = RabbitConfig.OBJECT_MAPPER.readValue(
                            delivery.getBody(), RegistrationMessage.class);

                    System.out.printf(
                            "Đã gửi email cho SV %s xác nhận đăng ký môn %s (%d tín chỉ) [messageId=%s]%n",
                            msg.studentId(), msg.courseId(), msg.credits(), msg.messageId()
                    );
                    channel.basicAck(deliveryTag, false);
                } catch (Exception e) {
                    System.err.printf("Lỗi xử lý message tại EmailApp: %s%n", e.getMessage());
                    channel.basicNack(deliveryTag, false, false);
                }
            };

            channel.basicConsume(RabbitConfig.QUEUE_EMAIL, false, deliverCallback, consumerTag -> {});
            System.out.printf("=== CHƯƠNG TRÌNH 2: EMAIL đang lắng nghe [%s] ===%n", RabbitConfig.QUEUE_EMAIL);

            latch.await();
        }
    }
}
