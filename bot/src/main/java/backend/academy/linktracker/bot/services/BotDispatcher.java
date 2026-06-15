package backend.academy.linktracker.bot.services;

import backend.academy.linktracker.bot.commands.Command;
import backend.academy.linktracker.bot.dto.UserState;
import backend.academy.linktracker.bot.metrics.BotMetrics;
import com.pengrad.telegrambot.model.Update;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class BotDispatcher {

    private final Map<String, Command> commandMap;
    private final Command unknownCommand;
    private final Command messageHandler;
    private final UserStateService stateService;
    private final BotMetrics metrics;

    public BotDispatcher(List<Command> commands) {
        this(commands, new UserStateService(), null);
    }

    public BotDispatcher(List<Command> commands, UserStateService stateService) {
        this(commands, stateService, null);
    }

    @Autowired
    public BotDispatcher(List<Command> commands, UserStateService stateService, BotMetrics metrics) {
        this.commandMap = commands.stream()
                .filter(c -> !c.name().equals("unknown"))
                .filter(c -> !c.name().equals("message"))
                .collect(Collectors.toMap(Command::name, c -> c));

        this.unknownCommand = commands.stream()
                .filter(command -> command.name().equals("unknown"))
                .findFirst()
                .orElseThrow();
        this.messageHandler = commands.stream()
                .filter(command -> command.name().equals("message"))
                .findFirst()
                .orElse(this.unknownCommand);
        this.stateService = stateService;
        this.metrics = metrics;
    }

    public String dispatch(Update update) {
        if (update.message() == null || update.message().text() == null) {
            return null;
        }

        String text = update.message().text().strip();
        String commandName = normalizeCommandName(text.split("\\s+", 2)[0]);

        if (stateService.getUserState(update.message().chat().id()) != UserState.FREE) {
            if (!text.startsWith("/")) {
                return handleWithMetrics(messageHandler, update);
            }
            if (!commandName.equals("/cancel")) {
                stateService.clear(update.message().chat().id());
            }
        }

        Command command = commandMap.getOrDefault(commandName, unknownCommand);
        return handleWithMetrics(command, update);
    }

    private static String normalizeCommandName(String commandName) {
        if (commandName.length() > 1 && commandName.endsWith("/")) {
            return commandName.substring(0, commandName.length() - 1);
        }
        return commandName;
    }

    public List<Command> getCommands() {
        return commandMap.values().stream().toList();
    }

    private String handleWithMetrics(Command command, Update update) {
        long startedNanos = System.nanoTime();
        try {
            return command.handle(update);
        } finally {
            if (metrics != null) {
                metrics.recordCommand(command.name(), startedNanos);
            }
        }
    }
}
