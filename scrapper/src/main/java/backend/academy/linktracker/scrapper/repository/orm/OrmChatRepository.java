package backend.academy.linktracker.scrapper.repository.orm;

import backend.academy.linktracker.scrapper.model.Chat;
import backend.academy.linktracker.scrapper.repository.ChatRepository;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

@Repository
@ConditionalOnProperty(name = "app.access-type", havingValue = "ORM")
public class OrmChatRepository implements ChatRepository {

    private final JpaChatCrudRepository chats;

    public OrmChatRepository(JpaChatCrudRepository chats) {
        this.chats = chats;
    }

    @Override
    public Chat upsert(Long chatId) {
        if (!chats.existsById(chatId)) {
            chats.save(new JpaChatEntity(chatId));
        }
        return new Chat(chatId);
    }

    @Override
    public Chat find(Long chatId) {
        return chats.findById(chatId).map(chat -> new Chat(chat.id())).orElse(null);
    }

    @Override
    public Chat delete(Long chatId) {
        Chat chat = find(chatId);
        if (chat == null) {
            return null;
        }
        chats.deleteById(chatId);
        return chat;
    }
}
