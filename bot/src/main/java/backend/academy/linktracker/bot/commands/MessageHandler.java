package backend.academy.linktracker.bot.commands;

import backend.academy.linktracker.bot.client.ScrapperClient;
import backend.academy.linktracker.bot.dto.TrackData;
import backend.academy.linktracker.bot.dto.UserState;
import backend.academy.linktracker.bot.services.UserStateService;
import com.pengrad.telegrambot.model.Update;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.Arrays;
import java.util.List;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;

@Component
public class MessageHandler implements Command {
    private static final String SKIP_TAGS = "отмена";

    private final UserStateService stateService;
    private final ScrapperClient scrapperClient;

    public MessageHandler(UserStateService stateService, ScrapperClient scrapperClient) {
        this.stateService = stateService;
        this.scrapperClient = scrapperClient;
    }

    @Override
    public String name() {
        return "message";
    }

    @Override
    public String description() {
        return "";
    }

    @Override
    public String handle(Update update) {
        long chatId = update.message().chat().id();
        String text = update.message().text().strip();

        return switch (stateService.getUserState(chatId)) {
            case WAITING_URL -> handleUrl(chatId, text);
            case WAITING_TAGS -> handleTags(chatId, text);
            case WAITING_UNTRACK_URL -> handleUntrackUrl(chatId, text);
            default -> "Диалог не активен";
        };
    }

    private String handleUrl(long chatId, String text) {
        if (!isValidUrl(text)) {
            return "Невалидная ссылка, попробуйте еще раз";
        }

        stateService.updateInfo(chatId, text);
        stateService.setUserState(chatId, UserState.WAITING_TAGS);
        return """
                Введите теги через запятую, по которым будет отслеживаться ссылка.

                Пример: работа, документация, java

                Этот пункт необязателен, введите /cancel, чтобы пропустить его""";
    }

    private String handleTags(long chatId, String text) {
        List<String> tags = parseTags(text);

        try {
            TrackData trackData = stateService.getTrackData(chatId);
            scrapperClient.registerChat(chatId);
            scrapperClient.addLink(chatId, trackData.url(), tags);
            return tags.isEmpty()
                    ? "Ссылка отслеживается без тегов"
                    : "Ссылка отслеживается с тегами: " + String.join(", ", tags);
        } catch (HttpClientErrorException e) {
            if (e.getStatusCode().isSameCodeAs(HttpStatusCode.valueOf(409))) {
                return "Ссылка уже отслеживается";
            }
            return "Не удалось добавить ссылку. Попробуйте позже";
        } catch (Exception e) {
            e.printStackTrace();
            return "Что-то пошло не так, начните отслеживание заново командой /track";
        } finally {
            stateService.clear(chatId);
        }
    }

    private String handleUntrackUrl(long chatId, String text) {
        if (!isValidUrl(text)) {
            return "Невалидная ссылка, попробуйте еще раз";
        }

        try {
            scrapperClient.removeLink(chatId, text);
            return "Ссылка больше не отслеживается";
        } catch (HttpClientErrorException.NotFound e) {
            return "Ссылка не найдена";
        } finally {
            stateService.clear(chatId);
        }
    }

    private static List<String> parseTags(String text) {
        if (text.equalsIgnoreCase(SKIP_TAGS) || text.isBlank()) {
            return List.of();
        }

        return Arrays.stream(text.split(","))
                .map(String::strip)
                .filter(tag -> !tag.isEmpty())
                .distinct()
                .toList();
    }

    private static boolean isValidUrl(String text) {
        try {
            URI uri = new URI(text);
            return uri.getScheme() != null && uri.getHost() != null;
        } catch (URISyntaxException e) {
            return false;
        }
    }
}
