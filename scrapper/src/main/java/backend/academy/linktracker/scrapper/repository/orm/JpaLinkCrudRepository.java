package backend.academy.linktracker.scrapper.repository.orm;

import java.util.List;
import java.util.Optional;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.jpa.repository.JpaRepository;

@ConditionalOnProperty(name = "app.access-type", havingValue = "ORM")
public interface JpaLinkCrudRepository extends JpaRepository<JpaLinkEntity, Long> {

    List<JpaLinkEntity> findByChatIdOrderById(Long chatId);

    Optional<JpaLinkEntity> findByChatIdAndUrl(Long chatId, String url);

    boolean existsByChatIdAndUrl(Long chatId, String url);

    List<JpaLinkEntity> findDistinctByOrderByChatId();
}
