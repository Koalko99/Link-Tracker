package backend.academy.linktracker.scrapper.client;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "app.notification.transport", havingValue = "HTTP")
public class HttpLinkUpdateSender implements LinkUpdateSender {
    private final BotHttpSender botHttpSender;

    public HttpLinkUpdateSender(BotHttpSender botHttpSender) {
        this.botHttpSender = botHttpSender;
    }

    @Override
    public void send(LinkUpdate update) {
        botHttpSender.send(update);
    }
}
