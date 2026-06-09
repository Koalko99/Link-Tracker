package backend.academy.linktracker.bot.commands;

import com.pengrad.telegrambot.model.Update;
import org.springframework.stereotype.Component;

@Component
public class StartCommand implements Command {
    @Override
    public String name() {
        return "/start";
    }

    @Override
    public String description() {
        return "Запуск бота";
    }

    @Override
    public int order() {
        return 1;
    }

    @Override
    public String handle(Update update) {
        return "Добро пожаловать! Используйте /help, чтобы посмотреть доступные команды.";
    }
}
