package backend.academy.linktracker.bot.service;

import com.pengrad.telegrambot.TelegramBot;
import com.pengrad.telegrambot.UpdatesListener;
import com.pengrad.telegrambot.model.BotCommand;
import com.pengrad.telegrambot.model.Update;
import com.pengrad.telegrambot.request.SendMessage;
import com.pengrad.telegrambot.request.SetMyCommands;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@Profile("!test")
public class TelegramService {

    private final TelegramBot telegramBot;

    public TelegramService(TelegramBot bot) {
        telegramBot = bot;
    }

    @PostConstruct
    public void init() {

        BotCommand[] commands = new BotCommand[] {
            new BotCommand("/start", "Запуск бота"),
            new BotCommand("/help", "Доступные команды"),
            new BotCommand("/info", "Информация о боте")
        };

        telegramBot.setUpdatesListener(this::processUpdates);
        telegramBot.execute(new SetMyCommands(commands));

        log.info("Start Telegram Bot");
    }

    @PreDestroy
    public void close() {
        telegramBot.shutdown();
        log.info("Telegram Bot was stopped");
    }

    private int processUpdates(List<Update> updates) {

        updates.forEach(update -> CompletableFuture.runAsync(() -> handleUpdate(update)));

        return UpdatesListener.CONFIRMED_UPDATES_ALL;
    }

    private void handleUpdate(Update update) {
        if (update.message() == null || update.message().text() == null) {
            return;
        }

        long id = update.message().chat().id();
        String message = update.message().text();
        String response = "";
        String logInfo =
                "User " + update.message().chat().username() + " (tgId:" + id + ") send message \"" + message + "\"";

        log.info(logInfo);

        response = switch (message) {
            case "/start" -> "Добро пожаловать! Используйте /help, чтобы посмотреть доступные команды.";
            case "/help" ->
                "Список команд:\n\n/start — запуск бота\n/help — доступные команды\n/info — информация о боте";
            case "/info" -> "Я telegram бот, который пока ничего не умеет :)";
            default -> "Неизвестная команда. Воспользуйтесь /help, чтобы посмотреть список доступных команд.";
        };

        telegramBot.execute(new SendMessage(id, response));
    }
}
