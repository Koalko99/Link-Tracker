package backend.academy.linktracker.bot.service;

import backend.academy.linktracker.bot.commands.Command;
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
import org.springframework.core.annotation.AnnotationUtils;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@Profile("!test")
public class TelegramService {

    private final TelegramBot telegramBot;
    private final BotDispatcher dispatcher;

    public TelegramService(TelegramBot telegramBot,
                           BotDispatcher dispatcher) {
        this.telegramBot = telegramBot;
        this.dispatcher = dispatcher;
    }

    @PostConstruct
    public void init() {

        List<Command> commands = dispatcher.getCommands().stream()
            .sorted((c1, c2) -> {
                Order o1 = AnnotationUtils.findAnnotation(c1.getClass(), Order.class);
                Order o2 = AnnotationUtils.findAnnotation(c2.getClass(), Order.class);
                int v1 = (o1 != null) ? o1.value() : 0;
                int v2 = (o2 != null) ? o2.value() : 0;
                return Integer.compare(v1, v2);
            })
            .toList();

        BotCommand[] botCommands = commands.stream()
                .map(c -> new BotCommand(c.name(), c.description()))
                .toArray(BotCommand[]::new);

        telegramBot.execute(new SetMyCommands(botCommands));
        telegramBot.setUpdatesListener(this::processUpdates);

        log.info("Telegram Bot was started");
    }

    @PreDestroy
    public void close() {
        telegramBot.shutdown();
        log.info("Telegram Bot was stopped");
    }

    private int processUpdates(List<Update> updates) {

        updates.forEach(update ->
                CompletableFuture.runAsync(() -> handleUpdate(update)));

        return UpdatesListener.CONFIRMED_UPDATES_ALL;
    }

    private void handleUpdate(Update update) {

        if (update.message() == null) {
            return;
        }

        long chatId = update.message().chat().id();
        String username = update.message().chat().username();
        String text = update.message().text();

        log.info("Message from user={} tgId={} text={}",
                username, chatId, text);

        String response = dispatcher.dispatch(update);

        if (response != null) {
            telegramBot.execute(new SendMessage(chatId, response));
        }
    }
}