package backend.academy.linktracker.bot.commands;

import com.pengrad.telegrambot.model.Update;

public interface Command {
    int DEFAULT_ORDER = 100;

    String name();

    String description();

    String handle(Update update);

    default int order() {
        return DEFAULT_ORDER;
    }
}
