package backend.academy.linktracker.bot.services;

import backend.academy.linktracker.bot.client.LinkUpdate;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@ConditionalOnProperty(name = "app.notification.transport", havingValue = "KAFKA", matchIfMissing = true)
public class KafkaLinkUpdateListener {
    private final LinkUpdateDeliveryService deliveryService;

    public KafkaLinkUpdateListener(LinkUpdateDeliveryService deliveryService) {
        this.deliveryService = deliveryService;
    }

    @KafkaListener(topics = "${app.kafka.processed-updates-topic:link.processed-updates}")
    public void receive(@Payload LinkUpdate update) {
        if (update == null) {
            throw new IllegalArgumentException("link update payload is required");
        }
        log.debug("kafka_link_update_received id={} url={}", update.id(), update.url());
        deliveryService.deliver(update);
    }
}
