package backend.academy.linktracker.bot.services;

import backend.academy.linktracker.bot.client.LinkUpdate;
import org.springframework.stereotype.Component;

@Component
public class LinkUpdateMessageFormatter {
    public String format(LinkUpdate update) {
        String description =
                update.description() == null || update.description().isBlank()
                        ? "Обнаружено обновление по ссылке"
                        : update.description();
        return description + ": " + update.url();
    }
}
