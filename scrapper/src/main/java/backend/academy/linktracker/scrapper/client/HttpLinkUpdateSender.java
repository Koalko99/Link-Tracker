package backend.academy.linktracker.scrapper.client;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "app.notification.transport", havingValue = "HTTP")
public class HttpLinkUpdateSender implements LinkUpdateSender {
    private final BotHttpSender botHttpSender;
    private final KafkaLinkUpdatePublisher fallbackPublisher;

    public HttpLinkUpdateSender(BotHttpSender botHttpSender, KafkaLinkUpdatePublisher fallbackPublisher) {
        this.botHttpSender = botHttpSender;
        this.fallbackPublisher = fallbackPublisher;
    }

    @Override
    public void send(LinkUpdate update) {
        try {
            botHttpSender.send(update);
        } catch (RuntimeException e) {
            fallbackPublisher.publish(update);
        }
    }
}
