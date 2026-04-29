package backend.academy.linktracker.bot.controller;

import backend.academy.linktracker.bot.client.LinkUpdate;
import backend.academy.linktracker.bot.services.LinkUpdateMessageFormatter;
import com.pengrad.telegrambot.TelegramBot;
import com.pengrad.telegrambot.request.SendMessage;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class BotUpdateController {
    private final TelegramBot telegramBot;
    private final LinkUpdateMessageFormatter formatter;

    public BotUpdateController(TelegramBot telegramBot, LinkUpdateMessageFormatter formatter) {
        this.telegramBot = telegramBot;
        this.formatter = formatter;
    }

    @PostMapping("/updates")
    public ResponseEntity<Void> receiveUpdate(@RequestBody LinkUpdate update) {
        if (update == null || update.tgChatIds() == null || update.url() == null) {
            return ResponseEntity.badRequest().build();
        }

        for (Long chatId : update.tgChatIds()) {
            telegramBot.execute(new SendMessage(chatId, formatter.format(update)));
        }

        return ResponseEntity.ok().build();
    }
}
