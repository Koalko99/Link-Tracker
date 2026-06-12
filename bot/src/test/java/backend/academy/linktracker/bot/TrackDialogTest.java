package backend.academy.linktracker.bot;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import backend.academy.linktracker.bot.client.ScrapperClient;
import backend.academy.linktracker.bot.commands.CancelCommand;
import backend.academy.linktracker.bot.commands.Command;
import backend.academy.linktracker.bot.commands.HelpCommand;
import backend.academy.linktracker.bot.commands.MessageHandler;
import backend.academy.linktracker.bot.commands.TrackCommand;
import backend.academy.linktracker.bot.commands.UnknownCommand;
import backend.academy.linktracker.bot.commands.UntrackCommand;
import backend.academy.linktracker.bot.services.BotDispatcher;
import backend.academy.linktracker.bot.services.UserStateService;
import com.pengrad.telegrambot.model.Chat;
import com.pengrad.telegrambot.model.Message;
import com.pengrad.telegrambot.model.Update;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class TrackDialogTest {
    private static final long CHAT_ID = 123L;
    private static final String URL = "https://github.com/spring-projects/spring-framework";

    private ScrapperClient scrapperClient;
    private BotDispatcher dispatcher;

    @BeforeEach
    void setUp() {
        UserStateService stateService = new UserStateService();
        scrapperClient = mock(ScrapperClient.class);

        List<Command> commands = List.of(
                new TrackCommand(stateService),
                new UntrackCommand(stateService),
                new CancelCommand(stateService),
                new UnknownCommand(),
                new MessageHandler(stateService, scrapperClient),
                new HelpCommand(List.of()));

        dispatcher = new BotDispatcher(commands, stateService);
    }

    @Test
    void trackDialogSendsLinkWithTagsToScrapper() {
        dispatcher.dispatch(update("/track"));
        dispatcher.dispatch(update(URL));
        dispatcher.dispatch(update("работа, баг, документация"));

        verify(scrapperClient).registerChat(CHAT_ID);
        verify(scrapperClient).addLink(CHAT_ID, URL, List.of("работа", "баг", "документация"));
    }

    @Test
    void cancelStopsTrackDialog() {
        dispatcher.dispatch(update("/track"));
        dispatcher.dispatch(update(URL));
        dispatcher.dispatch(update("/cancel"));
        dispatcher.dispatch(update("работа, баг"));

        verify(scrapperClient, never()).addLink(CHAT_ID, URL, List.of("работа", "баг"));
    }

    @Test
    void anotherCommandCancelsTrackDialog() {
        dispatcher.dispatch(update("/track"));
        dispatcher.dispatch(update(URL));
        dispatcher.dispatch(update("/help"));
        dispatcher.dispatch(update("работа, баг"));

        verify(scrapperClient, never()).addLink(CHAT_ID, URL, List.of("работа", "баг"));
    }

    @Test
    void trackCommandWithArgumentsDoesNotAddLink() {
        dispatcher.dispatch(update("/track tag=work " + URL));
        dispatcher.dispatch(update("работа, баг"));

        verifyNoInteractions(scrapperClient);
    }

    @Test
    void untrackDialogRemovesLinkFromScrapper() {
        dispatcher.dispatch(update("/untrack"));
        dispatcher.dispatch(update(URL));

        verify(scrapperClient).removeLink(CHAT_ID, URL);
    }

    @Test
    void untrackCommandWithArgumentsDoesNotRemoveLink() {
        dispatcher.dispatch(update("/untrack " + URL));

        verifyNoInteractions(scrapperClient);
    }

    private static Update update(String text) {
        Chat chat = mock(Chat.class);
        when(chat.id()).thenReturn(CHAT_ID);

        Message message = mock(Message.class);
        when(message.chat()).thenReturn(chat);
        when(message.text()).thenReturn(text);

        Update update = mock(Update.class);
        when(update.message()).thenReturn(message);
        return update;
    }
}
