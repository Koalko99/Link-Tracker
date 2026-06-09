package backend.academy.linktracker.scrapper.repository.orm;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.jpa.repository.JpaRepository;

@ConditionalOnProperty(name = "app.access-type", havingValue = "ORM")
public interface JpaChatCrudRepository extends JpaRepository<JpaChatEntity, Long> {}
