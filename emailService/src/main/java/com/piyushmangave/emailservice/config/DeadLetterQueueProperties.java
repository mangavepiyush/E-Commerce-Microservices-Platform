package com.piyushmangave.emailservice.config;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "kafka.dlq")
@Setter
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class DeadLetterQueueProperties {
    private boolean enabled;
    private String topic = "user_signedin-dlt";
    private String retryTopic = "user_signedin-retry";
    private int maxRetryAttempts = 3;
    private long retryDelayMs = 1000;
}
