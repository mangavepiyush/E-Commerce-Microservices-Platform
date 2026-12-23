package com.piyushmangave.emailservice.clients;
import com.piyushmangave.emailservice.dtos.DeadLetterQueueDto;
import com.piyushmangave.emailservice.dtos.EmailDto;
import com.piyushmangave.emailservice.dtos.RetryDto;
import com.piyushmangave.emailservice.service.EmailService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

@Component
public class KafkaSendEmailConsumerClient {

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private EmailService emailService;

    private static final int MAX_RETRY_ATTEMPTS = 3;

    @KafkaListener(topics="user_signedin", groupId = "emailService")
    public void sendEmail(String message, Acknowledgment ack, @Header(name = "kafka_receivedTopic", required = false) String topic) {
        try {
            EmailDto emailDto = objectMapper.readValue(message, EmailDto.class);
            emailService.sendEmail(emailDto);
            System.out.println("Email sent successfully to: " + emailDto.getTo());
            ack.acknowledge();
        } catch (JacksonException exception) {
            System.err.println("JSON parsing failed for message: " + message);
            emailService.sendToRetry(message, 1);
            ack.acknowledge();
        } catch (Exception exception) {
            System.err.println("Failed to send email: " + exception.getMessage());
            emailService.sendToRetry(message, 1);
            ack.acknowledge();
        }
    }

    @KafkaListener(topics = "order_status_changed", groupId = "emailService-orders")
    public void handleOrderStatusChange(String message, Acknowledgment ack) {
        try {
            tools.jackson.databind.JsonNode jsonNode = objectMapper.readTree(message);
            Long orderId = jsonNode.has("orderId") ? jsonNode.get("orderId").asLong() : null;
            String userEmail = jsonNode.has("userEmail") ? jsonNode.get("userEmail").asText() : null;
            String status = jsonNode.has("status") ? jsonNode.get("status").asText() : "";
            String totalAmount = jsonNode.has("totalAmount") ? jsonNode.get("totalAmount").asText() : "0.00";

            if (userEmail != null && !userEmail.isBlank()) {
                EmailDto emailDto = new EmailDto();
                emailDto.setTo(userEmail);

                if ("CONFIRMED".equalsIgnoreCase(status)) {
                    emailDto.setSubject("Order #" + orderId + " Confirmed - Payment Successful!");
                    emailDto.setBody("Thank you for your payment! Your order #" + orderId + " for amount INR " + totalAmount + " is confirmed.");
                    emailService.sendEmail(emailDto);
                    System.out.println("Payment Success Confirmation Email sent to: " + userEmail);
                } else if ("FAILED".equalsIgnoreCase(status)) {
                    emailDto.setSubject("Order #" + orderId + " Payment Failed");
                    emailDto.setBody("Payment for your order #" + orderId + " was unsuccessful. Reserved items have been released.");
                    emailService.sendEmail(emailDto);
                    System.out.println("Payment Failure Notification Email sent to: " + userEmail);
                }
            }
            ack.acknowledge();
        } catch (Exception e) {
            System.err.println("Failed to process order_status_changed email event: " + e.getMessage());
            ack.acknowledge();
        }
    }

    @KafkaListener(topics = "user_signedin-retry", groupId = "emailService-retry")
    public void handleRetry(String message,Acknowledgment ack) {

        System.out.println("\n==============================");
        System.out.println("RETRY MESSAGE RECEIVED");
        System.out.println("Payload : " + message);
        System.out.println("==============================");

        try {

            RetryDto retryDto =
                    objectMapper.readValue(message, RetryDto.class);

            int retryCount = retryDto.getRetryCount();

            System.out.println("Current Retry Count = " + retryCount);

            if (retryCount >= MAX_RETRY_ATTEMPTS) {

                System.out.println(
                        "MAX RETRIES EXCEEDED. MOVING TO DLQ"
                );

                emailService.sendToDlq(
                        retryDto.getOriginalMessage(),
                        new Exception("Max retries exceeded")
                );
                ack.acknowledge();
                return;
            }

            System.out.println(
                    "ATTEMPTING EMAIL SEND. RETRY COUNT = "
                            + retryCount
            );

            EmailDto emailDto =
                    objectMapper.readValue(
                            retryDto.getOriginalMessage(),
                            EmailDto.class
                    );

            emailService.sendEmail(emailDto);

            System.out.println(
                    "EMAIL SENT SUCCESSFULLY AFTER RETRY "
                            + retryCount
            );
            ack.acknowledge();
        } catch (Exception exception) {

            System.err.println(
                    "RETRY FAILED : "
                            + exception.getMessage()
            );

            try {

                RetryDto retryDto =
                        objectMapper.readValue(message, RetryDto.class);

                int nextRetryCount =
                        retryDto.getRetryCount() + 1;

                System.out.println(
                        "SENDING BACK TO RETRY TOPIC"
                );

                System.out.println(
                        "NEXT RETRY COUNT = "
                                + nextRetryCount
                );

                emailService.sendToRetry(
                        retryDto.getOriginalMessage(),
                        nextRetryCount
                );
                ack.acknowledge();

            } catch (Exception e) {

                System.err.println(
                        "FAILED TO PROCESS RETRY DTO"
                );

                System.err.println(
                        "MOVING MESSAGE TO DLQ"
                );

                emailService.sendToDlq(
                        message,
                        e
                );

                ack.acknowledge();
            }
        }

    }
}
