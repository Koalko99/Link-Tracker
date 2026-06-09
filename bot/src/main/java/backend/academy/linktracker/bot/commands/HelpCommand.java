package backend.academy.linktracker.bot.commands;

import com.pengrad.telegrambot.model.Update;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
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
    public int order() {
        return 3;
    }

    @Override
    public String handle(Update update) {
        StringBuilder builder = new StringBuilder("Список команд:\n\n");

        commands.stream()
                .filter(command -> !command.name().equals("unknown"))
                .sorted(Comparator.comparingInt(Command::order))
                .forEach(command -> builder.append(command.name())
                        .append(" - ")
                        .append(command.description())
                        .append("\n"));

        return builder.toString();
    }
}
