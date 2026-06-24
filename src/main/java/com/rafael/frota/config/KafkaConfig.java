package com.rafael.frota.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaConfig {

    @Value("${app.kafka.topic.telemetria}") private String topicTelemetria;
    @Value("${app.kafka.topic.alertas}") private String topicAlertas;
    @Value("${app.kafka.topic.viagens}") private String topicViagens;

    @Bean
    public NewTopic topicTelemetria() {
        return TopicBuilder.name(topicTelemetria)
                .partitions(3)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic topicAlertas() {
        return TopicBuilder.name(topicAlertas)
                .partitions(1)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic topicViagens() {
        return TopicBuilder.name(topicViagens)
                .partitions(1)
                .replicas(1)
                .build();
    }
}
