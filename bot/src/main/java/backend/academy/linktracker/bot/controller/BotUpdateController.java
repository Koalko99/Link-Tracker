package backend.academy.linktracker.bot.controller;

import backend.academy.linktracker.bot.client.LinkUpdate;
import backend.academy.linktracker.bot.services.LinkUpdateDeliveryService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class BotUpdateController {
    private final LinkUpdateDeliveryService deliveryService;

    public BotUpdateController(LinkUpdateDeliveryService deliveryService) {
        this.deliveryService = deliveryService;
    }

    @PostMapping("/updates")
    public ResponseEntity<Void> receiveUpdate(@RequestBody LinkUpdate update) {
        try {
            deliveryService.deliver(update);
            return ResponseEntity.ok().build();
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().build();
        }
    }
}
