package com.example.registration.common;

/**
 * Thông báo đăng ký môn học được gửi qua RabbitMQ dưới dạng JSON.
 */
public record RegistrationMessage(
        String messageId,
        String studentId,
        String courseId,
        int credits
) {
}
