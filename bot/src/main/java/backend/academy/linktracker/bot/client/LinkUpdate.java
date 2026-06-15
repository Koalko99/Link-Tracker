package backend.academy.linktracker.bot.client;

import java.util.List;

public record LinkUpdate(Long id, String url, String description, List<Long> tgChatIds, String priority) {
    public LinkUpdate(Long id, String url, String description, List<Long> tgChatIds) {
        this(id, url, description, tgChatIds, null);
    }
}
