package backend.academy.linktracker.scrapper.repository.inmemory;

import backend.academy.linktracker.scrapper.model.Link;
import backend.academy.linktracker.scrapper.model.TrackedLink;
import backend.academy.linktracker.scrapper.repository.LinkRepository;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

@Repository
@ConditionalOnProperty(name = "app.access-type", havingValue = "IN_MEMORY", matchIfMissing = true)
public class InMemoryLinkRepository implements LinkRepository {

    private final Map<Long, List<Link>> links = new ConcurrentHashMap<>();

    @Override
    public List<Link> getLinks(Long chatId) {
        return List.copyOf(links.getOrDefault(chatId, List.of()));
    }

    @Override
    public Link addLink(Long chatId, String url, List<String> tags, List<String> filters) {
        Link link = new Link(url, tags, filters);
        links.computeIfAbsent(chatId, key -> Collections.synchronizedList(new ArrayList<>()))
                .add(link);
        return link;
    }

    @Override
    public Set<Long> getAllChatIds() {
        return links.keySet();
    }

    @Override
    public List<TrackedLink> getTrackedLinks(int limit, int offset) {
        return links.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .flatMap(entry -> entry.getValue().stream().map(link -> new TrackedLink(entry.getKey(), link)))
                .skip(offset)
                .limit(limit)
                .toList();
    }

    @Override
    public boolean isUrlTracked(Long chatId, String url) {
        if (url == null || url.isEmpty()) {
            return false;
        }

        return getLinks(chatId).stream().anyMatch(link -> link.getUrl().equals(url));
    }

    @Override
    public Optional<Link> removeLink(Long chatId, String url) {
        List<Link> chatLinks = links.get(chatId);
        if (chatLinks == null) {
            return Optional.empty();
        }

        Optional<Link> link =
                chatLinks.stream().filter(value -> value.getUrl().equals(url)).findFirst();
        link.ifPresent(chatLinks::remove);
        return link;
    }

    @Override
    public void updateLastUpdated(Long chatId, String url, String lastUpdated) {
        List<Link> chatLinks = links.get(chatId);
        if (chatLinks == null) {
            return;
        }

        chatLinks.stream()
                .filter(link -> link.getUrl().equals(url))
                .findFirst()
                .ifPresent(link -> link.setLastUpdated(lastUpdated));
    }
}
