package backend.academy.linktracker.bot.commands;

import backend.academy.linktracker.bot.client.ScrapperClient;
import com.pengrad.telegrambot.model.Update;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;

@Component
public class UntrackCommand implements Command {
    private final ScrapperClient scrapperClient;

    public UntrackCommand(ScrapperClient scrapperClient) {
        this.scrapperClient = scrapperClient;
    }

    @Override
    public String name() {
        return "/untrack";
    }

    @Override
    public String description() {
        return "Прекратить отслеживание ссылки";
    }

    @Override
    public int order() {
        return 6;
    }

    @Override
    public String handle(Update update) {
        String[] parts = update.message().text().strip().split("\\s+", 2);
        if (parts.length < 2 || parts[1].isBlank()) {
            return "Укажите ссылку после команды /untrack";
        }

        try {
            scrapperClient.removeLink(update.message().chat().id(), parts[1].strip());
            return "Ссылка больше не отслеживается";
        } catch (HttpClientErrorException.NotFound e) {
            return "Ссылка не найдена";
        }
    }
}
