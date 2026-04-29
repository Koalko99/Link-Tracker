package backend.academy.linktracker.bot.commands;

import backend.academy.linktracker.bot.client.LinkResponse;
import backend.academy.linktracker.bot.client.ScrapperClient;
import com.pengrad.telegrambot.model.Update;
import java.util.List;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(4)
public class ListCommand implements Command {
    private final ScrapperClient scrapperClient;

    public ListCommand(ScrapperClient scrapperClient) {
        this.scrapperClient = scrapperClient;
    }

    @Override
    public String name() {
        return "/list";
    }

    @Override
    public String description() {
        return "Список всех отслеживаемых ссылок";
    }

    @Override
    public String handle(Update update) {
        long chatId = update.message().chat().id();
        String tag = parseTag(update.message().text());
        List<LinkResponse> links = scrapperClient.listLinks(chatId).stream()
                .filter(link -> tag == null || link.tags().contains(tag))
                .toList();

        if (links.isEmpty()) {
            return tag == null
                    ? "У вас нет отслеживаемых ссылок"
                    : "У вас нет отслеживаемых ссылок с тегом: " + tag;
        }

        StringBuilder builder = new StringBuilder("Отслеживаемые вами ссылки:\n\n");
        for (int i = 0; i < links.size(); i++) {
            LinkResponse link = links.get(i);
            builder.append(i + 1).append(". ").append(link.url());
            if (!link.tags().isEmpty()) {
                builder.append(" [").append(String.join(", ", link.tags())).append("]");
            }
            builder.append("\n");
        }

        return builder.toString();
    }

    private static String parseTag(String text) {
        String[] parts = text.strip().split("\\s+", 2);
        return parts.length < 2 || parts[1].isBlank() ? null : parts[1].strip();
    }
}
