package backend.academy.linktracker.bot.configuration;

import backend.academy.linktracker.bot.client.LinkUpdate;
import backend.academy.linktracker.bot.properties.KafkaNotificationProperties;
import org.apache.kafka.common.TopicPartition;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.KafkaOperations;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

@Configuration
@ConditionalOnProperty(name = "app.notification.transport", havingValue = "KAFKA", matchIfMissing = true)
public class KafkaConsumerConfiguration {

    @Bean
    public DefaultErrorHandler kafkaErrorHandler(
            KafkaOperations<String, LinkUpdate> kafkaOperations, KafkaNotificationProperties properties) {
        DeadLetterPublishingRecoverer recoverer = new DeadLetterPublishingRecoverer(
                kafkaOperations,
                (record, exception) -> new TopicPartition(properties.getDlqTopic(), record.partition()));
        long retries = Math.max(0, properties.getRetryAttempts() - 1);
        return new DefaultErrorHandler(
                recoverer, new FixedBackOff(properties.getRetryBackoff().toMillis(), retries));
    }
}
