package backend.academy.linktracker.bot.commands;

import com.pengrad.telegrambot.model.Update;
import java.util.Comparator;
import java.util.List;
import org.springframework.core.annotation.AnnotationUtils;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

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

        commands.stream()
                .filter(command -> !command.name().equals("unknown"))
                .sorted(Comparator.comparingInt(HelpCommand::order))
                .forEach(command -> builder.append(command.name())
                        .append(" - ")
                        .append(command.description())
                        .append("\n"));

        return builder.toString();
    }

    private static int order(Command command) {
        Order order = AnnotationUtils.findAnnotation(command.getClass(), Order.class);
        return order == null ? 0 : order.value();
    }
}
