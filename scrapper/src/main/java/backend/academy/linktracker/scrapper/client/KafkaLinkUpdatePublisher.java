package backend.academy.linktracker.scrapper.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
public class KafkaLinkUpdatePublisher {

    private final KafkaTemplate<String, LinkUpdate> kafkaTemplate;
    private final String topic;

    public KafkaLinkUpdatePublisher(
            KafkaTemplate<String, LinkUpdate> kafkaTemplate,
            @Value("${app.kafka.raw-updates-topic:link.raw-updates}") String topic) {
        this.kafkaTemplate = kafkaTemplate;
        this.topic = topic;
    }

    public void publish(LinkUpdate update) {
        kafkaTemplate.send(topic, update.getUrl(), update).join();
    }
}
