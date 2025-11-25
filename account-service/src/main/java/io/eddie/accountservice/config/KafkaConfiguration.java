package io.eddie.accountservice.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;

@Configuration
public class KafkaConfiguration {

    @Value("${accounts.events.topic.name}")
    private String accountsEventTopicName;

    @Value("${carts.commands.topic.name}")
    private String cartsCommandTopicName;

    @Value("${deposits.commands.topic.name}")
    private String depositsCommandTopicName;

    @Value("${accounts.commands.topic.name}")
    private String accountsCommandTopicName;

    @Value("${accounts.config.topic-partitions}")
    private int topic_partitions;

    @Value("${accounts.config.topic-replications}")
    private int topic_replication_factors;

    @Bean
    public KafkaTemplate<String, Object> kafkaTemplate(ProducerFactory<String, Object> factory) {
        return new KafkaTemplate<>(factory);
    }

    @Bean
    public NewTopic createAccountsEventsTopic() {
        return TopicBuilder
                .name(accountsEventTopicName)
                .partitions(topic_partitions)
                .replicas(topic_replication_factors)
                .build();
    }

    @Bean
    public NewTopic createCartsCommandsTopic() {
        return TopicBuilder
                .name(cartsCommandTopicName)
                .partitions(topic_partitions)
                .replicas(topic_replication_factors)
                .build();
    }

    @Bean
    public NewTopic createDepositsCommandsTopic() {
        return TopicBuilder
                .name(depositsCommandTopicName)
                .partitions(topic_partitions)
                .replicas(topic_replication_factors)
                .build();
    }

    @Bean
    public NewTopic createAccountsCommandsTopic() {
        return TopicBuilder
                .name(accountsCommandTopicName)
                .partitions(topic_partitions)
                .replicas(topic_replication_factors)
                .build();
    }

}
