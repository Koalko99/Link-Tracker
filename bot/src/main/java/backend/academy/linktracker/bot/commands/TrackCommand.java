package backend.academy.linktracker.bot.commands;

import backend.academy.linktracker.bot.dto.UserState;
import backend.academy.linktracker.bot.services.UserStateService;
import com.pengrad.telegrambot.model.Update;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(5)
public class TrackCommand implements Command {
    private final UserStateService stateService;

    public TrackCommand(UserStateService stateService) {
        this.stateService = stateService;
    }

    @Override
    public String name() {
        return "/track";
    }

    @Override
    public String description() {
        return "Начать отслеживание ссылки";
    }

    @Override
    public String handle(Update update) {
        if (!update.message().text().strip().equals(name())) {
            return "Команда /track запускается без аргументов. После нее бот отдельно попросит ссылку.";
        }
        stateService.setUserState(update.message().chat().id(), UserState.WAITING_URL);
        return "Отправьте ссылку для отслеживания";
    }
}
