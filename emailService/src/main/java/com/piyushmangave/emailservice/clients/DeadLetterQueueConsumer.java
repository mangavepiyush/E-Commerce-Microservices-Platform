package com.piyushmangave.emailservice.clients;

import com.piyushmangave.emailservice.dtos.DeadLetterQueueDto;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

@Component
public class DeadLetterQueueConsumer {

    @Autowired
    private ObjectMapper objectMapper;

    @KafkaListener(topics = "user_signedin-dlt", groupId = "emailService-dlq")
    public void handleDeadLetterQueue(String message) {
        try {
            System.err.println("=== DEAD LETTER QUEUE MESSAGE ===");
            System.err.println("DLQ Message: " + message);
            
            DeadLetterQueueDto dlqDto = objectMapper.readValue(message, DeadLetterQueueDto.class);
            
            System.err.println("Original Message: " + dlqDto.getOriginalMessage());
            System.err.println("Error: " + dlqDto.getError());
            System.err.println("Timestamp: " + dlqDto.getTimestamp());
            System.err.println("================================");

            logDlqMessage(dlqDto);
            
        } catch (Exception exception) {
            System.err.println("Failed to process DLQ message: " + exception.getMessage());
            exception.printStackTrace();
        }
    }

    private void logDlqMessage(DeadLetterQueueDto dlqDto) {
        System.out.println("DLQ message logged for further investigation");
    }
}
