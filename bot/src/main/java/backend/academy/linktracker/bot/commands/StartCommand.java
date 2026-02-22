package backend.academy.linktracker.bot.commands;

import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import com.pengrad.telegrambot.model.Update;

@Component
@Order(1)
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
    public String handle(Update update) {
        return "Добро пожаловать! Используйте /help, чтобы посмотреть доступные команды.";
    }

}
