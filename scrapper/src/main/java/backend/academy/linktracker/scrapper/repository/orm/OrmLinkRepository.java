package backend.academy.linktracker.scrapper.repository.orm;

import backend.academy.linktracker.scrapper.model.Link;
import backend.academy.linktracker.scrapper.model.TrackedLink;
import backend.academy.linktracker.scrapper.repository.LinkRepository;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@ConditionalOnProperty(name = "app.access-type", havingValue = "ORM")
public class OrmLinkRepository implements LinkRepository {

    private final JpaLinkCrudRepository links;

    public OrmLinkRepository(JpaLinkCrudRepository links) {
        this.links = links;
    }

    @Override
    public List<Link> getLinks(Long chatId) {
        return links.findByChatIdOrderById(chatId).stream()
                .map(OrmLinkRepository::toDomain)
                .toList();
    }

    @Override
    public Link addLink(Long chatId, String url, List<String> tags, List<String> filters) {
        return toDomain(links.save(new JpaLinkEntity(chatId, url, tags, filters)));
    }

    @Override
    public Set<Long> getAllChatIds() {
        Set<Long> chatIds = new TreeSet<>();
        links.findAll().forEach(link -> chatIds.add(link.chatId()));
        return chatIds;
    }

    @Override
    public List<TrackedLink> getTrackedLinks(int limit, int offset) {
        int page = offset / limit;
        return links.findAll(PageRequest.of(page, limit, Sort.by("id"))).stream()
                .map(link -> new TrackedLink(link.chatId(), toDomain(link)))
                .toList();
    }

    @Override
    public boolean isUrlTracked(Long chatId, String url) {
        return url != null && !url.isEmpty() && links.existsByChatIdAndUrl(chatId, url);
    }

    @Override
    @Transactional
    public Optional<Link> removeLink(Long chatId, String url) {
        Optional<JpaLinkEntity> link = links.findByChatIdAndUrl(chatId, url);
        link.ifPresent(links::delete);
        return link.map(OrmLinkRepository::toDomain);
    }

    @Override
    @Transactional
    public void updateLastUpdated(Long chatId, String url, String lastUpdated) {
        links.findByChatIdAndUrl(chatId, url).ifPresent(link -> link.lastUpdated(lastUpdated));
    }

    private static Link toDomain(JpaLinkEntity link) {
        return new Link(link.id(), link.url(), link.tags(), link.filters(), link.lastUpdated());
    }
}
