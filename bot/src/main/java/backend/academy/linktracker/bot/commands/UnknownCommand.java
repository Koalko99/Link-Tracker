package backend.academy.linktracker.bot.commands;

import com.pengrad.telegrambot.model.Update;
import org.springframework.stereotype.Component;

@Component
public class UnknownCommand implements Command {

    @Override
    public String name() {
        return "unknown";
    }

    @Override
    public String description() {
        return "";
    }

    @Override
    public String handle(Update update) {
        return "Неизвестная команда. Воспользуйтесь /help, чтобы посмотреть список доступных команд.";
    }
}
