package backend.academy.linktracker.scrapper.client;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "app.notification.transport", havingValue = "KAFKA", matchIfMissing = true)
public class KafkaLinkUpdateSender implements LinkUpdateSender {
    private final KafkaLinkUpdatePublisher publisher;

    public KafkaLinkUpdateSender(KafkaLinkUpdatePublisher publisher) {
        this.publisher = publisher;
    }

    @Override
    public void send(LinkUpdate update) {
        publisher.publish(update);
    }
}
