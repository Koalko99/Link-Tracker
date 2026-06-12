package backend.academy.linktracker.bot.commands;

import backend.academy.linktracker.bot.dto.UserState;
import backend.academy.linktracker.bot.services.UserStateService;
import com.pengrad.telegrambot.model.Update;
import org.springframework.stereotype.Component;

@Component
public class UntrackCommand implements Command {
    private final UserStateService stateService;

    public UntrackCommand(UserStateService stateService) {
        this.stateService = stateService;
    }

    @Override
    public String name() {
        return "/untrack";
    }

    @Override
    public String description() {
        return "Прекратить отслеживание ссылки";
    }

    @Override
    public int order() {
        return 6;
    }

    @Override
    public String handle(Update update) {
        String[] parts = update.message().text().strip().split("\\s+", 2);
        if (parts.length > 1 && !parts[1].isBlank()) {
            return "Команда /untrack запускается без аргументов. После нее бот отдельно попросит ссылку.";
        }

        stateService.setUserState(update.message().chat().id(), UserState.WAITING_UNTRACK_URL);
        return "Отправьте ссылку, которую нужно перестать отслеживать";
    }
}
