# Dead Letter Queue (DLQ) Feature Documentation

## Overview
The Dead Letter Queue (DLQ) feature has been integrated into the Email Service to handle failed email processing gracefully. This ensures that no messages are lost and allows for proper error handling and retry mechanisms.

## Architecture

### Components

1. **Kafka Topics**
   - `user_signedin`: Main topic for incoming email requests
   - `user_signedin-retry`: Topic for retrying failed messages
   - `user_signedin-dlt`: Dead Letter Queue topic for messages that exceed max retry attempts

2. **Consumers**
   - `KafkaSendEmailConsumerClient`: Main consumer with retry logic
   - `DeadLetterQueueConsumer`: Dedicated consumer for handling DLQ messages

3. **Services**
   - `EmailService`: Handles email sending and DLQ routing

## Configuration

### Application Properties
```properties
# Kafka Consumer Configuration
spring.kafka.consumer.group-id=emailService
spring.kafka.consumer.auto-offset-reset=earliest
spring.kafka.consumer.enable-auto-commit=true

# Kafka Error Handling with DLQ
spring.kafka.listener.ack-mode=manual_immediate
spring.kafka.listener.poll-timeout=3000

# Kafka Producer Configuration for DLQ
spring.kafka.producer.acks=all
spring.kafka.producer.retries=3

# Dead Letter Queue Configuration
kafka.dlq.enabled=true
kafka.dlq.topic=user_signedin-dlt
kafka.retry.topic=user_signedin-retry
kafka.dlq.max-retry-attempts=3
kafka.dlq.retry-delay-ms=1000
```

## Error Handling Flow

```
Message arrives on user_signedin
    ↓
[Main Consumer: KafkaSendEmailConsumerClient]
    ↓
[Attempt to send email]
    ├─ SUCCESS → Email sent (Process complete)
    └─ FAILURE → Send to Retry Topic
        ↓
    [Retry Consumer: handleRetry()]
        ↓
    [Retry Attempts < Max Retries?]
        ├─ YES → Retry email sending
        │   ├─ SUCCESS → Email sent (Process complete)
        │   └─ FAILURE → Send to DLQ
        └─ NO → Send to DLQ
            ↓
    [DLQ Consumer: DeadLetterQueueConsumer]
        ↓
    [Log and Alert] → Manual Investigation Required
```

## Key Features

1. **Automatic Retry Mechanism**
   - Failed messages are automatically sent to the retry topic
   - Configurable max retry attempts (default: 3)
   - Retry count tracking in message headers

2. **Dead Letter Queue**
   - Messages that exceed max retry attempts are moved to DLQ
   - DLQ stores original message, error details, and timestamp
   - Separate consumer for DLQ processing and monitoring

3. **Error Logging**
   - Comprehensive error messages logged to console
   - Error details stored in DLQ messages for analysis
   - Timestamp tracking for all failed messages

## Message Format

### Retry Message Format
```json
{
  "message": "{original message}",
  "retryCount": 1,
  "timestamp": 1720694054686
}
```

### DLQ Message Format
```json
{
  "originalMessage": "{original message}",
  "error": "Error message",
  "timestamp": 1720694054686
}
```

## Usage Examples

### Consuming Main Topic
Messages arrive on `user_signedin` topic with format:
```json
{
  "to": "recipient@example.com",
  "from": "sender@example.com",
  "subject": "Email Subject",
  "body": "<html>Email body</html>"
}
```

### Monitoring DLQ
The `DeadLetterQueueConsumer` automatically processes messages in the `user_signedin-dlt` topic:
- Logs DLQ messages to console
- Can be extended to log to database or monitoring systems
- TODO: Implement persistent logging to external systems

## Configuration Properties

| Property | Default | Description |
|----------|---------|-------------|
| kafka.dlq.enabled | true | Enable/disable DLQ feature |
| kafka.dlq.topic | user_signedin-dlt | DLQ topic name |
| kafka.retry.topic | user_signedin-retry | Retry topic name |
| kafka.dlq.max-retry-attempts | 3 | Maximum retry attempts before sending to DLQ |
| kafka.dlq.retry-delay-ms | 1000 | Delay between retries in milliseconds |

## Extending the DLQ Consumer

To add persistent logging, update the `logDlqMessage()` method in `DeadLetterQueueConsumer.java`:

```java
private void logDlqMessage(DeadLetterQueueDto dlqDto) {
    // Option 1: Log to database
    dlqRepository.save(dlqDto);
    
    // Option 2: Send alert
    alertService.sendAlert("Email delivery failed", dlqDto);
    
    // Option 3: Call external API
    externalMonitoringService.logError(dlqDto);
}
```

## Troubleshooting

### Messages stuck in retry topic
- Check if the main consumer is running
- Verify email credentials in environment variables
- Check network connectivity to SMTP server

### DLQ topic growing rapidly
- Investigate email sending failures
- Check email service logs for errors
- Verify SMTP configuration and credentials

### Missing DLQ topics
- Ensure `KafkaConfig` bean is initialized
- Check Kafka broker connectivity
- Verify Spring Boot startup logs for errors

## Files Added/Modified

### New Files
- `config/KafkaConfig.java` - Topic configuration
- `config/DeadLetterQueueProperties.java` - DLQ configuration properties
- `service/EmailService.java` - Email sending with DLQ support
- `clients/DeadLetterQueueConsumer.java` - DLQ message consumer
- `dtos/DeadLetterQueueDto.java` - DLQ message DTO

### Modified Files
- `clients/KafkaSendEmailConsumerClient.java` - Updated with error handling and DLQ routing
- `application.properties` - Added DLQ configuration

## Next Steps

1. Implement persistent logging for DLQ messages (database, monitoring service)
2. Add metrics/monitoring for retry attempts and DLQ messages
3. Create dashboard for monitoring DLQ message volume
4. Add admin API for manually reprocessing DLQ messages
