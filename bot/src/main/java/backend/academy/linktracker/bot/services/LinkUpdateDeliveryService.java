package backend.academy.linktracker.bot.services;

import backend.academy.linktracker.bot.client.LinkUpdate;
import com.pengrad.telegrambot.TelegramBot;
import com.pengrad.telegrambot.request.SendMessage;
import org.springframework.stereotype.Service;

@Service
public class LinkUpdateDeliveryService {
    private final TelegramBot telegramBot;
    private final LinkUpdateMessageFormatter formatter;

    public LinkUpdateDeliveryService(TelegramBot telegramBot, LinkUpdateMessageFormatter formatter) {
        this.telegramBot = telegramBot;
        this.formatter = formatter;
    }

    public void deliver(LinkUpdate update) {
        validate(update);
        for (Long chatId : update.tgChatIds()) {
            telegramBot.execute(new SendMessage(chatId, formatter.format(update)));
        }
    }

    private static void validate(LinkUpdate update) {
        if (update == null || update.url() == null || update.url().isBlank()) {
            throw new IllegalArgumentException("link update url is required");
        }
        if (update.tgChatIds() == null || update.tgChatIds().isEmpty()) {
            throw new IllegalArgumentException("link update chat ids are required");
        }
    }
}
