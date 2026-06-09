package backend.academy.linktracker.bot.commands;

import backend.academy.linktracker.bot.services.UserStateService;
import com.pengrad.telegrambot.model.Update;
import org.springframework.stereotype.Component;

@Component
public class CancelCommand implements Command {
    private final UserStateService stateService;

    public CancelCommand(UserStateService stateService) {
        this.stateService = stateService;
    }

    @Override
    public String name() {
        return "/cancel";
    }

    @Override
    public String description() {
        return "Завершить диалог";
    }

    @Override
    public int order() {
        return 7;
    }

    @Override
    public String handle(Update update) {
        stateService.clear(update.message().chat().id());
        return "Отслеживание отменено";
    }
}
