package backend.academy.linktracker.bot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import backend.academy.linktracker.bot.commands.Command;
import backend.academy.linktracker.bot.services.BotDispatcher;

import com.pengrad.telegrambot.model.Chat;
import com.pengrad.telegrambot.model.Message;
import com.pengrad.telegrambot.model.Update;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class BotDispatcherTest {

    private BotDispatcher dispatcher;

    @BeforeEach
    void setUp() {
        Command startCommand = new Command() {
            @Override
            public String name() {
                return "/start";
            }

            @Override
            public String description() {
                return "Запуск бота";
            }

            @Override
            public String handle(Update update) {
                return "Добро пожаловать! Используйте /help, чтобы посмотреть доступные команды.";
            }
        };

        Command infoCommand = new Command() {
            @Override
            public String name() {
                return "/info";
            }

            @Override
            public String description() {
                return "Информация о боте";
            }

            @Override
            public String handle(Update update) {
                return "Я telegram бот, который пока ничего не умеет :)";
            }
        };

        Command helpCommand = new Command() {
            @Override
            public String name() {
                return "/help";
            }

            @Override
            public String description() {
                return "Список команд";
            }

            @Override
            public String handle(Update update) {
                return "Список команд: /start, /help, /info";
            }
        };

        Command unknownCommand = new Command() {
            @Override
            public String name() {
                return "unknown";
            }

            @Override
            public String description() {
                return "";
            }

            @Override
            public String handle(Update update) {
                return "Неизвестная команда. Воспользуйтесь /help, чтобы посмотреть список доступных команд.";
            }
        };

        dispatcher = new BotDispatcher(List.of(startCommand, helpCommand, infoCommand, unknownCommand));
    }

    private Update createUpdate(String text) {
        Chat chat = mock(Chat.class);
        when(chat.id()).thenReturn(123L);
        when(chat.username()).thenReturn("user1");

        Message message = mock(Message.class);
        when(message.chat()).thenReturn(chat);
        when(message.text()).thenReturn(text);

        Update update = mock(Update.class);
        when(update.message()).thenReturn(message);

        return update;
    }

    @Test
    void testStartCommand() {
        Update update = createUpdate("/start");
        String response = dispatcher.dispatch(update);
        assertEquals("Добро пожаловать! Используйте /help, чтобы посмотреть доступные команды.", response);
    }

    @Test
    void testHelpCommand() {
        Update update = createUpdate("/help");
        String response = dispatcher.dispatch(update);
        assertEquals("Список команд: /start, /help, /info", response);
    }

    @Test
    void testInfoCommand() {
        Update update = createUpdate("/info");
        String response = dispatcher.dispatch(update);
        assertEquals("Я telegram бот, который пока ничего не умеет :)", response);
    }

    @Test
    void testUnknownCommand() {
        Update update = createUpdate("gggggggg");
        String response = dispatcher.dispatch(update);
        assertEquals("Неизвестная команда. Воспользуйтесь /help, чтобы посмотреть список доступных команд.", response);
    }
}
