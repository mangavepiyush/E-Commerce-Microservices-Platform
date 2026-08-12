package com.piyushmangave.emailservice.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.annotation.EnableKafka;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
@EnableKafka
public class KafkaConfig {

    @Bean
    public NewTopic userSignedInTopic() {
        return TopicBuilder.name("user_signedin")
                .partitions(1)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic emailDlqTopic() {
        return TopicBuilder.name("user_signedin-dlt")
                .partitions(1)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic emailRetryTopic() {
        return TopicBuilder.name("user_signedin-retry")
                .partitions(1)
                .replicas(1)
                .build();
    }
}
