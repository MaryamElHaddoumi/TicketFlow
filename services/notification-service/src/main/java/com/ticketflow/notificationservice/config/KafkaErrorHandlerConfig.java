package com.ticketflow.notificationservice.config;

import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.common.TopicPartition;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.CommonErrorHandler;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

/**
 * Bounded Kafka consumer retries with Dead Letter Topic (.DLT) routing (Cahier §7.3).
 */
@Slf4j
@Configuration
public class KafkaErrorHandlerConfig {

    @Bean
    public CommonErrorHandler kafkaErrorHandler(
            KafkaTemplate<Object, Object> kafkaTemplate,
            NotificationProperties properties) {

        String suffix = properties.getDltSuffix() != null ? properties.getDltSuffix() : ".DLT";

        DeadLetterPublishingRecoverer recoverer = new DeadLetterPublishingRecoverer(
                kafkaTemplate,
                (record, ex) -> {
                    log.error("Routing failed Kafka message to DLT: topic={} offset={} error={}",
                            record.topic(), record.offset(), ex.getMessage());
                    return new TopicPartition(record.topic() + suffix, record.partition());
                }
        );

        long backoffMs = Math.max(0L, properties.getRetryBackoffMs());
        long retries = Math.max(0, properties.getMaxAttempts() - 1);
        return new DefaultErrorHandler(recoverer, new FixedBackOff(backoffMs, retries));
    }
}
