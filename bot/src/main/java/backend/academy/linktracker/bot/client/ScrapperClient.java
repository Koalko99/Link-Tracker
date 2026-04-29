package backend.academy.linktracker.bot.client;

import java.util.List;

public interface ScrapperClient {
    void registerChat(long chatId);

    LinkResponse addLink(long chatId, String url, List<String> tags);

    LinkResponse removeLink(long chatId, String url);

    List<LinkResponse> listLinks(long chatId);
}
