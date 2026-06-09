package backend.academy.linktracker.scrapper.repository.inmemory;

import backend.academy.linktracker.scrapper.model.Chat;
import backend.academy.linktracker.scrapper.repository.ChatRepository;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

@Repository
@ConditionalOnProperty(name = "app.access-type", havingValue = "IN_MEMORY", matchIfMissing = true)
public class InMemoryChatRepository implements ChatRepository {

    private final Map<Long, Chat> map = new ConcurrentHashMap<>();

    @Override
    public Chat upsert(Long chatId) {
        return map.computeIfAbsent(chatId, Chat::new);
    }

    @Override
    public Chat find(Long chatId) {
        return map.get(chatId);
    }

    @Override
    public Chat delete(Long chatId) {
        return map.remove(chatId);
    }
}
