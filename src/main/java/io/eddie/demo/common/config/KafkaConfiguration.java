package io.eddie.demo.common.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;

@Configuration
public class KafkaConfiguration {

    @Value("${custom.kafka.carts.event.topic.name}")
    private String cartsEventsTopicName;

    @Value("${custom.kafka.deposits.event.topic.name}")
    private String depositsEventsTopicName;

    @Value("${custom.kafka.config.topic-partitions}")
    private Integer topic_partitions;

    @Value("${custom.kafka.config.replication-factor}")
    private Integer replication_factor;

    @Bean
    public KafkaTemplate<String, Object> kafkaTemplate(ProducerFactory<String, Object> factory) {
        return new KafkaTemplate<>(factory);
    }

    @Bean
    public NewTopic createCartsEventsTopic() {
        return TopicBuilder
                .name(cartsEventsTopicName)
                .partitions(topic_partitions)
                .replicas(replication_factor)
                .build();
    }

    @Bean
    public NewTopic createDepositsEventsTopic() {
        return TopicBuilder
                .name(depositsEventsTopicName)
                .partitions(topic_partitions)
                .replicas(replication_factor)
                .build();
    }


}
