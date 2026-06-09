package backend.academy.linktracker.scrapper.repository.sql;

import backend.academy.linktracker.scrapper.model.Chat;
import backend.academy.linktracker.scrapper.repository.ChatRepository;
import java.util.List;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
@ConditionalOnProperty(name = "app.access-type", havingValue = "SQL")
public class SqlChatRepository implements ChatRepository {

    private final JdbcClient jdbcClient;

    public SqlChatRepository(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    @Override
    public Chat upsert(Long chatId) {
        jdbcClient
                .sql("insert into chats(id) values (:id) on conflict (id) do nothing")
                .param("id", chatId)
                .update();
        return new Chat(chatId);
    }

    @Override
    public Chat find(Long chatId) {
        List<Chat> chats = jdbcClient
                .sql("select id from chats where id = :id")
                .param("id", chatId)
                .query((rs, rowNum) -> new Chat(rs.getLong("id")))
                .list();
        return chats.isEmpty() ? null : chats.getFirst();
    }

    @Override
    public Chat delete(Long chatId) {
        Chat chat = find(chatId);
        if (chat == null) {
            return null;
        }
        jdbcClient.sql("delete from chats where id = :id").param("id", chatId).update();
        return chat;
    }
}
