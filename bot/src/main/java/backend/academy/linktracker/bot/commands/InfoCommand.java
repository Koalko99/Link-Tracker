package backend.academy.linktracker.bot.commands;

import com.pengrad.telegrambot.model.Update;
import org.springframework.stereotype.Component;

@Component
public class InfoCommand implements Command {
    @Override
    public String name() {
        return "/info";
    }

    @Override
    public String description() {
        return "Информация о боте";
    }

    @Override
    public int order() {
        return 2;
    }

    @Override
    public String handle(Update update) {
        return "Я Telegram-бот для отслеживания обновлений по ссылкам.";
    }
}
