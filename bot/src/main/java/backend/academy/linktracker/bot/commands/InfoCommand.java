package backend.academy.linktracker.bot.commands;

import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import com.pengrad.telegrambot.model.Update;

@Component
@Order(2)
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
    public String handle(Update update) {
        return "Я telegram бот, который пока ничего не умеет :)";
    }

}
