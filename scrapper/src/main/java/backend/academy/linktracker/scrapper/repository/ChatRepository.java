package backend.academy.linktracker.scrapper.repository;

import backend.academy.linktracker.scrapper.model.Chat;
import org.springframework.stereotype.Repository;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Repository public class ChatRepository { 

    private final Map<Long, Chat> map = new ConcurrentHashMap<>();

    public Chat upsert(Long chatId) { return map.computeIfAbsent(chatId, Chat::new); }
    public Chat find(Long chatId) { return map.get(chatId); }
    public Chat delete(Long chatId) { return map.remove(chatId); }
}
