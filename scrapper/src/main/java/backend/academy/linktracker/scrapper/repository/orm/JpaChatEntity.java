package backend.academy.linktracker.scrapper.repository.orm;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "chats")
public class JpaChatEntity {

    @Id
    private Long id;

    public JpaChatEntity() {}

    public JpaChatEntity(Long id) {
        this.id = id;
    }

    public Long id() {
        return id;
    }
}
