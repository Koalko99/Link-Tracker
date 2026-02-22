package backend.academy.linktracker.bot.commands;

import com.pengrad.telegrambot.model.Update;

public interface Command {
    
    String name();
    String description();
    String handle(Update update);

}
