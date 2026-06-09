package backend.academy.linktracker.scrapper.client;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "app.notification.transport", havingValue = "KAFKA", matchIfMissing = true)
public class KafkaLinkUpdateSender implements LinkUpdateSender {
    private final KafkaTemplate<String, LinkUpdate> kafkaTemplate;
    private final String topic;

    public KafkaLinkUpdateSender(
            KafkaTemplate<String, LinkUpdate> kafkaTemplate,
            @Value("${app.kafka.updates-topic:link-updates}") String topic) {
        this.kafkaTemplate = kafkaTemplate;
        this.topic = topic;
    }

    @Override
    public void send(LinkUpdate update) {
        kafkaTemplate.send(topic, update.getUrl(), update).join();
    }
}
