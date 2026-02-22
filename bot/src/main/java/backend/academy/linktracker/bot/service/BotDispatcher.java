package backend.academy.linktracker.bot.service;

import backend.academy.linktracker.bot.commands.Command;
import backend.academy.linktracker.bot.commands.UnknownCommand;

import com.pengrad.telegrambot.model.Update;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

@Service
public class BotDispatcher {

    private final Map<String, Command> commandMap;
    private final Command unknownCommand;

    public BotDispatcher(List<Command> commands) {
        this.commandMap = commands.stream()
                .filter(c -> !c.name().equals("unknown"))
                .collect(Collectors.toMap(Command::name, c -> c));

        this.unknownCommand = new UnknownCommand();
    }

    public String dispatch(Update update) {
        if (update.message() == null || update.message().text() == null) {
            return null;
        }

        String text = update.message().text().strip();

        return commandMap
                .getOrDefault(text, unknownCommand)
                .handle(update);
    }

    public List<Command> getCommands() {
        return commandMap.values()
                         .stream()
                         .toList();
    }
}