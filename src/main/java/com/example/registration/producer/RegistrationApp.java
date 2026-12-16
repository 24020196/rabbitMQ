package com.example.registration.producer;

import com.example.registration.common.RabbitConfig;
import com.example.registration.common.RegistrationMessage;
import com.rabbitmq.client.Channel;
import com.rabbitmq.client.Connection;
import com.rabbitmq.client.MessageProperties;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;
import java.util.UUID;

/**
 * [CT 1] Chương trình Đăng ký môn học (Producer).
 * Cho phép gửi thông báo đăng ký mới và gửi lại thông báo cũ (giữ nguyên messageId).
 */
public class RegistrationApp {

    public static void main(String[] args) throws Exception {
        RabbitConfig.configureUtf8Console();

        List<RegistrationMessage> sentMessages = new ArrayList<>();

        try (Connection connection = RabbitConfig.createConnection();
             Channel channel = connection.createChannel();
             Scanner scanner = new Scanner(System.in, StandardCharsets.UTF_8)) {

            RabbitConfig.declareExchange(channel);
            System.out.println("=== CHƯƠNG TRÌNH 1: ĐĂNG KÝ MÔN HỌC (PRODUCER) ===");

            while (true) {
                printMenu();
                if (!scanner.hasNextLine()) {
                    break;
                }
                String choice = scanner.nextLine().trim();

                switch (choice) {
                    case "1" -> registerNewCourse(scanner, channel, sentMessages);
                    case "2" -> resendOldMessage(scanner, channel, sentMessages);
                    case "3" -> printSentMessages(sentMessages);
                    case "0" -> {
                        System.out.println("Đã thoát chương trình Đăng ký.");
                        return;
                    }
                    default -> System.out.println("Lựa chọn không hợp lệ. Vui lòng chọn từ 0 đến 3.");
                }
            }
        }
    }

    private static void printMenu() {
        System.out.println();
        System.out.println("--- MENU ĐĂNG KÝ ---");
        System.out.println("1. Đăng ký môn học mới");
        System.out.println("2. Gửi lại thông báo cũ");
        System.out.println("3. Xem danh sách thông báo đã gửi");
        System.out.println("0. Thoát");
        System.out.print("Chọn chức năng: ");
    }

    private static void registerNewCourse(Scanner scanner, Channel channel,
                                          List<RegistrationMessage> sentMessages) throws IOException {
        String studentId = readNonEmptyLine(scanner, "Nhập mã sinh viên (vd: SV001): ");
        if (studentId == null) {
            return;
        }
        String courseId = readNonEmptyLine(scanner, "Nhập mã môn học (vd: CS101): ");
        if (courseId == null) {
            return;
        }
        Integer credits = readPositiveInt(scanner, "Nhập số tín chỉ: ");
        if (credits == null) {
            return;
        }

        String messageId = "MSG-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        RegistrationMessage message = new RegistrationMessage(messageId, studentId, courseId, credits);

        publishMessage(channel, message);
        sentMessages.add(message);
        System.out.printf("Đã gửi thông báo mới: %s%n", formatMessage(message));
    }

    private static void resendOldMessage(Scanner scanner, Channel channel,
                                         List<RegistrationMessage> sentMessages) throws IOException {
        if (sentMessages.isEmpty()) {
            System.out.println("Chưa có thông báo nào được gửi trước đó.");
            return;
        }

        printSentMessages(sentMessages);
        System.out.printf("Chọn số thứ tự thông báo muốn gửi lại (1-%d): ", sentMessages.size());
        if (!scanner.hasNextLine()) {
            return;
        }

        String input = scanner.nextLine().trim();
        try {
            int index = Integer.parseInt(input);
            if (index < 1 || index > sentMessages.size()) {
                System.out.println("Số thứ tự không hợp lệ.");
                return;
            }
            RegistrationMessage oldMessage = sentMessages.get(index - 1);
            publishMessage(channel, oldMessage);
            System.out.printf("Đã gửi lại thông báo cũ (giữ nguyên messageId): %s%n", formatMessage(oldMessage));
        } catch (NumberFormatException e) {
            System.out.println("Vui lòng nhập một số nguyên hợp lệ.");
        }
    }

    private static void printSentMessages(List<RegistrationMessage> sentMessages) {
        if (sentMessages.isEmpty()) {
            System.out.println("Danh sách thông báo đã gửi đang trống.");
            return;
        }
        System.out.println("--- DANH SÁCH THÔNG BÁO ĐÃ GỬI ---");
        for (int i = 0; i < sentMessages.size(); i++) {
            System.out.printf("%d. %s%n", i + 1, formatMessage(sentMessages.get(i)));
        }
    }

    private static void publishMessage(Channel channel, RegistrationMessage message) throws IOException {
        byte[] body = RabbitConfig.OBJECT_MAPPER.writeValueAsBytes(message);
        channel.basicPublish(
                RabbitConfig.EXCHANGE_NAME,
                "",
                MessageProperties.PERSISTENT_TEXT_PLAIN,
                body
        );
    }

    private static String readNonEmptyLine(Scanner scanner, String prompt) {
        while (true) {
            System.out.print(prompt);
            if (!scanner.hasNextLine()) {
                return null;
            }
            String value = scanner.nextLine().trim();
            if (!value.isEmpty()) {
                return value;
            }
            System.out.println("Giá trị không được để trống.");
        }
    }

    private static Integer readPositiveInt(Scanner scanner, String prompt) {
        while (true) {
            System.out.print(prompt);
            if (!scanner.hasNextLine()) {
                return null;
            }
            String raw = scanner.nextLine().trim();
            try {
                int value = Integer.parseInt(raw);
                if (value > 0) {
                    return value;
                }
                System.out.println("Số tín chỉ phải lớn hơn 0.");
            } catch (NumberFormatException e) {
                System.out.println("Vui lòng nhập số nguyên dương.");
            }
        }
    }

    private static String formatMessage(RegistrationMessage message) {
        return String.format("[messageId=%s, SV=%s, Môn=%s, TC=%d]",
                message.messageId(), message.studentId(), message.courseId(), message.credits());
    }
}
