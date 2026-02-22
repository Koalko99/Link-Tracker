package backend.academy.linktracker.bot.commands;

import java.util.List;

import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import com.pengrad.telegrambot.model.Update;

@Component
@Order(3)
public class HelpCommand implements Command {
    
    private final List<Command> commands;

    public HelpCommand(List<Command> commands) {
        this.commands = commands;
    }

    @Override
    public String name() {
        return "/help";
    }

    @Override
    public String description() {
        return "Доступные команды";
    }

    @Override
    public String handle(Update update) {
        StringBuilder builder = new StringBuilder("Список команд:\n\n");
        
        for (Command command : commands) {
            if (!command.name().equals("unknown")) {
                builder.append(command.name())
                    .append(" — ")
                    .append(command.description())
                    .append("\n");
            }
        }

        builder.append(name())
               .append(" — ")
               .append(description())
               .append("\n");

        return builder.toString();
    }



}
