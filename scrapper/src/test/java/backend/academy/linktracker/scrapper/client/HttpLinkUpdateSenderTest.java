package backend.academy.linktracker.scrapper.client;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import java.util.List;
import org.junit.jupiter.api.Test;

class HttpLinkUpdateSenderTest {

    @Test
    void publishesToKafkaFallbackWhenHttpTransportFails() {
        BotHttpSender botHttpSender = mock(BotHttpSender.class);
        KafkaLinkUpdatePublisher fallbackPublisher = mock(KafkaLinkUpdatePublisher.class);
        LinkUpdate update = new LinkUpdate(1L, "https://github.com/acme/app", "update", List.of(10L));
        doThrow(new IllegalStateException("http unavailable"))
                .when(botHttpSender)
                .send(update);
        HttpLinkUpdateSender sender = new HttpLinkUpdateSender(botHttpSender, fallbackPublisher);

        sender.send(update);

        verify(fallbackPublisher).publish(update);
    }
}
