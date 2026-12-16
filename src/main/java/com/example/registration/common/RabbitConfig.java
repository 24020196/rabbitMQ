package com.example.registration.common;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.rabbitmq.client.BuiltinExchangeType;
import com.rabbitmq.client.Channel;
import com.rabbitmq.client.Connection;
import com.rabbitmq.client.ConnectionFactory;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeoutException;

/**
 * Cấu hình dùng chung cho kết nối, exchange và 3 hàng đợi RabbitMQ.
 */
public final class RabbitConfig {

    public static final String HOST = "localhost";
    public static final int PORT = 5672;
    public static final String USERNAME = "guest";
    public static final String PASSWORD = "guest";

    public static final String EXCHANGE_NAME = "exchange_registration";
    public static final String QUEUE_EMAIL = "queue_email";
    public static final String QUEUE_TUITION = "queue_tuition";
    public static final String QUEUE_SCHEDULE = "queue_schedule";

    public static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private RabbitConfig() {
    }

    /**
     * Tạo kết nối mới tới RabbitMQ server.
     */
    public static Connection createConnection() throws IOException, TimeoutException {
        ConnectionFactory factory = new ConnectionFactory();
        factory.setHost(HOST);
        factory.setPort(PORT);
        factory.setUsername(USERNAME);
        factory.setPassword(PASSWORD);
        return factory.newConnection();
    }

    /**
     * Khai báo exchange fanout durable để phát tán sự kiện đăng ký môn.
     */
    public static void declareExchange(Channel channel) throws IOException {
        channel.exchangeDeclare(EXCHANGE_NAME, BuiltinExchangeType.FANOUT, true);
    }

    /**
     * Đảm bảo exchange tồn tại, khai báo queue durable và gắn (bind) vào exchange.
     */
    public static void declareAndBindQueue(Channel channel, String queueName) throws IOException {
        declareExchange(channel);
        channel.queueDeclare(queueName, true, false, false, null);
        channel.queueBind(queueName, EXCHANGE_NAME, "");
    }

    /**
     * Thiết lập UTF-8 cho stdout/stderr để hiển thị tiếng Việt ổn định trên Windows console.
     */
    public static void configureUtf8Console() {
        System.setOut(new PrintStream(System.out, true, StandardCharsets.UTF_8));
        System.setErr(new PrintStream(System.err, true, StandardCharsets.UTF_8));
    }
}
